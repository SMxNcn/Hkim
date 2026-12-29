package cn.hkim.addon.compat.tab

import cn.hkim.addon.Hkim.mc
import cn.hkim.addon.mixins.accessors.HudAccessor
import net.minecraft.client.DeltaTracker
import net.minecraft.client.gui.GuiGraphicsExtractor

object VanillaTab {
    fun draw(graphics: GuiGraphicsExtractor, tickTracker: DeltaTracker) {
        //? if 26.3 {
        (mc.gui.hud as HudAccessor).hkimExtractTabList(graphics, tickTracker)
        //? } else {
        /*mc.gui.hud.tabList.extractRenderState(graphics)
        *///? }
    }
}
