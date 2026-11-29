package dev.deutschquest;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(DeutschQuest.MOD_ID)
public class DeutschQuest {
    public static final String MOD_ID = "deutschquest";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    private static final net.minecraftforge.registries.DeferredRegister<com.mojang.serialization.Codec<? extends net.minecraftforge.common.loot.IGlobalLootModifier>> LOOT =
            net.minecraftforge.registries.DeferredRegister.create(net.minecraftforge.registries.ForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, MOD_ID);

    public DeutschQuest() {
        LOOT.register("structure_books", StructureBooks.CODEC);
        LOOT.register(FMLJavaModLoadingContext.get().getModEventBus());
        FMLJavaModLoadingContext.get().getModEventBus().addListener(this::setup);
        MinecraftForge.EVENT_BUS.register(new Events());
        MinecraftForge.EVENT_BUS.register(new Moments());
        MinecraftForge.EVENT_BUS.register(new Fishing());
        MinecraftForge.EVENT_BUS.register(this);
    }

    private void setup(FMLCommonSetupEvent e) {
        Settings.load();
        QuestInstaller.install();
        if (Platform.isModLoaded("waystones") && Platform.isModLoaded("balm")) {
            dev.deutschquest.compat.WaystonesCompat.init();
        }
        Vocab.ensureLoaded();
        Packs.loadExternal();
        Lore.load();
        Net.register();
        LOGGER.info("DeutschQuest loaded: {} vocabulary words, {} grammar exercises, {} gates", Vocab.ALL.size(), Grammar.ALL.size(), Gates.GATES.size());
    }

    @SubscribeEvent
    public void onStarted(ServerStartedEvent e) {
        Fishing.selfCheck();
        if (System.getProperty("dq.test") != null) {
            QuestCheck.run(e.getServer());
        }
        Packs.validate(e.getServer());
        Lore.validate(e.getServer());
        Punish.discover(e.getServer());
    }

    @SubscribeEvent
    public void onCommands(RegisterCommandsEvent e) {
        Commands.register(e.getDispatcher());
        if (System.getProperty("dq.test") != null) {
            e.getDispatcher().register(net.minecraft.commands.Commands.literal("dqbox").requires(s -> s.hasPermission(2)).then(
                    net.minecraft.commands.Commands.argument("structure", com.mojang.brigadier.arguments.StringArgumentType.word()).executes(ctx -> {
                        var srv = ctx.getSource().getServer();
                        var lvl = srv.overworld();
                        var reg = srv.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE);
                        var st = reg.get(new net.minecraft.resources.ResourceLocation("deutschquest", com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "structure")));
                        var player = ctx.getSource().getPlayerOrException();
                        for (var start : lvl.structureManager().startsForStructure(net.minecraft.core.SectionPos.of(player.blockPosition()), st)) {
                            LOGGER.info("[test] start box {} pieces {} insideStart {}", start.getBoundingBox(), start.getPieces().size(),
                                    lvl.structureManager().getStructureAt(player.blockPosition(), st).isValid());
                        }
                        LOGGER.info("[test] at {} startBoxValid={} insideStructure={}", player.blockPosition(), lvl.structureManager().getStructureAt(player.blockPosition(), st).isValid(), Lore.insideStructure(player, st));
                        return 1;
                    })));
            e.getDispatcher().register(net.minecraft.commands.Commands.literal("dqtestway").requires(s -> s.hasPermission(2))
                    .executes(ctx -> Platform.isModLoaded("waystones") ? dev.deutschquest.compat.WaystonesCompat.test(ctx.getSource().getServer()) : 0));
        }
    }

    /** The player's saved learning/work data. */
    public static PlayerData data(ServerPlayer p) {
        return DataStore.get(p.getServer()).of(p.getUUID());
    }
}
