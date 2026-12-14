package cn.hkim.addon.features.impl.skyblock

import cn.hkim.addon.events.impl.GuiEvent
import cn.hkim.addon.features.Category
import cn.hkim.addon.features.Module
import cn.hkim.addon.features.ModuleInfo
import cn.hkim.addon.mixins.accessors.AbstractContainerScreenAccessor
import cn.hkim.addon.utils.sendCommand
import cn.hkim.addon.utils.skyblock.LocationUtils
import cn.hkim.addon.utils.skyblock.inventory.equipment.EquipmentPanelRenderer
import meteordevelopment.orbit.EventHandler
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.screens.inventory.InventoryScreen

@ModuleInfo("equipment_panel", Category.SKYBLOCK, true)
object EquipmentPanel : Module("Equipment Panel", "Shows your cached equipment in the inventory.") {
    private var lastClickTime = 0L

    @EventHandler
    private fun onMouseClick(event: GuiEvent.MouseClick) {
        if (!shouldShowInInventory()) return
        val screen = event.screen as? InventoryScreen ?: return
        val accessor = screen as AbstractContainerScreenAccessor
        val hovered = EquipmentPanelRenderer.slotAt(
            accessor.leftPos,
            accessor.topPos,
            event.click.x().toInt(),
            event.click.y().toInt(),
        )
        if (hovered < 0) return

        event.cancel()
        val now = System.currentTimeMillis()
        if (now - lastClickTime < 500L) return
        lastClickTime = now
        sendCommand("stats")
    }

    @JvmStatic
    fun shouldShowInInventory(): Boolean = enabled && LocationUtils.inSkyBlock

    @JvmStatic
    fun render(graphics: GuiGraphicsExtractor, screen: InventoryScreen) {
        if (!shouldShowInInventory()) return
        EquipmentPanelRenderer.render(graphics, screen)
    }
}
