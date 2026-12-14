package cn.hkim.addon.mixins;

import cn.hkim.addon.Hkim;
import cn.hkim.addon.events.impl.GuiEvent;
import cn.hkim.addon.features.impl.render.CleanView;
import cn.hkim.addon.features.impl.skyblock.EquipmentPanel;
import cn.hkim.addon.features.impl.skyblock.ItemFeatures;
import cn.hkim.addon.features.impl.skyblock.ProtectItem;
import cn.hkim.addon.utils.HudUtils;
//? if 26.4 {
//import cn.hkim.addon.utils.HudUtilsKt;
//? }
import cn.hkim.addon.utils.skyblock.LocationUtils;
import cn.hkim.addon.utils.skyblock.inventory.ItemRarity;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
//? if 26.4 {
//import net.minecraft.client.gui.components.inventory.SlotWidget;
//? }

import static cn.hkim.addon.utils.ChatUtilsKt.getLegacy;
import static cn.hkim.addon.utils.ItemUtilsKt.getItemRarity;
import static cn.hkim.addon.utils.ItemUtilsKt.isSkyBlockItem;

@Mixin(AbstractContainerScreen.class)
public class AbstractContainerScreenMixin {

    //? if 26.3 {
    @Shadow @Nullable protected Slot hoveredSlot;
    //? }

    @Inject(method = "init", at = @At("HEAD"), cancellable = true)
    protected void onInit(CallbackInfo ci) {
        GuiEvent.Open event = new GuiEvent.Open((Screen)(Object)this);
        Hkim.EVENT_BUS.post(event);
        if (event.isCancelled()) ci.cancel();
    }

    @Inject(method = "onClose", at = @At("HEAD"), cancellable = true)
    protected void onClose(CallbackInfo ci) {
        GuiEvent.Close event = new GuiEvent.Close((Screen)(Object) this);
        Hkim.EVENT_BUS.post(event);
        if (event.isCancelled()) ci.cancel();
    }

