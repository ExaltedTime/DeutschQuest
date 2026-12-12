package dev.deutschquest;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

import dev.deutschquest.Answers.Verdict;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.ChatFormatting;
import net.minecraft.world.InteractionHand;
import net.minecraft.resources.ResourceLocation;

/**
 * When a fish bites, the game pauses and you answer a question. Right: you reel it in and get an extra treasure roll.
 * Almost: you reel it in normally. Wrong: the fish gets away (and sometimes you pull up junk instead).
 */
public class Fishing {
    private static final Random RNG = new Random();
    /** player -> the bobber (entity id) that already asked, so one bite asks only once. */
    private static final Map<UUID, Integer> ASKED = new HashMap<>();

    private static java.lang.reflect.Field BITING;

    /** Logs whether the private "biting" flag can be read (it is reached by its SRG name). */
    public static void selfCheck() {
        try {
            net.minecraftforge.fml.util.ObfuscationReflectionHelper.findField(FishingHook.class, "f_37099_");
            DeutschQuest.LOGGER.info("Fishing questions: bite detection ready");
        } catch (RuntimeException e) {
            DeutschQuest.LOGGER.warn("Fishing questions disabled, cannot read the bite flag: {}", e.toString());
            Settings.fishingQuestions = false;
        }
    }

    private static boolean biting(FishingHook hook) {
        try {
            if (BITING == null) {
                BITING = net.minecraftforge.fml.util.ObfuscationReflectionHelper.findField(FishingHook.class, "f_37099_"); // biting
            }
            return BITING.getBoolean(hook);
        } catch (RuntimeException | IllegalAccessException e) {
            return false;
        }
    }

    @SubscribeEvent
    public void onTick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !Settings.classicFeatures || !Settings.fishingQuestions) {
            return;
        }
        for (ServerPlayer p : e.getServer().getPlayerList().getPlayers()) {
            FishingHook hook = p.fishing;
            if (hook == null) {
                ASKED.remove(p.getUUID());
                continue;
            }
            if (!biting(hook) || hook.getId() == ASKED.getOrDefault(p.getUUID(), -1)) {
                continue;
            }
            ASKED.put(p.getUUID(), hook.getId());
            bite(p, hook);
        }
    }

    private static void bite(ServerPlayer p, FishingHook hook) {
        PlayerData d = DeutschQuest.data(p);
        if (p.isCreative() || p.isSpectator() || Quiz.hasPending(p.getUUID()) || Minigames.active(p.getUUID())) {
            return;
        }
        dev.deutschquest.Item pick = Quiz.randomItem(d, true, null);
        if (!(pick instanceof Word w)) {
            return;
        }
        Component intro = Msg.bi("Etwas hat angebissen! Richtig = einholen und eine Extra-Chance auf Schätze. Falsch = der Fisch entkommt.",
                "A bite! Right = reel it in with an extra treasure chance. Wrong = the fish escapes.", ChatFormatting.AQUA);
        Quiz.ask(p, w, false, intro, v -> {
            if (p.fishing != hook || hook.isRemoved()) {
                return;
            }
            ServerLevel world = p.serverLevel();
            if (v == Verdict.WRONG) {
                hook.discard();
                p.sendSystemMessage(Msg.bi("✘ Der Fisch ist entkommen.", "The fish got away.", ChatFormatting.RED));
                if (RNG.nextInt(3) == 0) {
                    roll(p, world, hook, BuiltInLootTables.FISHING_JUNK, "Stattdessen hängt etwas Müll am Haken.");
                }
                return;
            }
            // any fishing rod counts, not only the vanilla one: rods of other mods (Aquaculture 2 and others) are subclasses of FishingRodItem
            boolean mainRod = p.getMainHandItem().getItem() instanceof net.minecraft.world.item.FishingRodItem;
            ItemStack rod = mainRod ? p.getMainHandItem() : p.getOffhandItem();
            InteractionHand hand = mainRod ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
            if (rod.getItem() instanceof net.minecraft.world.item.FishingRodItem) {
                rod.getItem().use(world, p, hand); // reels the bobber in with the normal vanilla catch
            }
            if (v == Verdict.CORRECT && RNG.nextInt(100) < 40) {
                roll(p, world, hook, BuiltInLootTables.FISHING_TREASURE, "Extra: ein Schatz hing mit am Haken!");
            }
        });
    }

    private static void roll(ServerPlayer p, ServerLevel world, FishingHook hook, ResourceLocation table, String message) {
        LootTable lt = world.getServer().getLootData().getLootTable(table);
        LootParams params = new LootParams.Builder(world)
                .withParameter(LootContextParams.ORIGIN, hook.position())
                .withParameter(LootContextParams.TOOL, p.getMainHandItem())
                .withParameter(LootContextParams.THIS_ENTITY, hook)
                .withLuck(1.0f)
                .create(LootContextParamSets.FISHING);
        for (ItemStack s : lt.getRandomItems(params)) {
            Quiz.give(p, s);
        }
        p.sendSystemMessage(Component.literal(message).withStyle(ChatFormatting.GREEN));
    }
}
