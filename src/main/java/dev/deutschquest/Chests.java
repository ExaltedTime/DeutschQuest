package dev.deutschquest;

import java.util.Random;

import dev.deutschquest.Answers.Verdict;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.ChatFormatting;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

/**
 * Unopened loot chests (dungeons, strongholds, bastions, ...) ask a question first. Chests you placed yourself have no loot table
 * and stay normal. Right: full loot and a bonus. Almost: full loot. Wrong: about half the loot and a punishment monster.
 */
public final class Chests {
    private static final Random RNG = new Random();
    private static final String[] HARD = {"ancient_city", "stronghold", "bastion", "end_city", "woodland_mansion", "nether_bridge",
            "trial", "buried_treasure", "pillager_outpost"};

    private Chests() {}

    /** Sneaking with something in hand is how Minecraft lets you place a block against a chest instead of opening it; an empty-handed sneak still opens it. */
    private static boolean placingBlock(ServerPlayer p) {
        return p.isShiftKeyDown() && (!p.getMainHandItem().isEmpty() || !p.getOffhandItem().isEmpty());
    }

    /** Returns FAIL if the use was swallowed by a question, or null to let the normal interaction go on. */
    public static InteractionResult onUse(ServerPlayer p, Level world, BlockHitResult hit) {
        if (!Settings.classicFeatures || !Settings.chestQuestions || p.isCreative() || p.isSpectator() || placingBlock(p)) {
            return null;
        }
        PlayerData d = DeutschQuest.data(p);
        if (Quiz.hasPending(p.getUUID()) || Minigames.active(p.getUUID())) {
            return null;
        }
        BlockPos pos = hit.getBlockPos();
        BlockEntity be = world.getBlockEntity(pos);
        if (!(be instanceof RandomizableContainerBlockEntity) || !(be instanceof Container inv)) {
            return null;
        }
        CompoundTag nbt = be.saveWithFullMetadata();
        String table = nbt.getString("LootTable");
        if (table.isEmpty()) {
            return null; // already looted or player-made
        }
        dev.deutschquest.Item pick = Quiz.randomItem(d, true, null);
        if (!(pick instanceof Word w)) {
            return null;
        }
        boolean typed = false;
        for (String s : HARD) {
            typed |= table.contains(s);
        }
        Component intro = Msg.bi("Verschlossene Truhe! Richtig = volle Beute und ein Extra. Falsch = halbe Beute und ein Nachhilfe-Monster.",
                "Sealed chest! Right = full loot plus a bonus. Wrong = half the loot and a tutoring monster.", ChatFormatting.GOLD);
        BlockState state = world.getBlockState(pos);
        boolean asked = Quiz.ask(p, w, typed, intro, v -> {
            if (world.getBlockEntity(pos) != be) {
                return;
            }
            InteractionResult opened = state.use(world, p, InteractionHand.MAIN_HAND, hit);
            if (!opened.consumesAction()) {
                return;
            }
            if (v == Verdict.CORRECT) {
                Quiz.give(p, bonus());
                p.giveExperiencePoints(8);
                p.sendSystemMessage(Msg.bi("✔ Volle Beute und ein Extra!", "Full loot and a bonus!", ChatFormatting.GREEN));
            } else if (v == Verdict.ALMOST) {
                p.sendSystemMessage(Msg.bi("Fast richtig: volle Beute, aber kein Extra.", "Almost: full loot, no bonus.", ChatFormatting.YELLOW));
            } else {
                int taken = halve(inv);
                p.sendSystemMessage(Msg.bi("✘ Die Truhe war halb leer (" + taken + " Stapel weg).",
                        "The chest was half empty (" + taken + " stacks gone).", ChatFormatting.RED));
            }
        });
        return asked ? InteractionResult.FAIL : null;
    }

    private static ItemStack bonus() {
        ItemStack[] pool = {new ItemStack(Items.EMERALD, 2), new ItemStack(Items.GOLD_INGOT, 3), new ItemStack(Items.EXPERIENCE_BOTTLE, 4),
                new ItemStack(Items.IRON_INGOT, 4), new ItemStack(Items.GOLDEN_CARROT, 3), new ItemStack(Items.DIAMOND, 1)};
        return pool[RNG.nextInt(pool.length)];
    }

    /** Removes every second non-empty stack. Returns how many were removed. */
    private static int halve(Container inv) {
        int n = 0;
        int removed = 0;
        for (int i = 0; i < inv.getContainerSize(); i++) {
            if (inv.getItem(i).isEmpty()) {
                continue;
            }
            if (n++ % 2 == 1) {
                inv.setItem(i, ItemStack.EMPTY);
                removed++;
            }
        }
        return removed;
    }
}
