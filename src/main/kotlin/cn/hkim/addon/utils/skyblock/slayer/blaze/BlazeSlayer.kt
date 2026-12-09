package cn.hkim.addon.utils.skyblock.slayer.blaze

import cn.hkim.addon.Hkim.mc
import cn.hkim.addon.utils.clean
import cn.hkim.addon.utils.skyblock.slayer.SlayerHandler
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.decoration.ArmorStand
import net.minecraft.world.entity.monster.Blaze
import net.minecraft.world.entity.monster.skeleton.AbstractSkeleton
import net.minecraft.world.entity.monster.zombie.ZombifiedPiglin
import net.minecraft.world.phys.AABB
import net.minecraft.world.phys.Vec3

object BlazeSlayer : SlayerHandler {
    data class ShieldBoss(val entity: Entity, val type: HellionType, val hits: Int)

    var showShield = true
    var hideParticles = true

    private val shieldPattern = Regex("""(AURIC|ASHEN|SPIRIT|CRYSTAL)\s+\D?\s*(\d)(?:\s|$)""")

    var shieldBosses: List<ShieldBoss> = emptyList()
        private set

    @Volatile
    var particleCenters: List<Vec3> = emptyList()
        private set

    override fun onTick() {
        if (!showShield && !hideParticles) {
            reset()
            return
        }

        val level = mc.level ?: return
        val detected = mutableListOf<ShieldBoss>()

        for (stand in level.entitiesForRendering()) {
            if (!stand.isAlive || stand !is ArmorStand) continue

            val match = shieldPattern.find(stand.name.string.clean) ?: continue
            val type = HellionType.entries.firstOrNull { it.name == match.groupValues[1] } ?: continue
            val hits = match.groupValues[2].toIntOrNull()?.takeIf { it in 1..8 } ?: continue

            val box = AABB(
                stand.x - 1.5, stand.y - 8.0, stand.z - 1.5,
                stand.x + 1.5, stand.y + 0.5, stand.z + 1.5
            )
            val boss = level.getEntities(null, box) { isBlazeBoss(it) }
                .minByOrNull { it.distanceToSqr(stand) } ?: continue

            detected.add(ShieldBoss(boss, type, hits))
        }

        shieldBosses = detected
        particleCenters = if (hideParticles) detected.map { it.entity.position() } else emptyList()
    }

    fun shouldHideParticles(x: Double, y: Double, z: Double, radius: Float): Boolean {
        val centers = particleCenters
        if (centers.isEmpty()) return false

        val radiusSqr = radius * radius
        return centers.any { it.distanceToSqr(x, y, z) <= radiusSqr }
    }

    private fun isBlazeBoss(entity: Entity): Boolean =
        entity.isAlive && (entity is Blaze || entity is ZombifiedPiglin || entity is AbstractSkeleton)

    override fun reset() {
        if (shieldBosses.isNotEmpty()) shieldBosses = emptyList()
        if (particleCenters.isNotEmpty()) particleCenters = emptyList()
    }
}
