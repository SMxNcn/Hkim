package cn.hkim.addon.utils

import cn.hkim.addon.Hkim.mc
import cn.hkim.addon.events.impl.TickEvent
import cn.hkim.addon.features.impl.misc.SwapOptions
import cn.hkim.addon.utils.render.island.IslandQueue
import cn.hkim.addon.utils.render.island.IslandRenderer
import meteordevelopment.orbit.EventHandler
import net.minecraft.client.gui.screens.Screen
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen
import java.util.*

object NoGui {
    private data class Info(val title: String, val detail: String)

    private val interceptors = LinkedHashMap<Any, (AbstractContainerScreen<*>) -> Boolean>()
    private val active = LinkedHashSet<Any>()
    private val infos = IdentityHashMap<Any, Info>()

    val isActive: Boolean get() = active.isNotEmpty()

    fun register(owner: Any, interceptor: (AbstractContainerScreen<*>) -> Boolean) {
        interceptors[owner] = interceptor
    }

    fun begin(owner: Any) {
        active += owner
    }

    fun end(owner: Any) {
        active -= owner
        infos.remove(owner)
    }

    fun setInfo(owner: Any, title: String, detail: String) {
        infos[owner] = Info(title, detail)
    }

    @JvmStatic
    fun consume(screen: Screen): Boolean {
        if (active.isEmpty()) return false
        val container = screen as? AbstractContainerScreen<*> ?: return false
        for (owner in active.toList()) {
            val interceptor = interceptors[owner] ?: continue
            if (interceptor(container)) return true
        }
        return false
    }

    @EventHandler
    private fun onTick(event: TickEvent.End) {
        if (active.isEmpty() || infos.isEmpty()) return
        if (!SwapOptions.showSwapInfo || mc.gui.hud.isHidden) return
        val info = active.firstNotNullOfOrNull { infos[it] } ?: return
        IslandRenderer.showMessage(
            info.title,
            info.detail,
            centered = true,
            priority = IslandQueue.PRIORITY_NO_GUI_INFO,
            key = "nogui-info",
        )
    }
}
