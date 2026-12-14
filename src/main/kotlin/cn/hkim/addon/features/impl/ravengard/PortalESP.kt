package cn.hkim.addon.features.impl.ravengard

import cn.hkim.addon.Hkim.mc
import cn.hkim.addon.config.settings.ColorSetting
import cn.hkim.addon.config.settings.SelectorSetting
import cn.hkim.addon.events.impl.RenderEvent
import cn.hkim.addon.features.Category
import cn.hkim.addon.features.Module
import cn.hkim.addon.features.ModuleInfo
import cn.hkim.addon.utils.Colors
import cn.hkim.addon.utils.ravengard.EXIT_PORTAL_MODEL
import cn.hkim.addon.utils.ravengard.inRavengardInstance
import cn.hkim.addon.utils.ravengard.isExitPortal
import cn.hkim.addon.utils.ravengard.modelPath
import cn.hkim.addon.utils.render.drawStyledBox
import meteordevelopment.orbit.EventHandler
import net.minecraft.world.entity.Display
import net.minecraft.world.entity.Interaction
import net.minecraft.world.phys.AABB
import java.awt.Color

@ModuleInfo("portal_esp", Category.RAVENGARD, false)
object PortalESP : Module("Portal ESP", "Highlights the escape portal.") {
    private val color by ColorSetting("Color", "ESP color.", Colors.MINECRAFT_AQUA.rgb)
    private val style by SelectorSetting("Style", "Box style.", listOf("Filled", "Outline", "Filled Outline"), "Outline")

    @EventHandler
    private fun onExtract(event: RenderEvent.Extract) {
        if (!enabled || !inRavengardInstance) return
        val level = mc.level ?: return

        val boxes = ArrayList<AABB>()

        for (entity in level.entitiesForRendering()) {
            if (entity is Interaction && entity.isExitPortal) boxes.add(entity.boundingBox.move(0.0, -0.15, 0.0))
        }

        for (entity in level.entitiesForRendering()) {
            if (entity !is Display.ItemDisplay) continue
            if (entity.itemStack.modelPath?.startsWith(EXIT_PORTAL_MODEL) != true) continue
            val box = displayBox(entity)
            if (boxes.none { it.intersects(box.inflate(1.0)) }) boxes.add(box)
        }

        val espColor = Color(color)
        for (box in boxes) {
            event.drawStyledBox(box, espColor, style, false)
        }
    }

    private fun displayBox(display: Display.ItemDisplay): AABB {
        val pos = display.position()
        return AABB(pos.x - 1.3, pos.y - 0.75, pos.z - 1.3, pos.x + 1.3, pos.y + 1.25, pos.z + 1.3)
    }
}
