package cn.hkim.addon.utils.ravengard

import cn.hkim.addon.Hkim.mc

@Volatile
var inRavengard: Boolean = false
    private set

inline val inRavengardInstance: Boolean
    get() = inRavengard && InstanceState.current.isValid

internal fun updateRavengardState(state: InstanceState, ravengard: Boolean) {
    InstanceState.current = state
    inRavengard = ravengard
}

fun statsMessage(): String {
    val state = InstanceState.current
    val time = state.elapsedSeconds?.let { "${it / 60}:${(it % 60).toString().padStart(2, '0')}" } ?: "-"
    return "Kills: ${state.kills} | Alive: ${state.alivePlayers} | Remaining Teams: ${state.remainingTeams} | Portals: ${state.portals} | Time: $time"
}

fun valueMessage(): String {
    val inventory = mc.player?.inventory ?: return "Inventory value: 0 Crowns"
    var total = 0
    for (slot in 0 until inventory.containerSize) {
        val stack = inventory.getItem(slot)
        if (stack.isEmpty) continue
        total += stack.itemStats.value * stack.count
    }
    return "Inventory value: $total Crown(s)"
}
