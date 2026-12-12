package dev.deutschquest;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.stream.Collectors;

import dev.deutschquest.Answers.Verdict;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

/**
 * Minigames that pop up now and then while you play, plus German challenges built into normal gameplay
 * (bonus loot questions, a riddle before you may sleep, a victory speech after a boss).
 * Everything runs on the server, so no client install is needed.
 */
public final class Minigames {
    public static final String TAG = "dq_mini";
    private static final Random RNG = new Random();
    private static final Map<UUID, Game> GAMES = new HashMap<>();
    private static final Map<UUID, Long> NEXT = new HashMap<>();
    private static final Map<UUID, Long> LAST_LOOT = new HashMap<>();
    /** One-shot questions with a time limit: player to {expiry millis, fail action}. */
    private static final Map<UUID, Object[]> ONESHOT = new HashMap<>();

    private Minigames() {}

    // ================================================================== framework

    private abstract static class Game {
        final String name;
        boolean done = false;

        Game(String name) {
            this.name = name;
        }

        abstract boolean start(ServerPlayer p, PlayerData d);

        /** Called once per second. */
        abstract void tick(ServerPlayer p, PlayerData d, long now);

        void cleanup(ServerPlayer p) {}
    }

    public static boolean active(UUID id) {
        return GAMES.containsKey(id);
    }

    public static void forget(ServerPlayer p) {
        Game g = GAMES.remove(p.getUUID());
        if (g != null) {
            g.cleanup(p);
        }
        NEXT.remove(p.getUUID());
        LAST_LOOT.remove(p.getUUID());
        ONESHOT.remove(p.getUUID());
    }

    private static long randomDelayMs() {
        int min = Settings.minigameMinMinutes;
        int max = Settings.minigameMaxMinutes;
        return (min + RNG.nextInt(max - min + 1)) * 60_000L + RNG.nextInt(30_000);
    }

    /** Chat questions need a timeout; screen questions pause the game and cannot be abandoned, so they need none. */
    private static void oneshot(ServerPlayer p, UUID id, Object[] v) {
        if (!Net.supportsScreen(p)) {
            ONESHOT.put(id, v);
        }
    }

    public static boolean busy(ServerPlayer p, PlayerData d) {
        return GAMES.containsKey(p.getUUID()) || Quiz.hasPending(p.getUUID())
                || p.isSpectator() || p.isCreative() || p.isSleeping() || p.isInWater()
                || p.level().dimension() != Level.OVERWORLD || !p.onGround();
    }

    /** A game that just finished (win or loss) is cleaned up and removed right away, not on the next tick. */
    private static void settle(ServerPlayer p) {
        Game g = GAMES.get(p.getUUID());
        if (g != null && g.done) {
            GAMES.remove(p.getUUID());
            g.cleanup(p);
            NEXT.put(p.getUUID(), System.currentTimeMillis() + randomDelayMs());
        }
    }

    /** Called once per second for every online player. */
    public static void tick(ServerPlayer p, PlayerData d) {
        UUID id = p.getUUID();
        long now = System.currentTimeMillis();
        Game g = GAMES.get(id);
        if (g != null) {
            g.tick(p, d, now);
            if (g.done) {
                GAMES.remove(id);
                g.cleanup(p);
                NEXT.put(id, now + randomDelayMs());
            }
            return;
        }
        Object[] one = ONESHOT.get(id);
        if (one != null && now > (Long) one[0]) {
            ONESHOT.remove(id);
            if (Quiz.hasCallback(id)) {
                Quiz.cancel(p);
                ((Runnable) one[1]).run();
            }
        }
        Long next = NEXT.get(id);
        if (next == null) {
            NEXT.put(id, now + randomDelayMs());
            return;
        }
        if (now < next) {
            return;
        }
        if (busy(p, d)) {
            NEXT.put(id, now + 20_000);
            return;
        }
        // Only the sentence builder interrupts by itself: it is a centred screen that freezes the game. The two real-time games (gates, word hunt)
        // need the player's hands, so they are played at their own places (see Inhabitants: Torhalle and Jagdhof).
        if (!start(p, d, "satz")) {
            NEXT.put(id, now + 30_000);
        }
    }

