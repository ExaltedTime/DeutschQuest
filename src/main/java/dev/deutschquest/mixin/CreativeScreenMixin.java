package dev.deutschquest.mixin;

import java.util.Collection;
import java.util.List;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import dev.deutschquest.client.CompactTabs;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.CreativeModeTabRegistry;

/** Folds a mod's several creative tabs into one with subtabs (see {@link CompactTabs}). Only the tab list, the items of the shown tab and the strip at the left are touched. */
@Mixin(CreativeModeInventoryScreen.class)
public abstract class CreativeScreenMixin {
    @Shadow
    private static CreativeModeTab selectedTab;

    @Shadow
    protected abstract void selectTab(CreativeModeTab tab);

    /** The test client can ask for a folded tab to be the open one. */
    @Inject(method = "init", at = @At("HEAD"))
    private void dq$want(CallbackInfo ci) {
        if (CompactTabs.wanted != null) {
            selectedTab = CompactTabs.wanted;
            CompactTabs.wanted = null;
        }
    }

    @Redirect(method = "init", at = @At(value = "INVOKE", target = "Lnet/minecraftforge/common/CreativeModeTabRegistry;getSortedCreativeModeTabs()Ljava/util/List;"))
    private List<CreativeModeTab> dq$tabs() {
        return CompactTabs.visible(CreativeModeTabRegistry.getSortedCreativeModeTabs());
    }

    @Redirect(method = { "selectTab", "tryRefreshInvalidatedTabs" }, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/CreativeModeTab;getDisplayItems()Ljava/util/Collection;"))
    private Collection<ItemStack> dq$items(CreativeModeTab tab) {
        return CompactTabs.items(tab, tab.getDisplayItems());
    }

    @Redirect(method = "renderLabels", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/CreativeModeTab;getDisplayName()Lnet/minecraft/network/chat/Component;"))
    private Component dq$title(CreativeModeTab tab) {
        return CompactTabs.title(tab, tab.getDisplayName());
    }

    /** The tab's own name over the tab bar (when the mouse is on it): the folded tab is called after the mod. */
    @Redirect(method = "checkTabHovering", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/CreativeModeTab;getDisplayName()Lnet/minecraft/network/chat/Component;"))
    private Component dq$tabName(CreativeModeTab tab) {
        return CompactTabs.tabName(tab, tab.getDisplayName());
    }

    @Inject(method = "render", at = @At("TAIL"))
    private void dq$strip(GuiGraphics g, int mx, int my, float pt, CallbackInfo ci) {
        AbstractContainerScreen<?> s = (AbstractContainerScreen<?>) (Object) this;
        CompactTabs.draw(g, selectedTab, s.getGuiLeft(), s.getGuiTop(), mx, my);
    }

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void dq$click(double mx, double my, int button, CallbackInfoReturnable<Boolean> cir) {
        AbstractContainerScreen<?> s = (AbstractContainerScreen<?>) (Object) this;
        if (button == 0 && CompactTabs.click(selectedTab, s.getGuiLeft(), s.getGuiTop(), mx, my)) {
            selectTab(selectedTab);
            cir.setReturnValue(true);
        }
    }
}
