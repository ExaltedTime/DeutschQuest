package dev.deutschquest.rogue;

import java.util.ArrayList;
import java.util.List;

import dev.deutschquest.DeutschQuest;
import dev.deutschquest.Settings;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * Takes the crafting recipes of the camp's progression items out of the game: Tom's Storage crafting, wireless and advanced wireless terminals, and Sophisticated
 * Storage's tier and stack upgrades. The camp hands those out as it grows (see {@link Hall}), so a player cannot skip the progression by crafting them.
 * Runs after the game's own recipes are loaded, at every start and every /reload; the other mods are left untouched.
 */
public final class StorageLock {
    @SubscribeEvent
    public void reload(AddReloadListenerEvent e) {
        RecipeManager rm = e.getServerResources().getRecipeManager();
        RegistryAccess access = e.getRegistryAccess();
        e.addListener(new SimplePreparableReloadListener<Void>() {
            @Override
            protected Void prepare(ResourceManager rm2, ProfilerFiller p) {
                return null;
            }

            @Override
            protected void apply(Void v, ResourceManager rm2, ProfilerFiller p) {
                lock(rm, access);
            }
        });
    }

    /** Whether the recipes for this item are taken out. */
    public static boolean locked(ResourceLocation item) {
        String ns = item.getNamespace();
        String p = item.getPath();
        if (ns.equals("toms_storage")) {
            return p.equals("ts.crafting_terminal") || p.equals("ts.wireless_terminal") || p.equals("ts.adv_wireless_terminal");
        }
        if (ns.equals("sophisticatedstorage")) {
            return p.endsWith("tier_upgrade") || p.startsWith("stack_upgrade_");
        }
        return false;
    }

    static void lock(RecipeManager rm, RegistryAccess access) {
        if (!Settings.lockStorageRecipes) {
            return;
        }
        List<Recipe<?>> keep = new ArrayList<>();
        int removed = 0;
        for (Recipe<?> r : rm.getRecipes()) {
            boolean drop = false;
            try {
                ItemStack out = r.getResultItem(access);
                drop = !out.isEmpty() && locked(BuiltInRegistries.ITEM.getKey(out.getItem()));
            } catch (RuntimeException ex) {
                // a recipe that cannot say what it makes stays
            }
            if (drop) {
                removed++;
            } else {
                keep.add(r);
            }
        }
        if (removed > 0) {
            rm.replaceRecipes(keep);
        }
        DeutschQuest.LOGGER.info("[rogue] storage progression: {} recipes taken out (the camp hands those items out)", removed);
    }
}
