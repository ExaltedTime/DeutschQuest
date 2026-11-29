package dev.deutschquest.compat;

import dev.deutschquest.DeutschQuest;
import dev.deutschquest.Vocab;
import dev.deutschquest.Word;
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

/** Jade: adds the German name (with the gender-coloured article) to the block and mob tooltip. */
@WailaPlugin
public class JadeCompat implements IWailaPlugin {
    private static final ResourceLocation UID = new ResourceLocation(DeutschQuest.MOD_ID, "german_name");

    @Override
    public void registerClient(IWailaClientRegistration reg) {
        Vocab.ensureLoaded();
        reg.registerBlockComponent(new BlockProvider(), Block.class);
        reg.registerEntityComponent(new EntityProvider(), Entity.class);
    }

    static MutableComponent label(Word w) {
        MutableComponent t = Component.empty();
        if (w.isNoun()) {
            ChatFormatting c = switch (w.article()) {
                case "der" -> ChatFormatting.BLUE;
                case "die" -> ChatFormatting.RED;
                default -> ChatFormatting.GREEN;
            };
            t.append(Component.literal(w.article() + " ").withStyle(c, ChatFormatting.BOLD));
        }
        t.append(Component.literal(w.de()).withStyle(ChatFormatting.WHITE, ChatFormatting.BOLD));
        t.append(Component.literal("  ·  " + w.primaryEn()).withStyle(ChatFormatting.GRAY));
        return t;
    }

    static final class BlockProvider implements IBlockComponentProvider {
        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            Block b = accessor.getBlock();
            Word w = Vocab.BY_MC.get(BuiltInRegistries.BLOCK.getKey(b).toString());
            if (w == null) {
                w = Vocab.BY_MC.get(BuiltInRegistries.ITEM.getKey(b.asItem()).toString());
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
            Word w = Vocab.BY_MC.get(BuiltInRegistries.ENTITY_TYPE.getKey(accessor.getEntity().getType()).toString());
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
