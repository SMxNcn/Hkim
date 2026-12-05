package cn.hkim.addon.mixins;

import cn.hkim.addon.Hkim;
import cn.hkim.addon.events.impl.GuiEvent;
import cn.hkim.addon.gui.SkikoTooltip;
//? if 26.4 {
//import cn.hkim.addon.utils.HudUtilsKt;
//? }
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Screen.class)
public class ScreenMixin {

    //? if 26.3 {
    @Inject(method = "extractBackground", at = @At("HEAD"), cancellable = true)
    protected void onExtractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a, CallbackInfo ci) {
        if ((Object) this instanceof AbstractContainerScreen<?>) {
            GuiEvent.DrawBackground event = new GuiEvent.DrawBackground((Screen)(Object) this, graphics, mouseX, mouseY);
            Hkim.EVENT_BUS.post(event);
            if (event.isCancelled()) ci.cancel();
        }
    }
    //? } else {
    /*@Inject(method = "extractBackground", at = @At("HEAD"), cancellable = true)
    protected void onExtractBackground(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        if ((Object) this instanceof AbstractContainerScreen<?>) {
            int mouseX = (int) HudUtilsKt.getMcGuiMouseX();
            int mouseY = (int) HudUtilsKt.getMcGuiMouseY();
            GuiEvent.DrawBackground event = new GuiEvent.DrawBackground((Screen)(Object) this, graphics, mouseX, mouseY);
            Hkim.EVENT_BUS.post(event);
            if (event.isCancelled()) ci.cancel();
        }
    }
    *///? }

    @Inject(method = "extractRenderStateWithTooltipAndSubtitles", at = @At("HEAD"))
    private void hkim$tooltipFrameStart(CallbackInfo ci) {
        SkikoTooltip.beginFrame();
    }

    //? if 26.3 {
    @Inject(method = "extractRenderStateWithTooltipAndSubtitles", at = @At("TAIL"))
    private void hkim$tooltipFrameEnd(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTicks, CallbackInfo ci) {
        SkikoTooltip.flush(graphics);
    }
    //? } else {
    /*@Inject(method = "extractRenderStateWithTooltipAndSubtitles", at = @At("TAIL"))
    private void hkim$tooltipFrameEnd(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        SkikoTooltip.flush(graphics);
    }
    *///? }
}