    //? if 26.3 {
    @Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
    protected void onExtractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a, CallbackInfo ci) {
        GuiEvent.Draw event = new GuiEvent.Draw((Screen)(Object) this, graphics, mouseX, mouseY);
        Hkim.EVENT_BUS.post(event);
        if (event.isCancelled()) ci.cancel();
    }
    //? } else {
    /*@Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
    protected void onExtractRenderState(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        int mouseX = (int) HudUtilsKt.getMcGuiMouseX();
        int mouseY = (int) HudUtilsKt.getMcGuiMouseY();
        GuiEvent.Draw event = new GuiEvent.Draw((Screen)(Object) this, graphics, mouseX, mouseY);
        Hkim.EVENT_BUS.post(event);
        if (event.isCancelled()) ci.cancel();
    }
    *///? }

    //? if 26.3 {
    @Inject(method = "extractContents", at = @At("HEAD"))
    private void onExtractContentsEquipmentPanel(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a, CallbackInfo ci) {
        if ((Object) this instanceof InventoryScreen screen) {
            EquipmentPanel.render(graphics, screen);
        }
    }
    //? } else {
    /*@Inject(method = "extractContents", at = @At("HEAD"))
    private void onExtractContentsEquipmentPanel(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        if ((Object) this instanceof InventoryScreen screen) {
            EquipmentPanel.render(graphics, screen);
        }
    }
    *///? }

    //? if 26.3 {
    @Inject(method = "extractSlot", at = @At("HEAD"), cancellable = true)
    protected void onExtractSlot(GuiGraphicsExtractor graphics, Slot slot, int mouseX, int mouseY, CallbackInfo ci) {
        GuiEvent.DrawSlot event = new GuiEvent.DrawSlot((Screen)(Object)this, graphics, slot);
        Hkim.EVENT_BUS.post(event);
        if (event.isCancelled()) ci.cancel();
    }

    @Inject(method = "extractSlot(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/world/inventory/Slot;II)V", at = @At("TAIL"))
    private void onExtractSlotProtectTag(GuiGraphicsExtractor graphics, Slot slot, int mouseX, int mouseY, CallbackInfo ci) {
        if (!ProtectItem.getCanRenderTag()) return;
        ItemStack stack = slot.getItem();
        if (stack.isEmpty() || !ProtectItem.isProtected(stack)) return;
        HudUtils.scaledText(graphics, Hkim.mc.font, "P", slot.x + 1, slot.y + 1, 0xFF55FF55, true, 0.75f);
    }
    //? }

    //? if 26.3 {
    @Inject(method = "slotClicked(Lnet/minecraft/world/inventory/Slot;IILnet/minecraft/world/inventory/ContainerInput;)V", at = @At("HEAD"), cancellable = true)
    protected void onSlotClicked(Slot slot, int slotId, int buttonNum, ContainerInput containerInput, CallbackInfo ci) {
        if (isDroppingProtectedItem(slotId, containerInput)) {
            ci.cancel();
            return;
        }

        GuiEvent.SlotClick event = new GuiEvent.SlotClick((Screen)(Object) this, slotId, buttonNum);
        Hkim.EVENT_BUS.post(event);
        if (event.isCancelled()) ci.cancel();
    }
    //? } else {
    /*@Inject(method = "slotClicked(Lnet/minecraft/client/gui/components/inventory/SlotWidget;IILnet/minecraft/world/inventory/ContainerInput;)V", at = @At("HEAD"), cancellable = true)
    protected void onSlotClicked(SlotWidget slotWidget, int slotId, int buttonNum, ContainerInput containerInput, CallbackInfo ci) {
        if (isDroppingProtectedItem(slotId, containerInput)) {
            ci.cancel();
            return;
        }

        GuiEvent.SlotClick event = new GuiEvent.SlotClick((Screen)(Object) this, slotId, buttonNum);
        Hkim.EVENT_BUS.post(event);
        if (event.isCancelled()) ci.cancel();
    }
    *///? }

    @Unique
    private boolean isDroppingProtectedItem(int slotId, ContainerInput containerInput) {
        if (slotId != AbstractContainerMenu.SLOT_CLICKED_OUTSIDE) return false;
        if (containerInput != ContainerInput.PICKUP && containerInput != ContainerInput.QUICK_MOVE) return false;
        if (!ProtectItem.INSTANCE.getEnabled()) return false;

        AbstractContainerMenu menu = ((AbstractContainerScreen<?>)(Object) this).getMenu();
        ItemStack carried = menu.getCarried();
        if (!ProtectItem.isProtected(carried)) return false;

        ProtectItem.sendMsg(getLegacy(carried.getHoverName()) + " §r§cis protected!");
        return true;
    }

    //? if 26.3 {
    @Inject(method = "extractTooltip", at = @At("HEAD"), cancellable = true)
    protected void onExtractTooltip(GuiGraphicsExtractor graphics, int mouseX, int mouseY, CallbackInfo ci) {
        GuiEvent.DrawTooltip event = new GuiEvent.DrawTooltip((Screen)(Object)this, graphics, mouseX, mouseY);
        Hkim.EVENT_BUS.post(event);
        if (event.isCancelled()) ci.cancel();
    }
    //? }

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    protected void onMouseClicked(MouseButtonEvent event, boolean doubleClick, CallbackInfoReturnable<Boolean> cir) {
        GuiEvent.MouseClick mcEvent = new GuiEvent.MouseClick((Screen)(Object) this, event, doubleClick);
        Hkim.EVENT_BUS.post(mcEvent);
        if (mcEvent.isCancelled()) cir.cancel();
    }

    @Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
    protected void onKeyPressed(KeyEvent event, CallbackInfoReturnable<Boolean> cir) {
        GuiEvent.KeyPress kpEvent = new GuiEvent.KeyPress((Screen)(Object)this, event);
        Hkim.EVENT_BUS.post(kpEvent);
        if (kpEvent.isCancelled()) cir.cancel();
    }

    //? if 26.3 {
    @Inject(method = "extractSlot", at = @At("HEAD"))
    private void onExtractSlotRarityBackground(GuiGraphicsExtractor graphics, Slot slot, int mouseX, int mouseY, CallbackInfo ci) {
        if (slot != null && slot.hasItem() && !CleanView.isHiddenOffhandSlot(slot)) {
            ItemFeatures.drawRarityBackground(graphics, slot.x, slot.y, slot.getItem());
        }
    }

    @ModifyArg(method = "extractTooltip", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;setTooltipForNextFrame(Lnet/minecraft/client/gui/Font;Ljava/util/List;Ljava/util/Optional;IILnet/minecraft/resources/Identifier;Z)V"), index = 5)
    private Identifier applyRarityTooltipStyle(Identifier originalStyle) {
        if (!ItemFeatures.INSTANCE.isRarityTooltipEnabled() || !LocationUtils.INSTANCE.getInSkyBlock()) return originalStyle;
        if (hoveredSlot != null && hoveredSlot.hasItem()) {
            ItemStack item = hoveredSlot.getItem();
            if (isSkyBlockItem(item)) {
                ItemRarity rarity = getItemRarity(item);
                if (rarity != null) return rarity.getTooltipStyle();
            }
        }
        return originalStyle;
    }

    @Inject(method = "getHoveredSlot", at = @At("RETURN"), cancellable = true)
    private void onGetHoveredSlot(double x, double y, CallbackInfoReturnable<Slot> cir) {
        Slot slot = cir.getReturnValue();
        if (slot == null || !CleanView.isHiddenOffhandSlot(slot)) return;
        cir.setReturnValue(null);
    }
    //? } else {
    /*@Inject(method = "getHoveredSlot", at = @At("RETURN"), cancellable = true)
    private void onGetHoveredSlot(CallbackInfoReturnable<SlotWidget> cir) {
        SlotWidget widget = cir.getReturnValue();
        if (widget == null || !CleanView.isHiddenOffhandSlot(widget.slot())) return;
        cir.setReturnValue(null);
    }
    *///? }
}
