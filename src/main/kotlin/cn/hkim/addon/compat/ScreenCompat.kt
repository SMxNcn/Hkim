package cn.hkim.addon.compat

import cn.hkim.addon.mixins.accessors.AbstractContainerScreenAccessor
import net.minecraft.world.inventory.Slot

/** The hovered container slot, adapted to the 26.4 SlotWidget refactor. */
val AbstractContainerScreenAccessor.hoveredSlotCompat: Slot?
    get() {
        //? if 26.3 {
        return this.hoveredSlot
        //? } else {
        //return this.getHoveredSlotWidget()?.slot()
        //? }
    }