    /** Starts a minigame by name: tor, jagd or satz. */
    public static boolean start(ServerPlayer p, PlayerData d, String name) {
        UUID id = p.getUUID();
        if (!Settings.classicFeatures || GAMES.containsKey(id) || Quiz.hasPending(id) || dev.deutschquest.rogue.Dims.isRun(p.level().dimension())) {
            return false; // minigames are off (and never on an expedition)
        }
        Game g = switch (name) {
            case "tor" -> new TorGame();
            case "jagd" -> new JagdGame();
            case "satz" -> new SatzGame(false);
            default -> null;
        };
        if (g == null) {
            return false;
        }
        if (!g.start(p, d)) {
            g.cleanup(p);
            return false;
        }
        GAMES.put(id, g);
        return true;
    }

    // ================================================================== rewards

    private static void win(ServerPlayer p, PlayerData d, String what, int bonusLevels) {
        d.wins++;
        d.winsToday++;
        p.giveExperienceLevels(2 + bonusLevels);
        ItemStack reward = switch (RNG.nextInt(6)) {
            case 0 -> new ItemStack(Items.EMERALD, 1 + RNG.nextInt(2));
            case 1 -> new ItemStack(Items.GOLD_INGOT, 2);
            case 2 -> new ItemStack(Items.COOKED_BEEF, 4);
            case 3 -> new ItemStack(Items.IRON_INGOT, 3);
            case 4 -> new ItemStack(Items.EXPERIENCE_BOTTLE, 4);
            default -> RNG.nextInt(100) < 15 ? new ItemStack(Items.DIAMOND, 1) : new ItemStack(Items.ARROW, 16);
        };
        // describe the reward first: handing it over empties the stack, and an empty stack is called "Luft" (air)
        int rewardCount = reward.getCount();
        Component rewardName = reward.getHoverName().copy().withStyle(ChatFormatting.WHITE);
        Quiz.give(p, reward);
        Msg.title(p, Msg.bi("Gewonnen!", "You won!", ChatFormatting.GREEN), Component.literal(what).withStyle(ChatFormatting.YELLOW));
        p.sendSystemMessage(Msg.bi("✔ " + what + " geschafft! Belohnung: ", "Done! Reward: ", ChatFormatting.GREEN)
                .append(Component.literal(rewardCount + "x ").withStyle(ChatFormatting.WHITE))
                .append(rewardName).append(Component.literal(" + Erfahrung").withStyle(ChatFormatting.GRAY)));
        Msg.sound(p, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.0f);
    }

    private static void lose(ServerPlayer p, PlayerData d, String why) {
        d.losses++;
        p.sendSystemMessage(Msg.bi("✘ " + why, "Not this time.", ChatFormatting.RED)
                .append(Component.literal(" Nächstes Mal! ").withStyle(ChatFormatting.GRAY)));
        Msg.sound(p, SoundEvents.VILLAGER_NO, 1.0f);
    }

    private static String label(Word w) {
        return w.isNoun() ? w.full() : w.de();
    }

    // ================================================================== Artikel-Tore

    /** Three coloured gates: run to the one with the right article before time runs out. */
    private static final class TorGame extends Game {
        static final int SECONDS = 14;
        final List<BlockPos> floor = new ArrayList<>();
        final List<BlockState> original = new ArrayList<>();
        final List<ArmorStand> stands = new ArrayList<>();
        final String[] articles = {"der", "die", "das"};
        final BlockPos[] centers = new BlockPos[3];
        /** blocks above the platforms that were cleared (plants, leaves) with their original state, restored in cleanup */
        final List<BlockPos> clearedAbove = new ArrayList<>();
        final List<BlockState> clearedAboveState = new ArrayList<>();
        Word word;
        long end;

