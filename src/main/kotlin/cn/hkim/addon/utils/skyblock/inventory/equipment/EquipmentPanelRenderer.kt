package cn.hkim.addon.utils.skyblock.inventory.equipment

import cn.hkim.addon.Hkim.mc
import cn.hkim.addon.compat.RenderCompat
import cn.hkim.addon.features.impl.skyblock.ItemFeatures
import cn.hkim.addon.mixins.accessors.AbstractContainerScreenAccessor
import cn.hkim.addon.utils.getItemRarity
import cn.hkim.addon.utils.isSkyBlockItem
import cn.hkim.addon.utils.mcGuiMouseX
import cn.hkim.addon.utils.mcGuiMouseY
import cn.hkim.addon.utils.skyblock.LocationUtils
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.screens.Screen
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen
import net.minecraft.client.gui.screens.inventory.InventoryScreen
//? if 26.4 {
/*import net.minecraft.client.gui.screens.inventory.tooltip.DefaultTooltipPositioner
*///? }
import net.minecraft.core.component.DataComponents
import net.minecraft.resources.Identifier

/** Draws the cached equipment panel inside the player inventory screen. */
object EquipmentPanelRenderer {
    const val PANEL_X = 77
    const val PANEL_Y = 8
    const val SLOT_SPACING = 18
    const val SLOT_COUNT = 4

    private const val HIT_SIZE = 16

    private const val SLOT_U = 76f
    private const val SLOT_V = 61f
    private const val SLOT_SIZE = 18
    private const val SLOT_TEXTURE_SIZE = 256

    private val HIGHLIGHT_BACK = Identifier.withDefaultNamespace("container/slot_highlight_back")
    private val HIGHLIGHT_FRONT = Identifier.withDefaultNamespace("container/slot_highlight_front")

    fun render(graphics: GuiGraphicsExtractor, screen: InventoryScreen) {
        val accessor = screen as AbstractContainerScreenAccessor
        val left = accessor.leftPos
        val top = accessor.topPos
        val mouseX = mcGuiMouseX.toInt()
        val mouseY = mcGuiMouseY.toInt()
        val hovered = slotAt(left, top, mouseX, mouseY)
        val stacks = EquipmentCache.slots

        for (i in 0 until SLOT_COUNT) {
            val x = left + PANEL_X
            val y = top + PANEL_Y + i * SLOT_SPACING

            if (i < SLOT_COUNT - 1) {
                graphics.blit(
                    RenderCompat.GUI_TEXTURED,
                    AbstractContainerScreen.INVENTORY_LOCATION,
                    x - 1, y - 1,
                    SLOT_U, SLOT_V,
                    SLOT_SIZE, SLOT_SIZE,
                    SLOT_TEXTURE_SIZE, SLOT_TEXTURE_SIZE,
                )
            }

            if (i == hovered) graphics.blitSprite(RenderCompat.GUI_TEXTURED, HIGHLIGHT_BACK, x - 4, y - 4, 24, 24)

            val stack = stacks[i]
            if (!stack.isEmpty) {
                ItemFeatures.drawRarityBackground(graphics, x, y, stack)
                graphics.item(stack, x, y, x + y * 176)
                graphics.itemDecorations(mc.font, stack, x, y)
            }

            if (i == hovered) graphics.blitSprite(RenderCompat.GUI_TEXTURED, HIGHLIGHT_FRONT, x - 4, y - 4, 24, 24)
        }

        if (hovered >= 0 && screen.menu.carried.isEmpty) {
            val stack = stacks[hovered]
            if (!stack.isEmpty) {
                val rarityStyle = if (ItemFeatures.isRarityTooltipEnabled && LocationUtils.inSkyBlock && isSkyBlockItem(stack)) {
                    getItemRarity(stack)?.tooltipStyle
                } else {
                    null
                }
                val style = rarityStyle ?: stack.get(DataComponents.TOOLTIP_STYLE)
                val lines = Screen.getTooltipFromItem(mc, stack)
                //? if 26.3 {
                graphics.setTooltipForNextFrame(
                    mc.font,
                    lines,
                    stack.tooltipImage,
                    mouseX,
                    mouseY,
                    style,
                    true,
                )
                //? } else {
                /*graphics.setTooltipForNextFrame(
                    mc.font,
                    lines.map { it.visualOrderText },
                    stack.tooltipImage,
                    DefaultTooltipPositioner.INSTANCE,
                    mouseX,
                    mouseY,
                    false,
                    style,
                    1, // 标题行数，其后加额外间距
                )
                *///? }
            }
        }
    }

    fun slotAt(left: Int, top: Int, mouseX: Int, mouseY: Int): Int {
        val x = left + PANEL_X
        for (i in 0 until SLOT_COUNT) {
            val y = top + PANEL_Y + i * SLOT_SPACING
            if (mouseX >= x && mouseX < x + HIT_SIZE && mouseY >= y && mouseY < y + HIT_SIZE) return i
        }
        return -1
    }
}
