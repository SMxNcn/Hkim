package cn.hkim.addon.mixins;

import cn.hkim.addon.Hkim;
import cn.hkim.addon.events.impl.GuiEvent;
import cn.hkim.addon.features.impl.render.CleanView;
import cn.hkim.addon.features.impl.skyblock.ItemFeatures;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SlotWidget.class)
public class SlotWidgetMixin {

    @Inject(method = "extractWidgetRenderState", at = @At("HEAD"), cancellable = true)
    private void hkim$postDrawSlot(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        SlotWidget self = (SlotWidget) (Object) this;
        Screen screen = Hkim.mc.gui.screen();
        if (screen == null) return;
        Slot slot = self.slot();

        int offsetX = self.getX() + 1 - slot.x;
        int offsetY = self.getY() + 1 - slot.y;
        graphics.pose().pushMatrix();
        graphics.pose().translate(offsetX, offsetY);
        GuiEvent.DrawSlot event = new GuiEvent.DrawSlot(screen, graphics, slot);
        Hkim.EVENT_BUS.post(event);
        graphics.pose().popMatrix();
        if (event.isCancelled()) ci.cancel();
    }

    @Inject(method = "extractWidgetRenderState", at = @At("HEAD"), cancellable = true)
    private void hkim$hideOffhandSlot(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        SlotWidget self = (SlotWidget) (Object) this;
        if (CleanView.isHiddenOffhandSlot(self.slot())) ci.cancel();
    }

    @Inject(method = "extractWidgetRenderState", at = @At("HEAD"))
    private void hkim$rarityBackground(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        SlotWidget self = (SlotWidget) (Object) this;
        Slot slot = self.slot();
        if (!slot.isActive() || CleanView.isHiddenOffhandSlot(slot)) return;
        ItemStack stack = slot.getItem();
        if (stack.isEmpty()) return;
        ItemFeatures.drawRarityBackground(graphics, self.getX() + 1, self.getY() + 1, stack);
    }

    @Inject(method = "extractTooltipForNextRenderPass", at = @At("HEAD"), cancellable = true)
    private void hkim$hideOffhandTooltip(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        SlotWidget self = (SlotWidget) (Object) this;
        if (CleanView.isHiddenOffhandSlot(self.slot())) ci.cancel();
    }
}
