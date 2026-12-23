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

    /** The coin: only a picture for the camp's money (it is never handed out as an item). */
    public static final net.minecraftforge.registries.DeferredRegister<net.minecraft.world.item.Item> ITEMS =
            net.minecraftforge.registries.DeferredRegister.create(net.minecraftforge.registries.ForgeRegistries.ITEMS, MOD_ID);
    private static final net.minecraftforge.registries.DeferredRegister<com.mojang.serialization.Codec<? extends net.minecraft.world.level.chunk.ChunkGenerator>> GENERATORS =
            net.minecraftforge.registries.DeferredRegister.create(net.minecraft.core.registries.Registries.CHUNK_GENERATOR, MOD_ID);

    public DeutschQuest() {
        Toggle.init();
        DqConfig.register();
        ITEMS.register("coin", () -> new net.minecraft.world.item.Item(new net.minecraft.world.item.Item.Properties()));
        ITEMS.register("blueprint", () -> new net.minecraft.world.item.Item(new net.minecraft.world.item.Item.Properties().stacksTo(1)));
        ITEMS.register(FMLJavaModLoadingContext.get().getModEventBus());
        GENERATORS.register("arena", () -> dev.deutschquest.rogue.ArenaGenerator.CODEC);
        GENERATORS.register(FMLJavaModLoadingContext.get().getModEventBus());
        FMLJavaModLoadingContext.get().getModEventBus().register(new DqConfig.Events());
        LOOT.register("piglin_barter", PiglinBarter.CODEC);
        LOOT.register("loot_nerf", dev.deutschquest.loot.LootNerf.CODEC);
        LOOT.register(FMLJavaModLoadingContext.get().getModEventBus());
        FMLJavaModLoadingContext.get().getModEventBus().addListener(this::setup);
        MinecraftForge.EVENT_BUS.register(new Events());
        MinecraftForge.EVENT_BUS.register(new dev.deutschquest.rogue.RogueEvents());
        MinecraftForge.EVENT_BUS.register(new dev.deutschquest.rogue.Abilities());
        MinecraftForge.EVENT_BUS.register(new dev.deutschquest.rogue.StorageLock());
        MinecraftForge.EVENT_BUS.register(new dev.deutschquest.loot.LootNerf.Reload());
        MinecraftForge.EVENT_BUS.register(new dev.deutschquest.worldgen.StructureGuard.Events());
        MinecraftForge.EVENT_BUS.register(this);
    }

    private void setup(FMLCommonSetupEvent e) {
        if (Platform.isModLoaded("waystones") && Platform.isModLoaded("balm")) {
            dev.deutschquest.compat.WaystonesCompat.init();
        }
        if (Platform.isModLoaded("mowziesmobs")) {
            dev.deutschquest.compat.MowzieCompat.init();
        }
        if (Platform.isModLoaded("nostructureoverlap")) {
            LOGGER.warn("No Structure Overlap is installed: it cancels every structure that lies within 160 blocks of a structure of another kind, in all dimensions at once. "
                    + "In a test with a large modded pack it removed about 85% of all structures, including most villages. "
                    + "DeutschQuest has its own overlap guard that only cancels structures whose pieces really touch, so the guard stays off while No Structure Overlap is installed. Remove that mod for normal structure density.");
        } else if (Settings.structureGuard) {
            dev.deutschquest.worldgen.StructureGuard.enabled = true;
            LOGGER.info("Structure guard on: structures that would grow into another one are cancelled, the rarer kind wins (settings: structureGuard*)");
        }
        boolean client = net.minecraftforge.fml.loading.FMLEnvironment.dist.isClient();
        if (Settings.optimizationCheck) {
            dev.deutschquest.perf.OptimizationCheck.start(client);
        }
        dev.deutschquest.perf.MemoryWatch.start(client);
        Net.register();
        LOGGER.info("DeutschQuest loaded");
    }

    @SubscribeEvent
    public void onStarted(ServerStartedEvent e) {
        if (System.getProperty("dq.test") != null) {
            dev.deutschquest.perf.MemoryWatch.takeCensus("test run", false);
        }
        Bestiary.init(e.getServer());
    }

    @SubscribeEvent
    public void onCommands(RegisterCommandsEvent e) {
        Commands.register(e.getDispatcher());
        if (System.getProperty("dq.test") != null) {
            e.getDispatcher().register(net.minecraft.commands.Commands.literal("dqbestiary").requires(s -> s.hasPermission(2)).executes(ctx -> {
                var lvl = ctx.getSource().getServer().overworld();
                var fp = net.minecraftforge.common.util.FakePlayerFactory.get(lvl, new com.mojang.authlib.GameProfile(java.util.UUID.nameUUIDFromBytes("dqs-bestiary".getBytes()), "Dqbestiary"));
                PlayerData d = data(fp);
                Bestiary.see(fp, d, "minecraft:cow");
                Bestiary.see(fp, d, "minecraft:zombie");
                d.beastKills.put("minecraft:zombie", 3);
                d.beastDrops.put("minecraft:zombie", new java.util.LinkedHashSet<>(java.util.List.of("minecraft:rotten_flesh", "minecraft:iron_ingot")));
                var root = Bestiary.page(fp, Bestiary.ROOT);
                LOGGER.info("[test:bestiary] stats '{}' sections {}", root.stats(), root.sections().stream().map(x -> x.name() + " " + x.found() + "/" + x.total()).toList());
                var mc = Bestiary.page(fp, Bestiary.ROOT + ":minecraft");
                for (var en : mc.entries().stream().limit(3).toList()) {
                    LOGGER.info("[test:bestiary] {} | {} | {} | drops={} | {}", en.title(), en.level(), en.text().replace('\n', '/'), en.answer(), en.rule());
                }
                LOGGER.info("[test:bestiary] minecraft entries {} (first unseen at {})", mc.entries().size(), mc.entries().stream().filter(x -> x.title().equals("???")).findFirst().map(x -> mc.entries().indexOf(x)).orElse(-1));
                return 1;
            }));
        }
    }

    /** The player's saved data (the bestiary). */
    public static PlayerData data(ServerPlayer p) {
        return DataStore.get(p.getServer()).of(p.getUUID());
    }
}
