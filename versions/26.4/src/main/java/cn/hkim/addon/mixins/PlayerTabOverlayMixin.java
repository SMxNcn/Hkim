package cn.hkim.addon.mixins;

import cn.hkim.addon.compat.tab.TabAnimation;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import org.spongepowered.asm.mixin.Mixin;

/**
 * 26.4 removed Hud#extractTabList; the tab list rendering (including the
 * keyPlayerList.isDown check the island morph relies on) now lives in
 * PlayerTabOverlay#extractRenderState.
 */
@Mixin(PlayerTabOverlay.class)
public class PlayerTabOverlayMixin {

    @WrapMethod(method = "extractRenderState")
    private void hkim$tabList(GuiGraphicsExtractor graphics, Operation<Void> original) {
        boolean drawCollapsingList = TabAnimation.begin(graphics);
        TabAnimation.INSTANCE.setForcingListKey(drawCollapsingList);
        try {
            original.call(graphics);
        } finally {
            TabAnimation.INSTANCE.setForcingListKey(false);
            TabAnimation.end(graphics);
        }
    }
}
