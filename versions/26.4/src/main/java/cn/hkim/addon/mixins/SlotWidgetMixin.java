package cn.hkim.addon.mixins;

import cn.hkim.addon.features.impl.CleanView;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SlotWidget.class)
public class SlotWidgetMixin {

    @Inject(method = "extractWidgetRenderState", at = @At("HEAD"), cancellable = true)
    private void hkim$hideOffhandSlot(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        SlotWidget self = (SlotWidget) (Object) this;
        if (CleanView.isHiddenOffhandSlot(self.slot())) ci.cancel();
    }

    @Inject(method = "extractTooltipForNextRenderPass", at = @At("HEAD"), cancellable = true)
    private void hkim$hideOffhandTooltip(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        SlotWidget self = (SlotWidget) (Object) this;
        if (CleanView.isHiddenOffhandSlot(self.slot())) ci.cancel();
    }
}
