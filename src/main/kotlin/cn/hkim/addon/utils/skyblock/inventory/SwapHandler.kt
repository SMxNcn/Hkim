package cn.hkim.addon.utils.skyblock.inventory

import cn.hkim.addon.Hkim
import cn.hkim.addon.Hkim.mc
import cn.hkim.addon.events.impl.PacketReceiveEvent
import cn.hkim.addon.events.impl.TickEvent
import cn.hkim.addon.features.impl.misc.SwapOptions
import cn.hkim.addon.utils.ViewLock
import cn.hkim.addon.utils.cleanString
import cn.hkim.addon.utils.render.island.IslandQueue
import cn.hkim.addon.utils.render.island.IslandRenderer
import cn.hkim.addon.utils.schedule
import meteordevelopment.orbit.EventHandler
import net.minecraft.client.gui.screens.Screen
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen
import net.minecraft.client.player.ClientInput
import net.minecraft.network.chat.Component
import net.minecraft.network.protocol.game.ClientboundOpenScreenPacket
import net.minecraft.world.entity.player.Input

data class SwapInfo(val title: String, val detail: String)

abstract class SwapHandler {
    companion object {
        @JvmStatic var isInSwap = false
            private set
        private var swapInfo: SwapInfo? = null
        private var savedInput: ClientInput? = null
        private val handlers = mutableListOf<SwapHandler>()

        const val TIMEOUT_MS = 2000L

        /** Resets every swap handler and clears the global swap state. */
        fun resetSwap() {
            handlers.toList().forEach { it.reset() }
        }

        fun startSwap(info: SwapInfo? = null) {
            swapInfo = info
        }

        @JvmStatic
        fun consumeScreen(screen: Screen): Boolean {
            if (!SwapOptions.noGui) return false
            val containerScreen = screen as? AbstractContainerScreen<*> ?: return false
            val title = containerScreen.title
            val handler = handlers.firstOrNull { it.isActive && it.matchesTitle(title.cleanString) } ?: return false
            activateSwap()
            handler.consumeGuiOpen(title)
            return true
        }

        private fun activateSwap() {
            if (isInSwap) return
            isInSwap = true
            if (SwapOptions.noGui) ViewLock.lock(SwapOptions)
            saveAndStopInput()
        }

        fun endSwap() {
            ViewLock.unlock(SwapOptions)
            isInSwap = false
            swapInfo = null
            restoreInput()
        }

        private fun saveAndStopInput() {
            val player = mc.player ?: return
            savedInput = player.input
            player.input = object : ClientInput() {
                init {
                    keyPresses = Input(false, false, false, false, false, false, false)
                }
                override fun tick() {}
            }
        }

        private fun restoreInput() {
            val saved = savedInput ?: return
            mc.player?.input = saved
            savedInput = null
        }
    }

    @Volatile var isActive = false
        protected set
    @Volatile var isProcessing = false
        protected set
    @Volatile var containerId = -1
        protected set
    protected var callback: ((Boolean) -> Unit)? = null

    init {
        handlers += this
        Hkim.EVENT_BUS.subscribe(this)
    }

    @EventHandler
    private fun onTick(event: TickEvent.End) {
        if (!isActive || !isInSwap) return
        val info = swapInfo ?: return
        if (!SwapOptions.noGui || !SwapOptions.showSwapInfo || mc.gui.hud.isHidden) return
        IslandRenderer.showMessage(
            info.title,
            info.detail,
            centered = true,
            priority = IslandQueue.PRIORITY_SWAP_INFO,
            key = "swap-info",
        )
    }

    @EventHandler
    protected open fun onPacket(event: PacketReceiveEvent) {
        if (!isActive) return
        val packet = event.packet as? ClientboundOpenScreenPacket ?: return
        if (!matchesTitle(packet.title.cleanString)) return
        containerId = packet.containerId
        if (!SwapOptions.noGui) {
            schedule(1) {
                if (!isActive) return@schedule
                activateSwap()
                consumeGuiOpen(packet.title)
            }
        }
    }

    fun consumeGuiOpen(title: Component): Boolean {
        if (!isActive) return false
        if (isProcessing) return true
        handleGuiOpen(title.cleanString)
        return true
    }

    protected abstract fun matchesTitle(title: String): Boolean

    protected abstract fun handleGuiOpen(title: String)

    protected open fun reset() {
        callback = null
        isActive = false
        isProcessing = false
        containerId = -1
        endSwap()
    }
}

abstract class PagedSwapHandler(private val titleRegex: Regex) : SwapHandler() {
    final override fun matchesTitle(title: String) = titleRegex.containsMatchIn(title)

    protected fun parsePageInfo(title: String): Pair<Int, Int>? {
        val (current, total) = titleRegex.find(title)?.destructured ?: return null
        return (current.toIntOrNull() ?: return null) to (total.toIntOrNull() ?: return null)
    }
}