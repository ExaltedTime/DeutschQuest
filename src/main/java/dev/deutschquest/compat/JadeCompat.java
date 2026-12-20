package dev.deutschquest.compat;

import dev.deutschquest.DeutschQuest;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Block;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.EntityAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.IEntityComponentProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;
import snownee.jade.api.config.IPluginConfig;

/** Jade: adds the German name with its article (blue der, red die, green das) to the block and creature tooltip. */
@WailaPlugin
public class JadeCompat implements IWailaPlugin {
    private static final ResourceLocation UID = new ResourceLocation(DeutschQuest.MOD_ID, "german_article");

    @Override
    public void registerClient(IWailaClientRegistration reg) {
        Articles.ensureLoaded();
        reg.registerBlockComponent(new BlockProvider(), Block.class);
        reg.registerEntityComponent(new EntityProvider(), Entity.class);
    }

    static MutableComponent label(Articles.Entry w) {
        ChatFormatting c = switch (w.article()) {
            case "der" -> ChatFormatting.BLUE;
            case "die" -> ChatFormatting.RED;
            default -> ChatFormatting.GREEN;
        };
        MutableComponent t = Component.literal(w.article() + " ").withStyle(c, ChatFormatting.BOLD);
        t.append(Component.literal(w.german()).withStyle(ChatFormatting.WHITE, ChatFormatting.BOLD));
        if (!w.english().isBlank()) {
            t.append(Component.literal("  ·  " + w.english().substring(0, 1).toUpperCase(java.util.Locale.ROOT) + w.english().substring(1)).withStyle(ChatFormatting.GRAY));
        }
        return t;
    }

    static final class BlockProvider implements IBlockComponentProvider {
        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            Block b = accessor.getBlock();
            Articles.Entry w = Articles.get(BuiltInRegistries.BLOCK.getKey(b).toString());
            if (w == null) {
                w = Articles.get(BuiltInRegistries.ITEM.getKey(b.asItem()).toString());
            }
            if (w != null) {
                tooltip.add(label(w));
            }
        }

        @Override
        public ResourceLocation getUid() {
            return UID;
        }
    }

    static final class EntityProvider implements IEntityComponentProvider {
        @Override
        public void appendTooltip(ITooltip tooltip, EntityAccessor accessor, IPluginConfig config) {
            Articles.Entry w = Articles.get(BuiltInRegistries.ENTITY_TYPE.getKey(accessor.getEntity().getType()).toString());
            if (w != null) {
                tooltip.add(label(w));
            }
        }

        @Override
        public ResourceLocation getUid() {
            return UID;
        }
    }
}
