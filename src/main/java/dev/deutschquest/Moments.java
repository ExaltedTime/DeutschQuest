package dev.deutschquest;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

import dev.deutschquest.Answers.Verdict;
import net.minecraftforge.event.entity.player.PlayerWakeUpEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.tags.ItemTags;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

/** Questions that belong to particular moments of a playthrough: boss fights, near death, portals, waking up, lecterns. */
public class Moments {
    private static final Random RNG = new Random();
    /** boss entity -> riddles already asked (0, 1 or 2) */
    private static final Map<UUID, Integer> BOSS_STAGE = new HashMap<>();
    private static final Map<UUID, Long> LAST_NOTRUF = new HashMap<>();
    private static final Map<UUID, String> LAST_DIM = new HashMap<>();
    private static final Map<UUID, Long> LAST_PASS = new HashMap<>();
    private static final Map<String, Long> LECTERNS = new HashMap<>();

    @SubscribeEvent
    public void onWake(PlayerWakeUpEvent e) {
        if (e.getEntity() instanceof ServerPlayer p && p.serverLevel().isDay()) {
            weatherReport(p);
        }
    }

    private static boolean unavailable(ServerPlayer p, PlayerData d) {
        return p.isCreative() || p.isSpectator() || d.ghost || d.phase == 1 || Quiz.hasPending(p.getUUID()) || Minigames.active(p.getUUID());
    }

    private static Word word(PlayerData d) {
        return Quiz.randomItem(d, true, null) instanceof Word w ? w : null;
    }

    /** Called about once per second for each player. */
    public static void tick(ServerPlayer p, PlayerData d) {
        if (unavailable(p, d)) {
            return;
        }
        passport(p, d);
        if (unavailable(p, d)) {
            return;
        }
        notruf(p, d);
        if (unavailable(p, d)) {
            return;
        }
        boss(p, d);
    }

    // ------------------------------------------------------------------ boss riddles