        /** True and fills floor/centers if three 3x3 platforms fit at this distance in this direction without touching water, containers or solid obstacles. */
        private boolean layout(ServerLevel w, BlockPos base, Direction f, int dist) {
            floor.clear();
            clearedAbove.clear();
            clearedAboveState.clear();
            Direction side = f.getClockWise();
            for (int i = 0; i < 3; i++) {
                BlockPos c = base.relative(f, dist).relative(side, (i - 1) * 4);
                centers[i] = c;
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        BlockPos b = c.offset(dx, 0, dz);
                        BlockState at = w.getBlockState(b);
                        if (!at.getFluidState().isEmpty() || !w.getFluidState(b.below()).isEmpty() || at.hasBlockEntity() || at.getDestroySpeed(w, b) < 0
                                || w.getBlockState(b.below()).isAir() && w.getBlockState(b.below(2)).isAir()) {
                            return false;
                        }
                        for (int up = 1; up <= 2; up++) {
                            BlockState st = w.getBlockState(b.above(up));
                            if (!st.getFluidState().isEmpty() || st.hasBlockEntity()) {
                                return false;
                            }
                            boolean clearable = st.isAir() || st.canBeReplaced() || st.getCollisionShape(w, b.above(up)).isEmpty() || st.is(net.minecraft.tags.BlockTags.LEAVES);
                            if (!clearable) {
                                return false;
                            }
                        }
                        floor.add(b);
                    }
                }
            }
            return true;
        }

        TorGame() {
            super("Artikel-Tore");
        }

        @Override
        boolean start(ServerPlayer p, PlayerData d) {
            Item pick = pickNoun(d);
            if (pick == null) {
                return false;
            }
            word = pick.word;
            ServerLevel w = p.serverLevel();
            // the three gates need a free strip in front of the player; grass, flowers and leaves are cleared for the game and restored afterwards,
            // so try every direction and two distances instead of giving up when the ground is not perfectly flat
            Direction[] dirs = {p.getDirection(), p.getDirection().getClockWise(), p.getDirection().getCounterClockWise(), p.getDirection().getOpposite()};
            BlockPos base = p.blockPosition().below();
            boolean placed = false;
            for (Direction f : dirs) {
                for (int dist : new int[] {6, 8}) {
                    if (layout(w, base, f, dist)) {
                        placed = true;
                        break;
                    }
                }
                if (placed) {
                    break;
                }
            }
            if (!placed) {
                floor.clear();
                clearedAbove.clear();
                return false;
            }
            Block[] colors = {Blocks.BLUE_CONCRETE, Blocks.RED_CONCRETE, Blocks.LIME_CONCRETE};
            ChatFormatting[] fc = {ChatFormatting.BLUE, ChatFormatting.RED, ChatFormatting.GREEN};
            for (BlockPos b : floor) {
                original.add(w.getBlockState(b));
                for (int up = 1; up <= 2; up++) {
                    BlockState st = w.getBlockState(b.above(up));
                    if (!st.isAir()) {
                        clearedAbove.add(b.above(up));
                        clearedAboveState.add(st);
                        w.setBlock(b.above(up), Blocks.AIR.defaultBlockState(), 3);
                    }
                }
            }
            for (int i = 0; i < 3; i++) {
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        w.setBlock(centers[i].offset(dx, 0, dz), colors[i].defaultBlockState(), 3);
                    }
                }
                ArmorStand stand = new ArmorStand(w, centers[i].getX() + 0.5, centers[i].getY() + 1.0, centers[i].getZ() + 0.5);
                stand.setInvisible(true);
                stand.setNoGravity(true);
                stand.setInvulnerable(true);
                stand.setCustomName(Component.literal(articles[i].toUpperCase()).withStyle(fc[i], ChatFormatting.BOLD));
                stand.setCustomNameVisible(true);
                stand.addTag(TAG);
                w.addFreshEntity(stand);
                stands.add(stand);
            }
            end = System.currentTimeMillis() + SECONDS * 1000L;
            p.sendSystemMessage(Component.literal("\n── ").withStyle(ChatFormatting.DARK_GRAY)
                    .append(Msg.bi("Artikel-Tore!", "Article gates!", ChatFormatting.GOLD)));
            p.sendSystemMessage(Msg.bi("Lauf zum richtigen Tor: ", "Run to the right gate: ", ChatFormatting.YELLOW)
                    .append(Component.literal("___ " + word.de()).withStyle(ChatFormatting.WHITE, ChatFormatting.BOLD))
                    .append(Component.literal("  (" + word.primaryEn() + ")  " + SECONDS + " s").withStyle(ChatFormatting.GRAY))
                    .append(Component.literal("\n  blau = der · rot = die · grün = das").withStyle(ChatFormatting.DARK_GRAY)));
            Msg.sound(p, SoundEvents.BELL_BLOCK, 1.2f);
            return true;
        }

        @Override
        void tick(ServerPlayer p, PlayerData d, long now) {
            long left = (end - now + 999) / 1000;
            if (left > 0) {
                Msg.actionbar(p, Component.literal("Artikel-Tore: noch " + left + " s  ·  ___ " + word.de()).withStyle(ChatFormatting.YELLOW));
                return;
            }
            int on = -1;
            BlockPos feet = p.blockPosition().below();
            for (int i = 0; i < 3; i++) {
                if (Math.abs(feet.getX() - centers[i].getX()) <= 1 && Math.abs(feet.getZ() - centers[i].getZ()) <= 1
                        && Math.abs(feet.getY() - centers[i].getY()) <= 1) {
                    on = i;
                }
            }
            done = true;
            if (on >= 0 && articles[on].equals(word.article())) {
                win(p, d, "Artikel-Tore: " + word.full(), 0);
            } else {
                lose(p, "Richtig wäre: " + word.full() + (on < 0 ? " (du standest auf keinem Tor)." : "."), d);
            }
        }

        @Override
        void cleanup(ServerPlayer p) {
            ServerLevel w = p.serverLevel();
            for (int i = 0; i < floor.size() && i < original.size(); i++) {
                w.setBlock(floor.get(i), original.get(i), 3);
            }
            floor.clear();
            for (int i = 0; i < clearedAbove.size(); i++) {
                w.setBlock(clearedAbove.get(i), clearedAboveState.get(i), 3);
            }
            clearedAbove.clear();
            clearedAboveState.clear();
            for (ArmorStand s : stands) {
                s.discard();
            }
            stands.clear();
        }
    }

    private static void lose(ServerPlayer p, String why, PlayerData d) {
        lose(p, d, why);
    }

    // ================================================================== Wortjagd

    /** Mobs carry German words as name tags: kill the one that matches the English meaning. */
    private static final class JagdGame extends Game {
        static final int SECONDS = 45;
        final List<Entity> mobs = new ArrayList<>();
        Word word;
        Mob target;
        int wrong = 0;
        long end;

        JagdGame() {
            super("Wortjagd");
        }

        @Override
        boolean start(ServerPlayer p, PlayerData d) {
            Item pick = pickWord(d, null);
            if (pick == null) {
                return false;
            }
            word = pick.word;
            List<Word> pool = Vocab.ALL.stream()
                    .filter(w -> Levels.inRange(d, w) && !Vocab.siblings(word).contains(w) && w.category().equals(word.category()))
                    .collect(Collectors.toList());
            if (pool.size() < 3) {
                pool = Vocab.ALL.stream().filter(w -> !Vocab.siblings(word).contains(w)).collect(Collectors.toList());
            }
            Collections.shuffle(pool, RNG);
            List<Word> words = new ArrayList<>(pool.subList(0, 3));
            words.add(RNG.nextInt(4), word);
            ServerLevel w = p.serverLevel();
            for (int i = 0; i < 4; i++) {
                double angle = i * Math.PI / 2 + RNG.nextDouble() * 0.4;
                double x = p.getX() + Math.cos(angle) * 5;
                double z = p.getZ() + Math.sin(angle) * 5;
                BlockPos at = BlockPos.containing(x, p.getY(), z);
                int tries = 0;
                while (tries++ < 4 && !w.getBlockState(at).isAir()) {
                    at = at.above();
                }
                while (tries++ < 8 && w.getBlockState(at.below()).isAir()) {
                    at = at.below();
                }
                var mob = EntityType.CHICKEN.create(w);
                if (mob == null) {
                    return false;
                }
                mob.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, RNG.nextFloat() * 360f, 0f);
                mob.setCustomName(Component.literal(label(words.get(i))).withStyle(ChatFormatting.WHITE, ChatFormatting.BOLD));
                mob.setCustomNameVisible(true);
                mob.setPersistenceRequired();
                mob.addTag(TAG);
                mob.addTag(TAG + ":" + (words.get(i) == word ? "right" : "wrong"));
                w.addFreshEntity(mob);
                mobs.add(mob);
                if (words.get(i) == word) {
                    target = mob;
                }
            }
            end = System.currentTimeMillis() + SECONDS * 1000L;
            p.sendSystemMessage(Component.literal("\n── ").withStyle(ChatFormatting.DARK_GRAY)
                    .append(Msg.bi("Wortjagd!", "Word hunt!", ChatFormatting.GOLD)));
            p.sendSystemMessage(Msg.bi("Töte das Huhn mit dem passenden Wort: ", "Kill the chicken wearing the matching word: ", ChatFormatting.YELLOW)
                    .append(Component.literal("\"" + word.primaryEn() + "\"").withStyle(ChatFormatting.WHITE, ChatFormatting.BOLD))
                    .append(Component.literal("  (" + SECONDS + " s, zwei Fehlversuche)").withStyle(ChatFormatting.GRAY)));
            Msg.sound(p, SoundEvents.BELL_BLOCK, 0.9f);
            return true;
        }

        void killed(ServerPlayer p, PlayerData d, Entity e) {
            if (done || !e.getTags().contains(TAG)) {
                return;
            }
            if (e.getTags().contains(TAG + ":right")) {
                done = true;
                win(p, d, "Wortjagd: " + word.full(), 0);
            } else {
                wrong++;
                p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 2));
                p.sendSystemMessage(Msg.bi("✘ Falsches Wort: " + ((Mob) e).getCustomName().getString(), "Wrong word.", ChatFormatting.RED));
                if (wrong >= 2) {
                    done = true;
                    lose(p, "Gesucht war: " + label(word), d);
                }
            }
        }

        @Override
        void tick(ServerPlayer p, PlayerData d, long now) {
            long left = (end - now + 999) / 1000;
            if (left > 0) {
                Msg.actionbar(p, Component.literal("Wortjagd: noch " + left + " s  ·  \"" + word.primaryEn() + "\"").withStyle(ChatFormatting.YELLOW));
                return;
            }
            done = true;
            lose(p, "Zeit abgelaufen. Gesucht war: " + label(word), d);
        }

        @Override
        void cleanup(ServerPlayer p) {
            for (Entity e : mobs) {
                e.discard();
            }
            mobs.clear();
        }
    }

    /** Called when a player kills something. Handles Wortjagd mobs, victory speeches and bonus questions. */
    public static void onKill(ServerPlayer p, LivingEntity victim) {
        PlayerData d = DeutschQuest.data(p);
        Game g = GAMES.get(p.getUUID());
        if (victim.getTags().contains(TAG)) {
            if (g instanceof JagdGame jg) {
                jg.killed(p, d, victim);
                settle(p);
            }
            return;
        }
        if (p.isCreative()) {
            return;
        }
        if (!Settings.classicFeatures) {
            return;
        }
        if (victim.getMaxHealth() >= Settings.bossHealth && !GAMES.containsKey(p.getUUID()) && !Quiz.hasPending(p.getUUID())) {
            Game speech = new SatzGame(true);
            if (speech.start(p, d)) {
                GAMES.put(p.getUUID(), speech);
            }
            return;
        }
        if (victim instanceof Mob && !GAMES.containsKey(p.getUUID())) {
            lootQuestion(p, d, victim.level() instanceof ServerLevel sw ? sw : p.serverLevel(), victim.blockPosition(), null, null, victim.getMaxHealth());
        }
    }

    // ================================================================== Satzbau

    /** Click the words into the right order to rebuild a real sentence. */
    private static final class SatzGame extends Game {
        /** Prefix of the label of a word that is already placed; the question screen shows such an option greyed out and does not accept a click on it. */
        static final String USED = Net.USED_PREFIX;
        final boolean victory;
        List<String> tokens;
        List<String> shuffled;
        final List<Integer> used = new ArrayList<>();
        Word word;
        int errors = 0;
        long end;

        SatzGame(boolean victory) {
            super(victory ? "Siegesrede" : "Satzbau");
            this.victory = victory;
        }

        @Override
        boolean start(ServerPlayer p, PlayerData d) {
            List<Word> pool = Vocab.ALL.stream()
                    .filter(w -> w.hasExample() && Levels.inRange(d, w) && w.exampleFull().split(" ").length >= 5 && w.exampleFull().split(" ").length <= 12)
                    .collect(Collectors.toList());
            if (pool.isEmpty()) {
                pool = Vocab.ALL.stream().filter(w -> w.hasExample() && w.exampleFull().split(" ").length >= 5 && w.exampleFull().split(" ").length <= 12)
                        .collect(Collectors.toList());
            }
            if (pool.isEmpty()) {
                return false;
            }
            word = pool.get(RNG.nextInt(pool.size()));
            tokens = new ArrayList<>(List.of(word.exampleFull().split(" ")));
            shuffled = new ArrayList<>(tokens);
            int guard = 0;
            do {
                Collections.shuffle(shuffled, RNG);
            } while (shuffled.equals(tokens) && guard++ < 10);
            // On a client with the mod the sentence is built on a centred screen that freezes the game, so there is no time limit; in the chat there is one
            end = Net.supportsScreen(p) ? Long.MAX_VALUE : System.currentTimeMillis() + 75_000L;
            Msg.sound(p, SoundEvents.BELL_BLOCK, 1.1f);
            return ask(p, "");
        }

        /** One step: the words so far and the words that are left as buttons on the centred screen (or in the chat). */
        boolean ask(ServerPlayer p, String note) {
            StringBuilder sofar = new StringBuilder();
            for (int i : used) {
                sofar.append(shuffled.get(i)).append(' ');
            }
            List<Component> lines = new ArrayList<>();
            lines.add(Component.literal("── ").withStyle(ChatFormatting.DARK_GRAY)
                    .append(Msg.bi(victory ? "Siegesrede!" : "Satzbau!", victory ? "Victory speech!" : "Sentence builder!", ChatFormatting.GOLD)));
            lines.add(Msg.bi("Wähle die Wörter in der richtigen Reihenfolge:", "Pick the words in the right order:", ChatFormatting.YELLOW));
            lines.add(Component.literal("  " + word.exampleEnClean()).withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
            // the line has the same length at every step (blanks for the words still missing), and the note line is always there, so the buttons below
            // never move up or down while the sentence is built
            StringBuilder missing = new StringBuilder();
            for (int k = used.size(); k < tokens.size(); k++) {
                missing.append("_".repeat(Math.max(1, tokens.get(k).length()))).append(' ');
            }
            lines.add(Component.literal(" ▶ " + sofar).withStyle(ChatFormatting.GREEN).append(Component.literal(missing.toString().trim()).withStyle(ChatFormatting.DARK_GRAY)));
            lines.add(note.isEmpty() ? Component.literal("\u00a0") : Component.literal(note).withStyle(ChatFormatting.RED));
            // every word keeps its number and its place on the screen for the whole sentence; a word that is placed stays in the list, marked with a tick
            // (the screen greys it out), so the player can click quickly without looking for where a word went
            List<String> labels = new ArrayList<>();
            for (int i = 0; i < shuffled.size(); i++) {
                labels.add(used.contains(i) ? USED + shuffled.get(i) : shuffled.get(i));
            }
            return Net.dialog(p, lines, labels, idx -> {
                if (done) {
                    return;
                }
                if (idx < 0 || idx >= shuffled.size() || used.contains(idx)) { // the screen cannot be abandoned; a word that is already placed does nothing
                    ask(p, note);
                    return;
                }
                click(p, DeutschQuest.data(p), idx);
                settle(p);
            });
        }

        void click(ServerPlayer p, PlayerData d, int idx) {
            if (done || idx < 0 || idx >= shuffled.size() || used.contains(idx)) {
                return;
            }
            String expected = tokens.get(used.size());
            if (!shuffled.get(idx).equals(expected)) {
                errors++;
                Msg.sound(p, SoundEvents.NOTE_BLOCK_BASS, 0.8f);
                if (errors >= 3) {
                    done = true;
                    lose(p, "So lautet der Satz: " + word.exampleFull(), d);
                } else {
                    ask(p, "✘ Nicht an dieser Stelle (" + errors + "/3).");
                }
                return;
            }
            used.add(idx);
            Msg.sound(p, SoundEvents.EXPERIENCE_ORB_PICKUP, 1.2f);
            if (used.size() == tokens.size()) {
                done = true;
                p.sendSystemMessage(Component.literal(" ✔ " + word.exampleFull()).withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD));
                win(p, d, victory ? "Siegesrede" : "Satzbau", victory ? 3 : 0);
                if (victory) {
                    Quiz.give(p, new ItemStack(Items.DIAMOND, 2));
                }
            } else {
                ask(p, "");
            }
        }

        @Override
        void tick(ServerPlayer p, PlayerData d, long now) {
            if (end == Long.MAX_VALUE) {
                return; // the centred screen has no time limit
            }
            long left = (end - now + 999) / 1000;
            if (left > 0) {
                if (left % 15 == 0) {
                    Msg.actionbar(p, Component.literal((victory ? "Siegesrede" : "Satzbau") + ": noch " + left + " s").withStyle(ChatFormatting.YELLOW));
                }
                return;
            }
            done = true;
            lose(p, "Zeit abgelaufen. So lautet der Satz: " + word.exampleFull(), d);
        }
    }

    /** /deutsch satz N : the player clicked a word button. */
    public static void satzClick(ServerPlayer p, int number) {
        Game g = GAMES.get(p.getUUID());
        if (g instanceof SatzGame) {
            p.sendSystemMessage(Msg.bi("Die Wörter wählst du auf dem Bildschirm in der Mitte.", "Pick the words on the screen in the middle.", ChatFormatting.YELLOW));
        } else {
            p.sendSystemMessage(Msg.bi("Gerade läuft kein Satzbau.", "No sentence game is running.", ChatFormatting.YELLOW));
        }
    }

    // ================================================================== bonus loot question

    static boolean isRipeCrop(BlockState state) {
        return state.getBlock() instanceof net.minecraft.world.level.block.CropBlock cb && cb.isMaxAge(state);
    }

    private static boolean isOre(BlockState state) {
        String path = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
        return path.endsWith("_ore") || path.equals("ancient_debris") || path.endsWith("_cluster");
    }

    /** Mining an ore sometimes asks a question: a right answer doubles the drop. */
    public static void onBlockBroken(ServerPlayer p, ServerLevel world, BlockPos pos, BlockState state, BlockEntity be) {
        if (!isOre(state) && !isRipeCrop(state)) {
            return;
        }
        PlayerData d = DeutschQuest.data(p);
        if (p.isCreative()) {
            return;
        }
        lootQuestion(p, d, world, pos, state, be, 0);
    }

    private static void lootQuestion(ServerPlayer p, PlayerData d, ServerLevel world, BlockPos pos, BlockState state, BlockEntity be, float mobHealth) {
        UUID id = p.getUUID();
        if (!Settings.classicFeatures) {
            return;
        }
        long now = System.currentTimeMillis();
        Long last = LAST_LOOT.get(id);
        if (GAMES.containsKey(id) || Quiz.hasPending(id) || RNG.nextDouble() >= Settings.lootQuestionChance
                || (last != null && now - last < Settings.lootQuestionCooldownSeconds * 1000L)) {
            return;
        }
        Item pick = pickWord(d, null);
        if (pick == null) {
            return;
        }
        LAST_LOOT.put(id, now);
        ItemStack tool = p.getMainHandItem().copy();
        p.sendSystemMessage(Msg.bi("Beutefrage! Richtig antworten = " + (state != null ? "doppelte Beute." : "Bonus-Erfahrung und ein Extra."),
                "Loot question! Answer right for " + (state != null ? "double loot." : "a bonus."), ChatFormatting.GOLD));
        oneshot(p, id, new Object[] {now + 20_000L, (Runnable) () ->
                p.sendSystemMessage(Msg.bi("Zeit abgelaufen, keine Bonusbeute.", "Time is up.", ChatFormatting.GRAY))});
        Quiz.ask(p, pick.word, false, v -> {
            ONESHOT.remove(id);
            if (v != Verdict.CORRECT) {
                return;
            }
            if (state != null) {
                List<ItemStack> drops = Block.getDrops(state, world, pos, be, p, tool);
                for (ItemStack s : drops) {
                    Block.popResource(world, pos, s);
                }
                p.sendSystemMessage(Msg.bi("✔ Doppelte Beute!", "Double loot!", ChatFormatting.GREEN));
            } else {
                ExperienceOrb.award(world, p.position(), 10 + (int) Math.min(40, mobHealth));
                Quiz.give(p, RNG.nextBoolean() ? new ItemStack(Items.IRON_NUGGET, 6) : new ItemStack(Items.BREAD, 3));
                p.sendSystemMessage(Msg.bi("✔ Beute-Bonus!", "Loot bonus!", ChatFormatting.GREEN));
            }
        });
    }

    // ================================================================== found something new from a mod

    /** A practised word from a modded item/mob was just discovered: ask about it for a little bonus. */
    public static void discoveryQuestion(ServerPlayer p, Word w) {
        UUID id = p.getUUID();
        PlayerData d = DeutschQuest.data(p);
        long now = System.currentTimeMillis();
        Long last = LAST_LOOT.get(id);
        if (busy(p, d) || (last != null && now - last < 30_000L) || !Calm.ready(id, now)) {
            return;
        }
        Calm.asked(id, now);
        LAST_LOOT.put(id, now);
        p.sendSystemMessage(Msg.bi("Neuer Fund! Weißt du, wie man das auf Deutsch sagt?", "New find! Do you know the German word?", ChatFormatting.LIGHT_PURPLE));
        oneshot(p, id, new Object[] {now + 20_000L, (Runnable) () -> p.sendSystemMessage(Msg.bi("Zeit abgelaufen.", "Time is up.", ChatFormatting.GRAY))});
        Quiz.ask(p, w, false, v -> {
            ONESHOT.remove(id);
            if (v == Verdict.CORRECT) {
                p.giveExperiencePoints(15);
                p.sendSystemMessage(Msg.bi("✔ Richtig! +15 Erfahrung.", "Correct! +15 XP.", ChatFormatting.GREEN));
            }
        });
    }

    // ================================================================== good-night riddle

    /** Returns true if sleeping is allowed right now; otherwise starts the riddle. */
    public static boolean allowSleep(ServerPlayer p) {
        if (!Settings.classicFeatures || !Settings.sleepChallenge || p.isCreative()) {
            return true;
        }
        PlayerData d = DeutschQuest.data(p);
        long now = System.currentTimeMillis();
        if (d.sleepOkUntil > now || p.serverLevel().isDay()) {
            return true;
        }
        if (Quiz.hasPending(p.getUUID())) {
            p.sendSystemMessage(Msg.bi("Beantworte zuerst die Frage.", "Answer the question first.", ChatFormatting.YELLOW));
            return false;
        }
        Item pick = pickWord(d, null);
        if (pick == null) {
            return true;
        }
        UUID id = p.getUUID();
        p.sendSystemMessage(Msg.bi("Gute-Nacht-Rätsel: Löse es, dann darfst du schlafen.", "Good-night riddle: solve it, then you may sleep.", ChatFormatting.LIGHT_PURPLE));
        oneshot(p, id, new Object[] {now + 40_000L, (Runnable) () ->
                p.sendSystemMessage(Msg.bi("Zeit abgelaufen. Leg dich noch einmal hin für ein neues Rätsel.", "Time is up. Try the bed again.", ChatFormatting.GRAY))});
        Quiz.ask(p, pick.word, true, v -> {
            ONESHOT.remove(id);
            if (v == Verdict.CORRECT) {
                d.sleepOkUntil = System.currentTimeMillis() + 120_000L;
                p.sendSystemMessage(Msg.bi("✔ Gute Nacht! Du darfst jetzt schlafen.", "Good night! You may sleep now.", ChatFormatting.GREEN));
            } else {
                p.sendSystemMessage(Msg.bi("Leider falsch. Probiere das Bett noch einmal.", "Wrong. Try the bed again.", ChatFormatting.RED));
            }
        });
        return false;
    }

    // ================================================================== helpers

    private static final class Item {
        Word word;
    }

    private static Item pickWord(PlayerData d, java.util.function.Predicate<Word> filter) {
        dev.deutschquest.Item it = Quiz.randomItem(d, true, filter);
        if (!(it instanceof Word w)) {
            return null;
        }
        Item out = new Item();
        out.word = w;
        return out;
    }

    private static Item pickNoun(PlayerData d) {
        return pickWord(d, Word::isNoun);
    }
}
