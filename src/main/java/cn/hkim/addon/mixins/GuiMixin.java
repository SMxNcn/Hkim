package cn.hkim.addon.mixins;

import cn.hkim.addon.utils.NoGui;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Gui.class)
public class GuiMixin {

    @Inject(method = "setScreen(Lnet/minecraft/client/gui/screens/Screen;)V", at = @At("HEAD"), cancellable = true)
    private void hkim$onSetScreen(Screen screen, CallbackInfo ci) {
        if (screen != null && NoGui.consume(screen)) ci.cancel();
    }
}
