package cn.hkim.addon.features.impl.skyblock

import cn.hkim.addon.Hkim.mc
import cn.hkim.addon.events.impl.InputEvent
import cn.hkim.addon.events.impl.TickEvent
import cn.hkim.addon.features.Category
import cn.hkim.addon.features.Module
import cn.hkim.addon.features.ModuleInfo
import cn.hkim.addon.utils.KeyAction
import cn.hkim.addon.utils.boundKey
import cn.hkim.addon.utils.hasEthermerge
import cn.hkim.addon.utils.rightClick
import cn.hkim.addon.utils.schedule
import cn.hkim.addon.utils.skyblock.LocationUtils
import meteordevelopment.orbit.EventHandler
import cn.hkim.addon.features.impl.misc.FreeCam

@ModuleInfo("etherwarp", Category.SKYBLOCK)
object Etherwarp : Module("Etherwarp", "Sneak to instantly Etherwarp with AOTV/AOTE.") {
    private var handledThisPress = false
    private var lastEtherwarpTime: Long = 0

    @EventHandler
    private fun onInput(event: InputEvent) {
        if (!enabled || FreeCam.isFreecamActive || !LocationUtils.inSkyBlock || mc.player == null || mc.gui.screen() != null) return
        if (event.action != KeyAction.Press) return
        if (event.key != mc.options.keyShift.boundKey) return
        if (handledThisPress) return
        handledThisPress = true

        val stack = mc.player?.mainHandItem ?: return
        if (stack.hasEthermerge) {
            val currentTime = System.currentTimeMillis()
            if (currentTime - lastEtherwarpTime < 150) return

            schedule(1) { rightClick() }
            lastEtherwarpTime = currentTime
        }
    }

    @EventHandler
    private fun onTick(event: TickEvent.End) {
        if (!mc.options.keyShift.isDown) {
            handledThisPress = false
        }
    }
}