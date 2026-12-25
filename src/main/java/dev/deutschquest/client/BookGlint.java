package dev.deutschquest.client;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;

import dev.deutschquest.DeutschQuest;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;

/**
 * The glint of an enchanted book: weaker than the game's, and tinted by the mod the enchantment comes from. The game draws its glint over every enchanted book
 * itself and gives no way to change it, so the book is drawn here instead: the model without the game's glint, then the same shape once more with a glint of our own
 * (the game's glint shader and texture, scaled down and coloured). The renderer is put in the place of the book's own by a reflective write to the item's render
 * properties; if that ever fails the books are drawn as before (see {@link #install}).
 */
public final class BookGlint extends BlockEntityWithoutLevelRenderer {
    /** How much of the game's glint is left (1 = unchanged). */
    /** The glint's strength as a fraction of the game's own, from the setting {@code bookGlint} (percent), read each time the glint is drawn. */
    private static float strength() {
        return dev.deutschquest.Settings.bookGlint / 100f;
    }
    private static final Map<Integer, RenderType> TYPES = new ConcurrentHashMap<>();

    public BookGlint() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
    }

    /** A glint render type of one colour: the game's own glint (shader, texture, blending, scrolling) with the colour multiplied in while it is drawn. */
    private static RenderType type(int rgb) {
        return TYPES.computeIfAbsent(rgb, c -> Types.create(c));
    }

    /** The glint colour of a mod: its own hue, pale, so that the books of one mod look alike and those of different mods differ. */
    static int colour(String namespace) {
        if ("minecraft".equals(namespace)) {
            return 0xD8B8FF; // the game's own purple, a little paler
        }
        float hue = (Math.abs(namespace.hashCode() * 2654435761L) % 360) / 360f;
        return Mth.hsvToRgb(hue, 0.55f, 1f);
    }

    private static ResourceLocation modelFor(ItemStack s) {
        ListTag l = EnchantedBookItem.getEnchantments(s);
        int kind = 0;
        for (int i = 0; i < l.size(); i++) {
            ResourceLocation id = EnchantmentHelper.getEnchantmentId(l.getCompound(i));
            if (id != null) {
                kind = (int) EnchantedBooks.kindFor(s);
                break;
            }
        }
        return new ResourceLocation(DeutschQuest.MOD_ID, "item/enchanted_book_" + Mth.clamp(kind, 0, 8));
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext ctx, PoseStack pose, MultiBufferSource buffer, int light, int overlay) {
        Minecraft mc = Minecraft.getInstance();
        ItemRenderer ir = mc.getItemRenderer();
        BakedModel model = mc.getModelManager().getModel(modelFor(stack));
        ir.renderModelLists(model, stack, light, overlay, pose, buffer.getBuffer(Sheets.translucentCullBlockSheet()));
        ResourceLocation first = null;
        ListTag l = EnchantedBookItem.getEnchantments(stack);
        for (int i = 0; i < l.size() && first == null; i++) {
            first = EnchantmentHelper.getEnchantmentId(l.getCompound(i));
        }
        int rgb = colour(first == null ? "minecraft" : first.getNamespace());
        RenderType glintType = type(rgb);
        // The glint is only drawn where its depth equals the book's. The game draws a batch's pieces in a fixed order that puts a render type of our own (not one
        // of its pre-registered ones) BEFORE the book's layer, where nothing has been drawn yet and the test fails, so the glint never showed. The book's layer is
        // therefore drawn out first, then the glint, and the glint is drawn out at once.
        MultiBufferSource.BufferSource batch = buffer instanceof MultiBufferSource.BufferSource bs ? bs : null;
        if (batch != null) {
            batch.endBatch(Sheets.translucentCullBlockSheet());
        }
        VertexConsumer glint = buffer.getBuffer(glintType);
        ir.renderModelLists(model, stack, light, OverlayTexture.NO_OVERLAY, pose, glint);
        if (batch != null) {
            batch.endBatch(glintType);
        }
    }

    /** The render type: a copy of the game's item glint whose set-up also sets the colour. Nested in a class that extends RenderType to reach its protected pieces. */
    private static final class Types extends RenderType {
        private Types(String n, VertexFormat f, VertexFormat.Mode m, int b, boolean a, boolean s, Runnable set, Runnable clear) {
            super(n, f, m, b, a, s, set, clear);
        }

        static RenderType create(int rgb) {
            float r0 = (rgb >> 16 & 255) / 255f;
            float g0 = (rgb >> 8 & 255) / 255f;
            float b0 = (rgb & 255) / 255f;
            CompositeState state = CompositeState.builder()
                    .setShaderState(RENDERTYPE_GLINT_DIRECT_SHADER)
                    .setTextureState(new TextureStateShard(new ResourceLocation("textures/misc/enchanted_item_glint.png"), true, false))
                    .setWriteMaskState(COLOR_WRITE)
                    .setCullState(NO_CULL)
                    .setDepthTestState(EQUAL_DEPTH_TEST)
                    .setTransparencyState(GLINT_TRANSPARENCY)
                    .setTexturingState(new TexturingStateShard("dq_glint_texturing_" + Integer.toHexString(rgb), () -> {
                        GLINT_TEXTURING.setupRenderState();
                        float k = strength();
                        RenderSystem.setShaderColor(r0 * k, g0 * k, b0 * k, 1f);
                    }, () -> {
                        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
                        GLINT_TEXTURING.clearRenderState();
                    }))
                    .createCompositeState(false);
            return RenderType.create("dq_book_glint_" + Integer.toHexString(rgb), DefaultVertexFormat.POSITION_TEX, VertexFormat.Mode.QUADS, 256, false, false, state);
        }
    }

    // ------------------------------------------------------------------ set-up

    /** Puts the renderer in the place of the book's own, and has the game load the models it draws. */
    @Mod.EventBusSubscriber(modid = DeutschQuest.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class Setup {
        private static boolean installed;

        @SubscribeEvent
        public static void models(ModelEvent.RegisterAdditional e) {
            for (int i = 0; i <= 8; i++) {
                e.register(new ResourceLocation(DeutschQuest.MOD_ID, "item/enchanted_book_" + i));
            }
        }

        @SubscribeEvent
        public static void client(FMLClientSetupEvent e) {
            e.enqueueWork(Setup::install);
        }

        private static void install() {
            try {
                BookGlint renderer = new BookGlint();
                IClientItemExtensions ext = new IClientItemExtensions() {
                    @Override
                    public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                        return renderer;
                    }
                };
                ObfuscationReflectionHelper.setPrivateValue(net.minecraft.world.item.Item.class, Items.ENCHANTED_BOOK, ext, "renderProperties");
                installed = true;
            } catch (RuntimeException | LinkageError ex) {
                DeutschQuest.LOGGER.warn("[books] could not install the book glint renderer; the books keep the game's glint", ex);
            }
        }

        /** Whether the renderer took over (the model of the book then is the 'builtin/entity' one). */
        public static boolean installed() {
            return installed;
        }
    }
}
