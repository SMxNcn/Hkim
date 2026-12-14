package cn.hkim.addon.utils.ravengard

import cn.hkim.addon.events.impl.TickEvent
import cn.hkim.addon.events.impl.WorldEvent
import cn.hkim.addon.utils.HudUtils
import meteordevelopment.orbit.EventHandler

object InstanceStateTracker {
    private val stats = InstanceStats()
    private var lastSidebar: List<String>? = null

    @EventHandler
    private fun onTick(event: TickEvent.End) {
        val data = HudUtils.getScoreboardLines()
        if (data == null) {
            reset()
            return
        }

        val lines = buildList {
            add(data.title)
            addAll(data.lines)
        }
        if (lines == lastSidebar) return
        lastSidebar = lines

        val ravengard = stats.isRavengardSidebar(lines)
        updateRavengardState(stats.parse(lines), ravengard)
    }

    @EventHandler
    private fun onWorldLoad(event: WorldEvent.Load) = reset()

    @EventHandler
    private fun onWorldUnload(event: WorldEvent.Unload) = reset()

    private fun reset() {
        if (lastSidebar == null && InstanceState.current === InstanceState.EMPTY) return
        lastSidebar = null
        updateRavengardState(InstanceState.EMPTY, false)
    }
}
