package cn.hkim.addon.utils.skyblock.mining

import cn.hkim.addon.utils.enchantment
import net.minecraft.tags.FluidTags
import net.minecraft.world.entity.EquipmentSlot
import net.minecraft.world.entity.player.Player
import kotlin.math.ceil
import kotlin.math.max

object MiningPredictor {
    private const val DEFAULT_INSTANT_MULTIPLIER = 60
    private const val MIN_TICKS = 4f

    fun exactTicks(
        strength: Int,
        speed: Int,
        instantMultiplier: Int = DEFAULT_INSTANT_MULTIPLIER,
        penalty: Int = 1
    ): Float {
        if (strength <= 0 || speed <= 0) return Float.MAX_VALUE
        val effectiveSpeed = speed.toFloat() / penalty.coerceAtLeast(1)
        if (effectiveSpeed > strength * instantMultiplier) return 1f
        val exact = strength * 30f / effectiveSpeed
        return max(MIN_TICKS, exact)
    }

    data class Prediction(
        val serverTicks: Int,
        val nextCarry: Float,
    )

    fun predict(carry: Float, remainingTicks: Float): Prediction {
        val remaining = remainingTicks - carry
        val ticks = if (remaining <= 0f) 1 else ceil(remaining).toInt().coerceAtLeast(1)
        val nextCarry = (carry + ticks - remainingTicks).coerceIn(0f, 1f - 1e-4f)
        return Prediction(ticks, nextCarry)
    }

    fun miningPenalty(player: Player): Int {
        val headInWater = player.isEyeInFluid(FluidTags.WATER)
        val hasAquaAffinity = player.getItemBySlot(EquipmentSlot.HEAD).enchantment("aqua_affinity") > 0
        return if (!player.onGround() || (headInWater && !hasAquaAffinity)) 5 else 1
    }
}
