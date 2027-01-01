package cn.hkim.addon.utils.skyblock.mining

import cn.hkim.addon.Hkim.mc
import cn.hkim.addon.events.impl.WorldEvent
import cn.hkim.addon.mixins.accessors.MultiPlayerGameModeAccessor
import cn.hkim.addon.utils.ServerUtils
import meteordevelopment.orbit.EventHandler
import net.minecraft.core.BlockPos
import net.minecraft.world.entity.player.Player
import kotlin.math.ceil

object Pingless {
    private const val PING_LEAD_FACTOR = 0.6f
    private const val MAX_PING_LEAD_TICKS = 3f

    private data class BlockProgress(
        val remainingTicks: Float,
        val referenceTicks: Float,
    )

    private val progressByPos = HashMap<Long, BlockProgress>()

    private var target: BlockPos? = null
    private var startTick = -1L
    private var safeTick = -1L
    private var lastReadyTarget: BlockPos? = null

    private var lastStartPos: BlockPos? = null
    private var lastStartTick = -1L

    private var carryTicks = 0f
    private var nextCarryTicks = 0f
    private var hasPrediction = false

    private var storedProgress: BlockProgress? = null
    private var progressInitialized = false
    private var startBaseRemaining = 0f
    private var startExactTicks = 1f
    private var currentBaseRemaining = 0f
    private var lastExactTicks = 1f
    private var lastAccrualTick = -1L

    val hasTarget: Boolean get() = target != null
    val hasStarted: Boolean get() = startTick >= 0
    val hasEstimate: Boolean get() = safeTick >= 0
    val carry: Float get() = carryTicks

    fun currentTarget(): BlockPos? = target
    fun lastReadyTarget(): BlockPos? = lastReadyTarget

    fun setTarget(pos: BlockPos?) {
        target = pos
        startTick = -1L
        safeTick = -1L
        storedProgress = pos?.let { progressByPos[it.asLong()] }
        progressInitialized = false
        startBaseRemaining = 0f
        startExactTicks = 1f
        currentBaseRemaining = 0f
        lastExactTicks = 1f
        lastAccrualTick = -1L
        hasPrediction = false
        nextCarryTicks = carryTicks
    }

    fun reset() {
        saveTargetProgress()
        target = null
        startTick = -1L
        safeTick = -1L
        lastReadyTarget = null
        carryTicks = 0f
        nextCarryTicks = 0f
        hasPrediction = false
        clearActiveProgress()
    }

    fun completeTarget() {
        val completed = target
        saveTargetProgress()
        if (hasPrediction) carryTicks = nextCarryTicks
        if (completed != null) {
            val player = mc.player
            if (safeTick >= 0 && player != null && player.tickCount.toLong() >= safeTick) {
                lastReadyTarget = completed.immutable()
            }
        }
        target = null
        startTick = -1L
        safeTick = -1L
        hasPrediction = false
        nextCarryTicks = carryTicks
        clearActiveProgress()
    }

    private fun clearActiveProgress() {
        storedProgress = null
        progressInitialized = false
        startBaseRemaining = 0f
        startExactTicks = 1f
        currentBaseRemaining = 0f
        lastExactTicks = 1f
        lastAccrualTick = -1L
    }

    private fun saveTargetProgress() {
        val pos = target ?: return
        if (!progressInitialized) return
        val key = pos.asLong()
        val state = mc.level?.getBlockState(pos)
        if (state == null || state.isAir || MineralType.fromBlock(state.block) == null) {
            progressByPos.remove(key)
            return
        }
        val reference = lastExactTicks.coerceAtLeast(0.0001f)
        val remaining = currentBaseRemaining.coerceIn(0f, reference)
        if (remaining <= 0.0001f || remaining >= reference - 0.0001f) {
            progressByPos.remove(key)
        } else {
            progressByPos[key] = BlockProgress(remaining, reference)
        }
    }

    private fun recordUntrackedProgress(pos: BlockPos, fromTick: Long, toTick: Long) {
        if (toTick <= fromTick) return
        val key = pos.asLong()
        val state = mc.level?.getBlockState(pos) ?: return
        if (state.isAir) {
            progressByPos.remove(key)
            return
        }
        val mineral = MineralType.fromBlock(state.block) ?: return
        val player = mc.player ?: return
        if (!MiningStatsTracker.hasSpeed) return
        val speed = MiningStatsTracker.currentSpeed(player)
        if (speed <= 0) return
        val exact = MiningPredictor.exactTicks(
            mineral.strengthOf(state.block),
            speed,
            mineral.instantMultiplier,
            MiningPredictor.miningPenalty(player)
        )
        if (exact == Float.MAX_VALUE || exact <= 0f) return
        val tps = ServerUtils.averageTps.takeIf { it > 0f } ?: 20f
        val serverTicks = (toTick - fromTick) * (tps / 20f)
        val previousAtCurrent = progressByPos[key]?.let {
            if (it.referenceTicks > 0f) it.remainingTicks * (exact / it.referenceTicks) else exact
        } ?: exact
        val remaining = (previousAtCurrent - serverTicks).coerceIn(0f, exact)
        if (remaining <= 0.0001f || remaining >= exact - 0.0001f) {
            progressByPos.remove(key)
        } else {
            progressByPos[key] = BlockProgress(remaining, exact)
        }
    }

    private fun clearProgress() {
        progressByPos.clear()
        carryTicks = 0f
        nextCarryTicks = 0f
        hasPrediction = false
        lastStartPos = null
        lastStartTick = -1L
        clearActiveProgress()
    }

