package cn.hkim.addon.utils.skyblock.mining

import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.world.level.ClipContext
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.phys.AABB
import net.minecraft.world.phys.BlockHitResult
import net.minecraft.world.phys.HitResult
import net.minecraft.world.phys.Vec3
import net.minecraft.world.phys.shapes.CollisionContext
import net.minecraft.world.phys.shapes.VoxelShape
import kotlin.math.abs
import kotlin.random.Random

object HitPosHelper {
    private const val JITTER = 0.2
    private const val FACE_EPS = 1.0e-5
    private val rng = Random

    fun pickHitPos(level: Level, pos: BlockPos, state: BlockState, eyePos: Vec3): Vec3? {
        val shape = state.getCollisionShape(level, pos, CollisionContext.empty())
        if (shape.isEmpty) return null

        val centre = Vec3(pos.x + 0.5, pos.y + 0.5, pos.z + 0.5)
        clipToBlock(level, eyePos, centre, pos)?.let { r ->
            return refineHitPoint(level, pos, shape, eyePos, r)
        }

        val candidates = listOf(
            Vec3(pos.x + 0.5, pos.y + 0.85, pos.z + 0.5),   // upper segment
            Vec3(pos.x + 0.85, pos.y + 0.5, pos.z + 0.5),   // east bias
            Vec3(pos.x + 0.15, pos.y + 0.5, pos.z + 0.5),   // west bias
            Vec3(pos.x + 0.5,  pos.y + 0.5, pos.z + 0.85),  // south bias
            Vec3(pos.x + 0.5,  pos.y + 0.5, pos.z + 0.15),  // north bias
        )
        for (target in candidates) {
            clipToBlock(level, eyePos, target, pos)?.let { r ->
                return refineHitPoint(level, pos, shape, eyePos, r)
            }
        }
        return null
    }

    private fun clipToBlock(level: Level, from: Vec3, to: Vec3, targetPos: BlockPos): BlockHitResult? {
        val ctx = ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty())
        val result = level.clip(ctx)
        return result.takeIf { it.type == HitResult.Type.BLOCK && it.blockPos == targetPos }
    }

    private fun refineHitPoint(level: Level, pos: BlockPos, shape: VoxelShape, eyePos: Vec3, hit: BlockHitResult): Vec3 {
        val face = hit.direction
        val box = findHitFaceBox(shape, pos, hit.location, face) ?: return hit.location

        if (face.axis == Direction.Axis.Y) {
            val jit = Vec3(
                (hit.location.x + (rng.nextDouble() - 0.5) * JITTER).coerceIn(box.minX, box.maxX),
                hit.location.y,
                (hit.location.z + (rng.nextDouble() - 0.5) * JITTER).coerceIn(box.minZ, box.maxZ),
            )
            return if (hasLineOfSight(level, eyePos, jit, pos)) jit else hit.location
        }

        val yFrom = maxOf(box.minY, pos.y + 0.2)
        val yTo = minOf(box.maxY, pos.y + 0.8)
        val lo = if (yTo - yFrom > FACE_EPS) yFrom else box.minY
        val hi = if (yTo - yFrom > FACE_EPS) yTo else box.maxY

        repeat(4) {
            val y = lo + rng.nextDouble() * (hi - lo)
            val candidate = when (face.axis) {
                Direction.Axis.X -> Vec3(
                    hit.location.x,
                    y,
                    (hit.location.z + (rng.nextDouble() - 0.5) * JITTER).coerceIn(box.minZ, box.maxZ),
                )
                Direction.Axis.Z -> Vec3(
                    (hit.location.x + (rng.nextDouble() - 0.5) * JITTER).coerceIn(box.minX, box.maxX),
                    y,
                    hit.location.z,
                )
                else -> return@repeat
            }
            if (hasLineOfSight(level, eyePos, candidate, pos)) return candidate
        }
        return hit.location
    }

    private fun findHitFaceBox(shape: VoxelShape, pos: BlockPos, point: Vec3, face: Direction): AABB? {
        for (box in shape.toAabbs()) {
            val world = box.move(pos.x.toDouble(), pos.y.toDouble(), pos.z.toDouble())

            val onPlane = when (face) {
                Direction.WEST -> abs(point.x - world.minX) <= FACE_EPS
                Direction.EAST -> abs(point.x - world.maxX) <= FACE_EPS
                Direction.NORTH -> abs(point.z - world.minZ) <= FACE_EPS
                Direction.SOUTH -> abs(point.z - world.maxZ) <= FACE_EPS
                Direction.DOWN -> abs(point.y - world.minY) <= FACE_EPS
                Direction.UP -> abs(point.y - world.maxY) <= FACE_EPS
            }
            if (!onPlane) continue

            val inFace = when (face.axis) {
                Direction.Axis.X -> point.y in (world.minY - FACE_EPS)..(world.maxY + FACE_EPS) &&
                    point.z in (world.minZ - FACE_EPS)..(world.maxZ + FACE_EPS)
                Direction.Axis.Y -> point.x in (world.minX - FACE_EPS)..(world.maxX + FACE_EPS) &&
                    point.z in (world.minZ - FACE_EPS)..(world.maxZ + FACE_EPS)
                Direction.Axis.Z -> point.x in (world.minX - FACE_EPS)..(world.maxX + FACE_EPS) &&
                    point.y in (world.minY - FACE_EPS)..(world.maxY + FACE_EPS)
            }
            if (inFace) return world
        }
        return null
    }


    fun hasLineOfSight(level: Level, from: Vec3, to: Vec3, targetPos: BlockPos): Boolean {
        val dir = to.subtract(from)
        if (dir.lengthSqr() < 1.0E-8) return false
        val extended = to.add(dir.normalize().scale(1.0e-4))
        return clipToBlock(level, from, extended, targetPos) != null
    }

    fun matchesAnyMineral(state: BlockState): Boolean {
        return MineralType.fromBlock(state.block) != null
    }
}