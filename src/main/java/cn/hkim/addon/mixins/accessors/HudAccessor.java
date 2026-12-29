package cn.hkim.addon.mixins.accessors;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Hud.class)
public interface HudAccessor {
    @Invoker("extractTabList")
    void hkimExtractTabList(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker);
}