    @EventHandler
    private fun onStartBreak(event: WorldEvent.BlockBreakStart) {
        val previousPos = lastStartPos
        if (previousPos != null && previousPos != event.pos &&
            previousPos != target && previousPos != lastReadyTarget && lastStartTick >= 0L
        ) {
            recordUntrackedProgress(previousPos, lastStartTick, event.startTick.toLong())
        }

        if (event.pos == target && startTick >= 0) return

        lastStartPos = event.pos
        lastStartTick = event.startTick.toLong()
        if (event.pos != target) return
        startTick = event.startTick.toLong()
        update()
    }

    @EventHandler
    private fun onBlockUpdate(event: WorldEvent.BlockUpdate) {
        val key = event.pos.asLong()
        val changed = !HitPosHelper.matchesAnyMineral(event.newState) ||
            event.oldState.block !== event.newState.block
        if (!changed) return
        progressByPos.remove(key)
        if (event.pos == lastReadyTarget) lastReadyTarget = null
    }

    @EventHandler
    private fun onWorldLoad(event: WorldEvent.Load) = clearProgress()

    @EventHandler
    private fun onWorldUnload(event: WorldEvent.Unload) = clearProgress()

    fun update(): Boolean {
        val player = mc.player ?: return false
        val tracked = target ?: return false
        val level = mc.level ?: return false
        val state = level.getBlockState(tracked)
        val mineral = MineralType.fromBlock(state.block) ?: return false
        val strength = mineral.strengthOf(state.block)

        if (strength <= 0 || !MiningStatsTracker.hasSpeed) {
            safeTick = -1L
            hasPrediction = false
            return false
        }

        val speed = MiningStatsTracker.currentSpeed(player)
        if (speed <= 0) {
            safeTick = -1L
            hasPrediction = false
            return false
        }

        if (startTick < 0) {
            val gameMode = mc.gameMode ?: return false
            val destroyPos = (gameMode as? MultiPlayerGameModeAccessor)?.destroyBlockPos
            if (gameMode.isDestroying && destroyPos == tracked) {
                startTick = if (lastStartPos == tracked) lastStartTick else player.tickCount.toLong()
            } else {
                safeTick = -1L
                hasPrediction = false
                return false
            }
        }

        val tps = ServerUtils.averageTps.takeIf { it > 0f } ?: 20f
        val penalty = MiningPredictor.miningPenalty(player)
        val exact = MiningPredictor.exactTicks(strength, speed, mineral.instantMultiplier, penalty)
        if (exact == Float.MAX_VALUE || exact <= 0f) {
            safeTick = -1L
            hasPrediction = false
            return false
        }

        if (!progressInitialized) {
            val stored = storedProgress
            val scaled = if (stored != null && stored.referenceTicks > 0f) {
                stored.remainingTicks * (exact / stored.referenceTicks)
            } else {
                exact
            }
            startBaseRemaining = scaled.coerceIn(0f, exact)
            startExactTicks = exact
            currentBaseRemaining = startBaseRemaining
            lastExactTicks = exact
            lastAccrualTick = startTick
            progressInitialized = true
        } else {
            if (lastExactTicks <= 0f) lastExactTicks = exact
            if (exact != lastExactTicks) {
                val scale = exact / lastExactTicks
                currentBaseRemaining = (currentBaseRemaining * scale).coerceIn(0f, exact)
                lastExactTicks = exact
            }
        }

        val now = player.tickCount.toLong()
        if (lastAccrualTick < 0L) lastAccrualTick = now
        if (now > lastAccrualTick) {
            val delta = (now - lastAccrualTick).coerceAtMost(20L)
            val serverDelta = delta * (tps / 20f)
            currentBaseRemaining = (currentBaseRemaining - serverDelta).coerceAtLeast(0f)
            lastAccrualTick = now
        }

        val remainingWork = (startBaseRemaining * (exact / startExactTicks.coerceAtLeast(0.0001f)))
            .coerceIn(0f, exact)
        val prediction = MiningPredictor.predict(carryTicks, remainingWork)
        val clientTicks = prediction.serverTicks * (20f / tps)

        val oneWayTicks = ServerUtils.averagePing / 100f
        val pingLeadTicks = minOf(oneWayTicks * PING_LEAD_FACTOR, MAX_PING_LEAD_TICKS)

        // Umber/Tungsten/Glacite use a higher strength cap and a lower scale.
        // Hard gemstones (4000 strength) use a higher scale so they keep their 3-tick.
        // NEED MORE TESTS FOR THESE VALUES.
        val (strengthCap, advanceScale) = when (mineral) {
            MineralType.UMBER, MineralType.TUNGSTEN, MineralType.GLACITE -> 5000 to 0.45f
            MineralType.JASPER, MineralType.ONYX, MineralType.AQUAMARINE, MineralType.CITRINE, MineralType.PERIDOT -> 4000 to 0.5625f
            else -> 4000 to 0.5f
        }
        val cappedStrength = minOf(strength, strengthCap)
        val baseAdvance = cappedStrength / 1000f * advanceScale + pingLeadTicks
        val advanceTicks = minOf(baseAdvance, clientTicks * 0.5f)
        val safeDelay = maxOf(1f, clientTicks - advanceTicks)

        safeTick = startTick + ceil(safeDelay).toLong()
        nextCarryTicks = prediction.nextCarry
        hasPrediction = true
        return true
    }

    fun isReady(player: Player): Boolean =
        safeTick >= 0 && player.tickCount.toLong() >= safeTick

    fun ticksRemaining(player: Player): Long =
        if (safeTick < 0) -1L else (safeTick - player.tickCount.toLong()).coerceAtLeast(0L)
}
