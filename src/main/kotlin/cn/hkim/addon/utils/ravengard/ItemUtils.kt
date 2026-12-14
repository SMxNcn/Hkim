package cn.hkim.addon.utils.ravengard

import cn.hkim.addon.Hkim.mc
import cn.hkim.addon.events.impl.TickEvent
import cn.hkim.addon.utils.loreString
import meteordevelopment.orbit.EventHandler
import net.minecraft.core.component.DataComponents
import net.minecraft.world.entity.EquipmentSlot
import net.minecraft.world.item.ItemStack

private val valueRegex = Regex("""([\d.,]+)\s*Crowns?\b""")
private val defenseRegex = Regex("""([\d.,]+)\s*Defense\b""")
private val damageRegex = Regex("""([\d.,]+)\s*(?:Ranged Attack\s+)?Damage\b""")
private val attackSpeedRegex = Regex("""([\d.,]+)\s*(?:Ranged Attack\s+)?Attack Speed\b""")
private val percentRegex = Regex("""([\d.,]+)%""")
private val percentOnlyRegex = Regex("""^\+?([\d.,]+)%$""")
private val modifierRegex = Regex("""\(\+\s*([\d.,]+)x\)""", RegexOption.IGNORE_CASE)

const val AUTO_ATTACK_SHARE = 0.5
const val ABILITY_DAMAGE_SHARE = 1.0 - AUTO_ATTACK_SHARE

/**
 * Ravengard equipment stats parsed from an item's lore.
 */
data class ItemStats(
    val value: Int = 0,
    val damage: Double = 0.0,
    val attackSpeed: Double = 1.0,
    val defense: Double = 0.0,
    val abilityDamageBoost: Double = 0.0,
    val modifier: Double = 1.0
) {
    val isWeapon: Boolean get() = damage > 0.0
    val isArmor: Boolean get() = defense > 0.0
    val hasModifier: Boolean get() = modifier > 1.0

    val dps: Double get() = damage * attackSpeed
    val abilityDamage: Double get() = damage * (1.0 + abilityDamageBoost / 100.0)

    val weaponScore: Double
        get() = damage * (AUTO_ATTACK_SHARE * attackSpeed + ABILITY_DAMAGE_SHARE * (1.0 + abilityDamageBoost / 100.0))
    val armorScore: Double get() = defense
    val score: Double get() = weaponScore + armorScore

    companion object {
        val EMPTY = ItemStats()

        fun parse(lines: List<String>): ItemStats = ItemStats(
            value = lines.firstStat(valueRegex)?.toInt() ?: 0,
            damage = lines.maxStat(damageRegex) ?: 0.0,
            attackSpeed = lines.maxStat(attackSpeedRegex) ?: 1.0,
            defense = lines.maxStat(defenseRegex) ?: 0.0,
            abilityDamageBoost = lines.abilityDamageBoost(),
            modifier = lines.maxStat(modifierRegex) ?: 1.0
        )
    }
}

val ItemStack.itemStats: ItemStats
    get() = ItemStats.parse(loreString)

val ItemStack.itemScore: Double
    get() = itemStats.score

const val RAVENGARD_NAMESPACE = "hypixel_ravengard"

val ItemStack.modelPath: String?
    get() = get(DataComponents.ITEM_MODEL)
        ?.takeIf { it.namespace == RAVENGARD_NAMESPACE }
        ?.path

val ItemStack.isUnusable: Boolean
    get() = modelPath?.endsWith("_greyed") == true

private fun String.toStatDouble(): Double? = replace(",", "").toDoubleOrNull()

private fun List<String>.firstStat(regex: Regex): Double? {
    for (line in this) {
        val value = regex.find(line)?.groupValues?.get(1)?.toStatDouble() ?: continue
        return value
    }
    return null
}

private fun List<String>.maxStat(regex: Regex): Double? =
    mapNotNull { line -> regex.find(line)?.groupValues?.get(1)?.toStatDouble() }.maxOrNull()

private fun List<String>.abilityDamageBoost(): Double {
    for (i in indices) {
        if (!this[i].contains("Ability Damage Boost")) continue

        val raw = percentRegex.find(this[i])?.groupValues?.get(1)
            ?: getOrNull(i - 1)?.trim()?.let { percentOnlyRegex.find(it)?.groupValues?.get(1) }
            ?: continue
        return raw.toStatDouble() ?: 0.0
    }
    return 0.0
}

object ArmorDefence {
    private val slots = arrayOf(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET)
    private val cached = MutableList(slots.size) { 0.0 }
    private val lastStacks = Array(slots.size) { ItemStack.EMPTY }

    val values: List<Double> get() = cached.toList()

    fun defenseOf(slot: EquipmentSlot): Double {
        val index = slots.indexOf(slot)
        return if (index >= 0) cached[index] else 0.0
    }

    @EventHandler
    private fun onTick(event: TickEvent.Start) {
        val player = mc.player
        for (i in slots.indices) {
            val stack = player?.getItemBySlot(slots[i]) ?: ItemStack.EMPTY
            if (ItemStack.matches(stack, lastStacks[i])) continue

            lastStacks[i] = stack.copy()
            cached[i] = if (stack.isEmpty) 0.0 else stack.itemStats.defense
        }
    }
}