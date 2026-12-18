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
        DqConfig.register();
        ITEMS.register("coin", () -> new net.minecraft.world.item.Item(new net.minecraft.world.item.Item.Properties()));
        ITEMS.register("blueprint", () -> new net.minecraft.world.item.Item(new net.minecraft.world.item.Item.Properties().stacksTo(1)));
        ITEMS.register(FMLJavaModLoadingContext.get().getModEventBus());
        GENERATORS.register("arena", () -> dev.deutschquest.rogue.ArenaGenerator.CODEC);
        GENERATORS.register(FMLJavaModLoadingContext.get().getModEventBus());
        FMLJavaModLoadingContext.get().getModEventBus().register(new DqConfig.Events());
        LOOT.register("structure_books", StructureBooks.CODEC);
        LOOT.register("piglin_barter", PiglinBarter.CODEC);
        LOOT.register(FMLJavaModLoadingContext.get().getModEventBus());
        DryStructure.TYPES.register(FMLJavaModLoadingContext.get().getModEventBus());
        FMLJavaModLoadingContext.get().getModEventBus().addListener(this::setup);
        MinecraftForge.EVENT_BUS.register(new Events());
        MinecraftForge.EVENT_BUS.register(new dev.deutschquest.rogue.RogueEvents());
        MinecraftForge.EVENT_BUS.register(new dev.deutschquest.rogue.Abilities());
        MinecraftForge.EVENT_BUS.register(new dev.deutschquest.rogue.StorageLock());
        MinecraftForge.EVENT_BUS.register(new Moments());
        MinecraftForge.EVENT_BUS.register(new Fishing());
        MinecraftForge.EVENT_BUS.register(new dev.deutschquest.worldgen.StructureGuard.Events());
        MinecraftForge.EVENT_BUS.register(this);
    }

    private void setup(FMLCommonSetupEvent e) {
        if (Settings.rogueRetireQuestBook) {
            dev.deutschquest.rogue.Migration.retireQuestBook();
        } else {
            QuestInstaller.install();
        }
        if (Platform.isModLoaded("waystones") && Platform.isModLoaded("balm")) {
            dev.deutschquest.compat.WaystonesCompat.init();
        }
        if (Platform.isModLoaded("nostructureoverlap")) {
            LOGGER.warn("No Structure Overlap is installed: it cancels every structure that lies within 160 blocks of a structure of another kind, in all dimensions at once. "
                    + "In a test with a large modded pack it removed about 85% of all structures, including DeutschQuest's nine sites and most villages. "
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
        Vocab.ensureLoaded();
        Packs.loadExternal();
        Lore.load();
        ScenarioService.load();
        Foci.load();
        Inhabitants.load();
        Net.register();
        LOGGER.info("DeutschQuest loaded: {} vocabulary words, {} grammar exercises, {} gates", Vocab.ALL.size(), Grammar.ALL.size(), Gates.GATES.size());
    }

    @SubscribeEvent
    public void onStarted(ServerStartedEvent e) {
        backupBeforeLearningModel(e.getServer());
        Fishing.selfCheck();
        if (System.getProperty("dq.test") != null) {
            QuestCheck.run(e.getServer());
            dev.deutschquest.perf.MemoryWatch.takeCensus("test run", false);
        }
        Packs.validate(e.getServer());
        Lore.validate(e.getServer());
        Punish.discover(e.getServer());
        Bestiary.init(e.getServer());
    }

    /** The saved data is migrated in memory when it is loaded; keep a copy of the file as it was before the adaptive model, once. */
    private static void backupBeforeLearningModel(net.minecraft.server.MinecraftServer server) {
        try {
            java.nio.file.Path dat = server.getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT).resolve("data").resolve("deutschquest.dat");
            java.nio.file.Path bak = dat.resolveSibling("deutschquest.dat.bak-before-learning-model");
            if (java.nio.file.Files.exists(dat) && !java.nio.file.Files.exists(bak)) {
                java.nio.file.Files.copy(dat, bak);
                LOGGER.info("Saved a backup of the player data before the adaptive learning model: {}", bak.getFileName());
            }
        } catch (java.io.IOException | RuntimeException ex) {
            LOGGER.warn("Could not back up deutschquest.dat: {}", ex.toString());
        }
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
            e.getDispatcher().register(net.minecraft.commands.Commands.literal("dqscenario").requires(s -> s.hasPermission(2)).then(
                    net.minecraft.commands.Commands.argument("profile", com.mojang.brigadier.arguments.StringArgumentType.word()).executes(ctx -> {
                        String profile = com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "profile");
                        var srv = ctx.getSource().getServer();
                        var fp = net.minecraftforge.common.util.FakePlayerFactory.get(srv.overworld(), new com.mojang.authlib.GameProfile(java.util.UUID.nameUUIDFromBytes(("dqs-" + profile).getBytes()), "Dq" + profile));
                        Net.testDriver = new ScenarioTestDriver(profile);
                        LOGGER.info("[test:{}] starting the council scenario with a fake player; llm {}", profile, LlmService.statusLine());
                        if (profile.equals("funk")) {
                            ScenarioService.offerListening(fp);
                        } else {
                            ScenarioService.offer(fp);
                        }
                        return 1;
                    })));
            e.getDispatcher().register(net.minecraft.commands.Commands.literal("dqgame").requires(s -> s.hasPermission(2)).then(
                    net.minecraft.commands.Commands.argument("name", com.mojang.brigadier.arguments.StringArgumentType.word()).then(
                    net.minecraft.commands.Commands.argument("pos", net.minecraft.commands.arguments.coordinates.Vec3Argument.vec3()).executes(ctx -> {
                        // test aid: start a minigame (tor, jagd, satz) for a fake player at the given position, log whether it started, then clean up
                        var lvl = ctx.getSource().getServer().overworld();
                        var at = net.minecraft.commands.arguments.coordinates.Vec3Argument.getVec3(ctx, "pos");
                        var fp = net.minecraftforge.common.util.FakePlayerFactory.get(lvl, new com.mojang.authlib.GameProfile(java.util.UUID.nameUUIDFromBytes("dqs-game".getBytes()), "Dqgame"));
                        fp.setPos(at.x, at.y > 0 ? at.y : lvl.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) at.x, (int) at.z), at.z);
                        String name = com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "name");
                        boolean ok = Minigames.start(fp, data(fp), name);
                        LOGGER.info("[test:game] {} started={}", name, ok);
                        Minigames.forget(fp);
                        return ok ? 1 : 0;
                    }))));
            e.getDispatcher().register(net.minecraft.commands.Commands.literal("dqwet").requires(s -> s.hasPermission(2)).then(
                    net.minecraft.commands.Commands.argument("x", com.mojang.brigadier.arguments.IntegerArgumentType.integer()).then(
                    net.minecraft.commands.Commands.argument("z", com.mojang.brigadier.arguments.IntegerArgumentType.integer()).executes(ctx -> {
                        // test aid: count the columns around x z (3 x 3 grid, 14 blocks apart) that have water on top of the ground
                        var lvl = ctx.getSource().getServer().overworld();
                        int cx = com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(ctx, "x");
                        int cz = com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(ctx, "z");
                        int wet = 0;
                        for (int dx = -1; dx <= 1; dx++) {
                            for (int dz = -1; dz <= 1; dz++) {
                                lvl.getChunk((cx + dx * 14) >> 4, (cz + dz * 14) >> 4); // load (generate) it first: unloaded chunks report the same height for every type
                                int top = lvl.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, cx + dx * 14, cz + dz * 14);
                                // the topmost non-air block: water counts, grass and flowers do not
                                var pos = new net.minecraft.core.BlockPos(cx + dx * 14, top - 1, cz + dz * 14);
                                if (!lvl.getBlockState(pos).getFluidState().isEmpty()) {
                                    wet++;
                                }
                            }
                        }
                        LOGGER.info("[test:wet] around {} {}: {} of 9 sample columns have water on the ground", cx, cz, wet);
                        return wet;
                    }))));
            e.getDispatcher().register(net.minecraft.commands.Commands.literal("dqpunish").requires(s -> s.hasPermission(2)).executes(ctx -> {
                var lvl = ctx.getSource().getServer().overworld();
                var fp = net.minecraftforge.common.util.FakePlayerFactory.get(lvl, new com.mojang.authlib.GameProfile(java.util.UUID.nameUUIDFromBytes("dqs-punish".getBytes()), "Dqpunish"));
                fp.setPos(8, lvl.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, 8, 8), 8);
                var d = data(fp);
                LOGGER.info("[test:punish] difficulty {} level {} creative {}", lvl.getDifficulty(), d.punishLevel < 0 ? Settings.punishLevel : d.punishLevel, fp.isCreative());
                for (int i = 0; i < 4; i++) {
                    Punish.onWrong(fp, d, "Test" + i);
                }
                long n = 0;
                for (var en : lvl.getAllEntities()) {
                    if (en.getTags().contains(Punish.TAG)) {
                        n++;
                    }
                }
                LOGGER.info("[test:punish] monsters now: {}", n);
                return 1;
            }));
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
                var cover = Journal.class.getName();
                return 1;
            }));
            e.getDispatcher().register(net.minecraft.commands.Commands.literal("dqinhabit").requires(s -> s.hasPermission(2)).then(
                    net.minecraft.commands.Commands.argument("structure", com.mojang.brigadier.arguments.StringArgumentType.word()).then(
                            net.minecraft.commands.Commands.argument("pos", net.minecraft.commands.arguments.coordinates.BlockPosArgument.blockPos()).then(
                                    net.minecraft.commands.Commands.argument("option", com.mojang.brigadier.arguments.IntegerArgumentType.integer(-1, 9)).executes(ctx -> {
                                        var lvl = ctx.getSource().getServer().overworld();
                                        String sid = com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "structure");
                                        var pos = net.minecraft.commands.arguments.coordinates.BlockPosArgument.getLoadedBlockPos(ctx, "pos");
                                        int option = com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(ctx, "option");
                                        var st = ctx.getSource().getServer().registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE).get(new net.minecraft.resources.ResourceLocation("deutschquest", sid));
                                        var fp = net.minecraftforge.common.util.FakePlayerFactory.get(lvl, new com.mojang.authlib.GameProfile(java.util.UUID.nameUUIDFromBytes("dqs-inhabit".getBytes()), "Dqinhabit"));
                                        fp.setPos(pos.getX() + 0.5, lvl.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, pos.getX(), pos.getZ()), pos.getZ() + 0.5);
                                        for (var any : lvl.structureManager().startsForStructure(net.minecraft.core.SectionPos.of(pos), st)) {
                                            LOGGER.info("[test:inhabit] start box {} pieces {}", any.getBoundingBox(), any.getPieces().size());
                                        }
                                        var start = Lore.startAt(fp, st);
                                        LOGGER.info("[test:inhabit] {} at {} -> start {}", sid, pos, start != null);
                                        if (start == null) {
                                            return 0;
                                        }
                                        Inhabitants.onStructure(fp, data(fp), "deutschquest:" + sid, start);
                                        var folk = lvl.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, new net.minecraft.world.phys.AABB(pos).inflate(40), m -> m.getTags().contains(Inhabitants.TAG) || m.getTags().contains("dq_pet"));
                                        for (var m : folk) {
                                            LOGGER.info("[test:inhabit] {} {} at {} tags {}", m.getType().builtInRegistryHolder().key().location(), m.getCustomName() == null ? "-" : m.getCustomName().getString(), m.blockPosition().toShortString(), m.getTags());
                                        }
                                        if (option >= 0) {
                                            for (var m : folk) {
                                                if (m.getTags().contains(Inhabitants.TAG)) {
                                                    int[] calls = {0};
                                                    Net.testDriver = new Net.TestDriver() {
                                                        public int choose(java.util.List<net.minecraft.network.chat.Component> lines, java.util.List<String> options) {
                                                            LOGGER.info("[test:inhabit] dialog {} options {}", lines.stream().map(net.minecraft.network.chat.Component::getString).toList(), options);
                                                            return calls[0]++ == 0 ? option : -1;
                                                        }
                                                        public String text(java.util.List<net.minecraft.network.chat.Component> lines) { return ""; }
                                                        public String write(java.util.List<net.minecraft.network.chat.Component> lines, int min, int max) { return ""; }
                                                    };
                                                    Inhabitants.onInteract(fp, m);
                                                    Net.testDriver = null;
                                                    break;
                                                }
                                            }
                                        }
                                        return 1;
                                    })))));
            e.getDispatcher().register(net.minecraft.commands.Commands.literal("dqstorage").requires(s -> s.hasPermission(2)).executes(ctx -> {
                var lvl = ctx.getSource().getServer().overworld();
                var fp = net.minecraftforge.common.util.FakePlayerFactory.get(lvl, new com.mojang.authlib.GameProfile(java.util.UUID.nameUUIDFromBytes("dqs-storage".getBytes()), "Dqstorage"));
                var pos = new net.minecraft.core.BlockPos(0, 120, 0);
                lvl.setBlock(pos, net.minecraft.world.level.block.Blocks.CHEST.defaultBlockState(), 3);
                var chest = (net.minecraft.world.level.block.entity.ChestBlockEntity) lvl.getBlockEntity(pos);
                chest.clearContent();
                chest.setItem(0, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_INGOT, 20));
                chest.setItem(1, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.TORCH, 50));
                chest.setItem(2, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.COBBLESTONE, 64));
                chest.setItem(3, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.BREAD, 64));
                fp.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, Stempel.create());
                Net.testDriver = new ScenarioTestDriver("storage");
                LOGGER.info("[test:storage] onContainer -> {}", ScenarioService.onContainer(fp, lvl, pos));
                return 1;
            }));
            e.getDispatcher().register(net.minecraft.commands.Commands.literal("dqtestway").requires(s -> s.hasPermission(2))
                    .executes(ctx -> Platform.isModLoaded("waystones") ? dev.deutschquest.compat.WaystonesCompat.test(ctx.getSource().getServer()) : 0));
        }
    }

    /** The player's saved learning/work data. */
    public static PlayerData data(ServerPlayer p) {
        return DataStore.get(p.getServer()).of(p.getUUID());
    }
}
