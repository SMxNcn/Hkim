package cn.hkim.addon.mixins;

import cn.hkim.addon.compat.tab.TabAnimation;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(PlayerTabOverlay.class)
public class PlayerTabOverlayMixin {

    @WrapMethod(method = "extractRenderState")
    private void hkim$tabList(GuiGraphicsExtractor graphics, Operation<Void> original) {
        if (TabAnimation.shouldSuppressNative()) return;
        TabAnimation.noteNativeFrame();
        original.call(graphics);
    }
}
