package cn.hkim.addon.utils.ravengard

import cn.hkim.addon.utils.loreString
import net.minecraft.core.component.DataComponents
import net.minecraft.world.entity.player.Inventory
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.component.ItemLore

object EquipmentUpgrade {
    private const val PREFIX = "item/accessories/"

    private val TYPE_PREFIXES = arrayOf(
        PREFIX + "neck",
        PREFIX + "earrings",
        PREFIX + "belt",
        PREFIX + "rings"
    )

    private val EQUIPPED_SLOTS = intArrayOf(9, 10, 11, 12)

    private val NUMBER = Regex("""\d+(?:,\d{3})*(?:\.\d*)?|\.\d+""")

    private val bestUpgrades = arrayOfNulls<ItemStack>(EQUIPPED_SLOTS.size)
    private val bestImprovements = DoubleArray(EQUIPPED_SLOTS.size)
    private val buffCache = object : LinkedHashMap<ItemLore, Map<String, Double>>(64, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<ItemLore, Map<String, Double>>?): Boolean = size > 256
    }

    fun update(inventory: Inventory, candidates: Iterable<ItemStack>) {
        bestUpgrades.fill(null)
        bestImprovements.fill(Double.NEGATIVE_INFINITY)

        val equippedBuffs = Array(EQUIPPED_SLOTS.size) { index ->
            val equipped = inventory.getItem(EQUIPPED_SLOTS[index])
            if (equipmentType(equipped) == index) buffs(equipped) else emptyMap()
        }

        for (candidate in candidates) {
            val type = equipmentType(candidate)
            if (type < 0) continue

            val candidateBuffs = buffs(candidate)
            if (candidateBuffs.isEmpty()) continue

            val currentBuffs = equippedBuffs[type]
            var improvement = 0.0
            var valid = true
            for (key in currentBuffs.keys + candidateBuffs.keys) {
                val delta = candidateBuffs.getOrDefault(key, 0.0) - currentBuffs.getOrDefault(key, 0.0)
                if (delta < 0) {
                    valid = false
                    break
                }
                improvement += delta
            }
            if (valid && improvement > 0 && improvement > bestImprovements[type]) {
                bestUpgrades[type] = candidate
                bestImprovements[type] = improvement
            }
        }
    }

    fun isUpgrade(candidate: ItemStack): Boolean = bestUpgrades.any { it === candidate }

    private fun equipmentType(stack: ItemStack): Int {
        val path = stack.modelPath ?: return -1
        if (path.endsWith("_greyed")) return -1
        return TYPE_PREFIXES.indexOfFirst { path.startsWith(it) }
    }

    private fun buffs(stack: ItemStack): Map<String, Double> {
        val lore = stack.get(DataComponents.LORE) ?: return emptyMap()
        buffCache[lore]?.let { return it }

        val buffs = HashMap<String, Double>()
        for (text in stack.loreString) {
            var index = 0
            while (index < text.length && Character.isWhitespace(text.codePointAt(index))) {
                index = text.offsetByCodePoints(index, 1)
            }
            if (index >= text.length) continue

            index = text.offsetByCodePoints(index, 1)
            while (index < text.length) {
                val codePoint = text.codePointAt(index)
                if (codePoint != 0xFE0F && Character.getType(codePoint) != Character.NON_SPACING_MARK.toInt()) break
                index = text.offsetByCodePoints(index, 1)
            }

            var negative = false
            if (index < text.length && (text[index] == '+' || text[index] == '-')) {
                negative = text[index] == '-'
                index++
            }

            val numberStart = index
            while (index < text.length) {
                val character = text[index]
                if ((character !in '0'..'9') && character != ',' && character != '.') break
                index++
            }
            val number = text.substring(numberStart, index)
            if (!NUMBER.matches(number)) continue
            val value = number.replace(",", "").toDoubleOrNull() ?: continue

            if (index < text.length && text[index] == '%') index++
            if (index >= text.length || !Character.isWhitespace(text.codePointAt(index))) continue
            while (index < text.length && Character.isWhitespace(text.codePointAt(index))) {
                index = text.offsetByCodePoints(index, 1)
            }
            if (index >= text.length) continue

            val name = text.substring(index).trimEnd()
            if (name != "Crown" && name != "Crowns") {
                buffs[name] = if (negative) -value else value
            }
        }

        buffCache[lore] = buffs
        return buffs
    }
}
