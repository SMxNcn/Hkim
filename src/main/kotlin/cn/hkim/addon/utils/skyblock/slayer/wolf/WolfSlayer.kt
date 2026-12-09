package cn.hkim.addon.utils.skyblock.slayer.wolf

import cn.hkim.addon.Hkim.mc
import cn.hkim.addon.mixins.accessors.WolfAccessor
import cn.hkim.addon.utils.skyblock.slayer.SlayerHandler
import net.minecraft.resources.ResourceKey
import net.minecraft.world.entity.animal.wolf.Wolf
import net.minecraft.world.entity.animal.wolf.WolfVariant
import net.minecraft.world.entity.animal.wolf.WolfVariants

object WolfSlayer : SlayerHandler {
    val BOSS_VARIANT: ResourceKey<WolfVariant> = WolfVariants.SNOWY

    var boss: Wolf? = null
        private set

    override fun onTick() {
        val level = mc.level ?: run {
            reset()
            return
        }
        val player = mc.player ?: run {
            reset()
            return
        }

        var nearest: Wolf? = null
        var nearestDist = Double.MAX_VALUE

        for (entity in level.entitiesForRendering()) {
            if (entity !is Wolf || !entity.isAlive) continue

            val key = (entity as WolfAccessor).invokeGetVariant().unwrapKey().orElse(null) ?: continue
            if (key != BOSS_VARIANT) continue

            val dist = entity.distanceToSqr(player)
            if (dist < nearestDist) {
                nearestDist = dist
                nearest = entity
            }
        }

        boss = nearest
    }

    override fun reset() {
        boss = null
    }
}
