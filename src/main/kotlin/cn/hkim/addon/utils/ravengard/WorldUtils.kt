package cn.hkim.addon.utils.ravengard

import net.minecraft.world.entity.Interaction
import kotlin.math.abs

const val EXIT_PORTAL_MODEL = "item/gameplay/portals/exit_portal"
private const val CHESTS_PREFIX = "item/gameplay/chests/"
private const val LOOT_BAG_PREFIX = "item/gameplay/lootbag"

private const val EXIT_PORTAL_WIDTH = 1.2f
private const val EXIT_PORTAL_HEIGHT = 2.5f
private const val SIZE_TOLERANCE = 0.01f

/** Font glyphs of the chest GUI backgrounds (ui/menu/background/chest*.png). */
val CHEST_GUI_GLYPHS: Set<Char> = setOf('\uE235', '\uE236', '\uE23E', '\uE23F', '\uE240', '\uE241', '\uE242')

val Interaction.isExitPortal: Boolean
    get() = abs(bbWidth - EXIT_PORTAL_WIDTH) < SIZE_TOLERANCE && abs(bbHeight - EXIT_PORTAL_HEIGHT) < SIZE_TOLERANCE

fun containerKind(modelPath: String?): String? {
    if (modelPath == null) return null
    if (modelPath.startsWith(CHESTS_PREFIX)) {
        return when (val type = modelPath.removePrefix(CHESTS_PREFIX).substringBefore('/')) {
            "gold", "silver", "golem", "boss", "stash" -> type
            else -> "chest"
        }
    }
    if (modelPath.startsWith(LOOT_BAG_PREFIX)) return "loot_bag"
    return null
}
