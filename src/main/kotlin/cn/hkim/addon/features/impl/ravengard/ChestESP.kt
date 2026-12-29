package cn.hkim.addon.features.impl.ravengard

import cn.hkim.addon.Hkim.mc
import cn.hkim.addon.config.settings.BooleanSetting
import cn.hkim.addon.config.settings.ColorSetting
import cn.hkim.addon.config.settings.NumberSetting
import cn.hkim.addon.config.settings.SelectorSetting
import cn.hkim.addon.events.impl.RenderEvent
import cn.hkim.addon.features.Category
import cn.hkim.addon.features.Module
import cn.hkim.addon.features.ModuleInfo
import cn.hkim.addon.utils.Colors
import cn.hkim.addon.utils.ravengard.containerKind
import cn.hkim.addon.utils.ravengard.inRavengardInstance
import cn.hkim.addon.utils.ravengard.isExitPortal
import cn.hkim.addon.utils.ravengard.modelPath
import cn.hkim.addon.utils.render.drawStyledBox
import meteordevelopment.orbit.EventHandler
import net.minecraft.world.entity.Display
import net.minecraft.world.entity.Interaction
import net.minecraft.world.phys.AABB
import java.awt.Color

@ModuleInfo("chest_esp", Category.RAVENGARD, false)
object ChestESP : Module("Chest ESP", "Highlights chests and loot bags.") {
    private val color by ColorSetting("Color", "ESP color.", Colors.MINECRAFT_GOLD.rgb)
    private val style by SelectorSetting("Style", "Box style.", listOf("Filled", "Outline", "Filled Outline"), "Outline")
    private val lootBags by BooleanSetting("Include Loot Bags", "Also highlight loot bags.", true)
    private val range by NumberSetting("Range", "Only highlight containers within this range.", 25f, 0f, 128f, 1f, "m")

    @EventHandler
    private fun onExtract(event: RenderEvent.Extract) {
        if (!enabled || !inRavengardInstance) return
        val level = mc.level ?: return
        val player = mc.player ?: return
        val maxDistanceSqr = range.toDouble() * range.toDouble()

        val boxes = ArrayList<AABB>()
        for (entity in level.entitiesForRendering()) {
            if (entity !is Display.ItemDisplay) continue
            if (entity.distanceToSqr(player) > maxDistanceSqr) continue
            val kind = containerKind(entity.itemStack.modelPath) ?: continue
            if (!lootBags && kind == "loot_bag") continue
            val box = boxFor(entity)
            if (boxes.none { it.intersects(box.inflate(0.5)) }) boxes.add(box)
        }

        val espColor = Color(color)
        for (box in boxes) {
            event.drawStyledBox(box, espColor, style, false)
        }
    }

    private fun boxFor(display: Display.ItemDisplay): AABB {
        val level = mc.level
        if (level != null) {
            val near = display.boundingBox.inflate(2.5)
            val interaction = level.getEntities(null, near) { it is Interaction && !it.isExitPortal }
                .filterIsInstance<Interaction>()
                .minByOrNull { it.boundingBox.center.distanceToSqr(display.position()) }
            if (interaction != null) return interaction.boundingBox
        }
        val pos = display.position()
        return AABB(pos.x - 0.65, pos.y - 0.65, pos.z - 0.65, pos.x + 0.65, pos.y + 0.65, pos.z + 0.65)
    }
}
