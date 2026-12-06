package cn.hkim.addon.mixins.accessors;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
//? if 26.3 {
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.gen.Accessor;
//? } else {
/*import net.minecraft.client.gui.components.inventory.SlotWidget;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;
*///? }

@Mixin(AbstractContainerScreen.class)
public interface AbstractContainerScreenAccessor {

    //? if 26.3 {
    @Accessor("hoveredSlot")
    @Nullable
    Slot getHoveredSlot();
    //? } else {
    /*@Invoker("getHoveredSlot")
    @Nullable
    SlotWidget getHoveredSlotWidget();
    *///? }

    @Accessor("leftPos")
    int getLeftPos();

    @Accessor("topPos")
    int getTopPos();
}