    private static void boss(ServerPlayer p, PlayerData d) {
        ServerLevel world = p.serverLevel();
        List<LivingEntity> bosses = world.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(32),
                e -> e.isAlive() && !(e instanceof Player) && e.getMaxHealth() >= Settings.bossHealth
                        && (e instanceof Monster || e instanceof EnderDragon) && !e.getTags().contains(Punish.TAG));
        for (LivingEntity b : bosses) {
            float frac = b.getHealth() / b.getMaxHealth();
            int stage = BOSS_STAGE.getOrDefault(b.getUUID(), 0);
            boolean due = (stage == 0 && frac <= 0.67f) || (stage == 1 && frac <= 0.34f);
            if (!due) {
                continue;
            }
            BOSS_STAGE.put(b.getUUID(), stage + 1);
            Word w = word(d);
            if (w == null) {
                return;
            }
            Component intro = Msg.bi(b.getName().getString() + " wankt! Richtig = Erholung und der Gegner wird benommen. Falsch = Verstärkung.",
                    b.getName().getString() + " staggers! Right = you recover and it is dazed. Wrong = reinforcements.", ChatFormatting.RED);
            Quiz.ask(p, w, stage == 1, intro, v -> {
                if (v == Verdict.CORRECT) {
                    p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 1));
                    p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 200, 0));
                    if (b.isAlive()) {
                        b.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 140, 2));
                        b.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 200, 1));
                    }
                    p.sendSystemMessage(Msg.bi("✔ Der Gegner ist benommen!", "The enemy is dazed!", ChatFormatting.GREEN));
                } else if (v == Verdict.WRONG) {
                    p.sendSystemMessage(Msg.bi("✘ Der Gegner ruft Verstärkung!", "The enemy calls for reinforcements!", ChatFormatting.RED));
                    Punish.onWrong(p, d, w.full());
                }
            });
            return;
        }
        if (BOSS_STAGE.size() > 200) {
            BOSS_STAGE.clear();
        }
    }

    // ------------------------------------------------------------------ near death

    private static void notruf(ServerPlayer p, PlayerData d) {
        if (p.getHealth() > 4f || p.getHealth() <= 0f) {
            return;
        }
        long now = System.currentTimeMillis();
        Long last = LAST_NOTRUF.get(p.getUUID());
        if (last != null && now - last < Settings.emergencyCooldownSeconds * 1000L) {
            return;
        }
        List<dev.deutschquest.Item> pool = Catalog.all().stream()
                .filter(i -> i instanceof GrammarItem g && g.topic().equals("szenario") && g.hasOptions() && Levels.inRange(d, i))
                .toList();
        if (pool.isEmpty()) {
            return;
        }
        LAST_NOTRUF.put(p.getUUID(), now);
        Component intro = Msg.bi("Notruf! Du bist schwer verletzt. Wähle die richtige Antwort, dann kommt Hilfe.",
                "Emergency call! You are badly hurt. Pick the right answer and help arrives.", ChatFormatting.RED);
        Quiz.ask(p, pool.get(RNG.nextInt(pool.size())), false, intro, v -> {
            if (v == Verdict.CORRECT) {
                p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 2));
                p.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 600, 1));
                p.sendSystemMessage(Msg.bi("✔ Hilfe ist unterwegs: Regeneration und Schutz.", "Help is on its way: regeneration and protection.", ChatFormatting.GREEN));
            } else if (v == Verdict.ALMOST) {
                p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 1));
            }
        });
    }

    // ------------------------------------------------------------------ dimension travel

    private static void passport(ServerPlayer p, PlayerData d) {
        String dim = p.serverLevel().dimension().location().toString();
        String before = LAST_DIM.put(p.getUUID(), dim);
        if (before == null || before.equals(dim)) {
            return;
        }
        long now = System.currentTimeMillis();
        Long last = LAST_PASS.get(p.getUUID());
        if (last != null && now - last < 60_000L) {
            return;
        }
        Word w = word(d);
        if (w == null) {
            return;
        }
        LAST_PASS.put(p.getUUID(), now);
        Component intro = Msg.bi("Passkontrolle! Ein Wächter hält dich an: " + dimName(dim) + ". Richtig = eine Starthilfe. Falsch = Ärger.",
                "Border control! A guard stops you: " + dimName(dim) + ". Right = a head start. Wrong = trouble.", ChatFormatting.GOLD);
        Quiz.ask(p, w, false, intro, v -> {
            if (v == Verdict.CORRECT) {
                if (dim.equals("minecraft:the_nether")) {
                    p.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 1200, 0));
                } else if (dim.equals("minecraft:the_end")) {
                    p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 1200, 0));
                } else {
                    p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 1200, 1));
                    p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 1200, 0));
                }
                p.sendSystemMessage(Msg.bi("✔ Durchgewinkt: eine Minute Starthilfe.", "Waved through: a minute of head start.", ChatFormatting.GREEN));
            } else if (v == Verdict.WRONG) {
                Punish.onWrong(p, d, w.full());
            }
        });
    }

    private static String dimName(String dim) {
        return switch (dim) {
            case "minecraft:overworld" -> "Oberwelt";
            case "minecraft:the_nether" -> "Nether";
            case "minecraft:the_end" -> "Das Ende";
            default -> dim.substring(dim.indexOf(':') + 1).replace('_', ' ');
        };
    }

    // ------------------------------------------------------------------ waking up

    private static final String[][] WEATHER = {
        // state, text, question, right, wrong1, wrong2, wrong3
        {"clear", "Wetterbericht für heute: Nach einer klaren Nacht bleibt es überwiegend sonnig. Die Temperaturen steigen am Nachmittag spürbar an, nur vereinzelt ziehen hohe Wolkenfelder durch. Der Wind weht schwach aus westlichen Richtungen.",
            "Welche Aussage trifft zu?", "Es bleibt weitgehend trocken und sonnig.", "Am Nachmittag ist mit starkem Regen zu rechnen.", "Ein Sturm zieht von Osten heran.", "Die Temperaturen sinken im Laufe des Tages deutlich."},
        {"clear", "Wetterbericht: Der Tag beginnt freundlich. Lediglich in den Morgenstunden liegt stellenweise noch Nebel, der sich bis zum Vormittag auflöst. Danach scheint die Sonne, und es wird angenehm warm.",
            "Was passiert mit dem Nebel?", "Er löst sich bis zum Vormittag auf.", "Er hält sich den ganzen Tag.", "Er verwandelt sich in Regen.", "Er zieht erst am Abend auf."},
        {"rain", "Wetterbericht: Der Tag beginnt grau und regnerisch. Im Laufe des Vormittags lässt der Regen zwar vorübergehend nach, am Nachmittag ist jedoch erneut mit kräftigen Schauern zu rechnen. Empfehlenswert ist daher ein wetterfester Mantel.",
            "Was wird empfohlen?", "Einen wetterfesten Mantel mitzunehmen.", "Das Haus gar nicht zu verlassen.", "Sonnencreme zu benutzen.", "Warme Handschuhe anzuziehen."},
        {"rain", "Wetterbericht: Von Westen ziehen dichte Wolken auf, und ab dem Mittag setzt anhaltender Regen ein. Wer eine längere Strecke zurücklegen möchte, sollte den Aufbruch nach Möglichkeit auf den frühen Morgen verlegen.",
            "Wann sollte man laut Bericht aufbrechen?", "Am besten früh am Morgen.", "Erst am späten Abend.", "Um die Mittagszeit.", "Es spielt keine Rolle."},
        {"thunder", "Wetterbericht: Vor allem im Verlauf des Abends muss mit Gewittern gerechnet werden, die örtlich von Starkregen und Sturmböen begleitet sein können. Wer im Freien unterwegs ist, sollte rechtzeitig Schutz suchen und Waldränder meiden.",
            "Wovor wird gewarnt?", "Vor Gewittern mit Starkregen und Sturmböen.", "Vor anhaltender Trockenheit.", "Vor Nebel in den Morgenstunden.", "Vor Hitze am Mittag."},
        {"thunder", "Wetterbericht: Die schwüle Luft begünstigt die Entstehung kräftiger Gewitter. Besonders gefährdet sind offene Flächen und Anhöhen, auf denen man sich bei Blitzschlag nicht aufhalten sollte.",
            "Wo ist man besonders gefährdet?", "Auf offenen Flächen und Anhöhen.", "In tiefen Tälern.", "In geschlossenen Gebäuden.", "Unter der Erde."},
        {"snow", "Wetterbericht: In der Nacht hat es geschneit, und die Straßen sind stellenweise glatt. Bis zum Mittag fällt weiterhin leichter Schnee, danach klingt der Niederschlag allmählich ab. Autofahrer sollten mit längeren Fahrzeiten rechnen.",
            "Womit müssen Autofahrer rechnen?", "Mit längeren Fahrzeiten.", "Mit trockenen, griffigen Straßen.", "Mit sommerlichen Temperaturen.", "Mit starkem Nebel am Abend."},
    };

    private static void weatherReport(ServerPlayer p) {
        PlayerData d = DeutschQuest.data(p);
        if (unavailable(p, d)) {
            return;
        }
        ServerLevel w = p.serverLevel();
        String state = w.isThundering() ? "thunder" : w.isRaining()
                ? (w.getBiome(p.blockPosition()).value().getPrecipitationAt(p.blockPosition()) == net.minecraft.world.level.biome.Biome.Precipitation.SNOW ? "snow" : "rain")
                : "clear";
        List<String[]> pool = java.util.Arrays.stream(WEATHER).filter(r -> r[0].equals(state)).toList();
        String[] r = pool.get(RNG.nextInt(pool.size()));
        String id = "wx:" + Integer.toHexString(r[1].hashCode());
        GrammarItem gi = new GrammarItem(id, "B2", "text", r[2], List.of(r[3]), List.of(r[3], r[4], r[5], r[6]),
                "Wetterberichte nennen Vorhersagen im Präsens oder Futur und Empfehlungen mit „sollte“.",
                "Weather reports give forecasts in the present or future tense and recommendations with 'should'.", r[1]);
        Component intro = Msg.bi("Guten Morgen! Der Wetterbericht für den neuen Tag:", "Good morning! The weather report for the new day:", ChatFormatting.AQUA);
        Quiz.ask(p, gi, false, intro, v -> {
            if (v == Verdict.CORRECT) {
                p.giveExperiencePoints(12);
                p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 3600, 0));
                p.sendSystemMessage(Msg.bi("✔ Gut zugehört: Tempo für drei Minuten und etwas Erfahrung.", "Well listened: speed for three minutes and some XP.", ChatFormatting.GREEN));
            }
        });
    }

    // ------------------------------------------------------------------ lecterns

    /** A lectern in a village: reading its notice is a comprehension question. Returns FAIL if a question started, else null. */
    public static InteractionResult onLectern(ServerPlayer p, Level world, BlockPos pos) {
        if (p.isCreative() || p.isShiftKeyDown() || !world.getBlockState(pos).is(Blocks.LECTERN)) {
            return null;
        }
        ItemStack hand = p.getMainHandItem();
        if (hand.is(Items.WRITTEN_BOOK) || hand.is(Items.WRITABLE_BOOK) || hand.is(ItemTags.LECTERN_BOOKS)) {
            return null;
        }
        PlayerData d = DeutschQuest.data(p);
        if (unavailable(p, d)) {
            return null;
        }
        String key = world.dimension().location() + "/" + pos.asLong();
        long now = System.currentTimeMillis();
        Long last = LECTERNS.get(key);
        if (last != null && now - last < 20 * 60_000L) {
            return null;
        }
        List<dev.deutschquest.Item> pool = Catalog.all().stream()
                .filter(i -> i instanceof GrammarItem g && g.topic().equals("text") && g.hasOptions() && !g.context().isEmpty() && Levels.inRange(d, i))
                .toList();
        if (pool.isEmpty()) {
            return null;
        }
        LECTERNS.put(key, now);
        Component intro = Msg.bi("Auf dem Lesepult hängt ein Aushang. Lies ihn genau.", "A notice hangs on the lectern. Read it carefully.", ChatFormatting.GOLD);
        boolean ok = Quiz.ask(p, pool.get(RNG.nextInt(pool.size())), false, intro, v -> {
            if (v == Verdict.CORRECT) {
                p.giveExperiencePoints(20);
                Quiz.give(p, new ItemStack(Items.LAPIS_LAZULI, 4 + RNG.nextInt(5)));
                p.sendSystemMessage(Msg.bi("✔ Gut gelesen: Erfahrung und Lapislazuli.", "Well read: XP and lapis lazuli.", ChatFormatting.GREEN));
            } else if (v == Verdict.ALMOST) {
                p.giveExperiencePoints(8);
            }
        });
        return ok ? InteractionResult.FAIL : null;
    }

    public static void forget(UUID id) {
        LAST_NOTRUF.remove(id);
        LAST_DIM.remove(id);
        LAST_PASS.remove(id);
    }
}
