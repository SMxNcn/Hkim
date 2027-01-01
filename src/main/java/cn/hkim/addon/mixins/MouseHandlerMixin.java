package cn.hkim.addon.mixins;

import cn.hkim.addon.Hkim;
import cn.hkim.addon.events.impl.InputEvent;
import cn.hkim.addon.events.impl.MouseButtonEvent;
import cn.hkim.addon.features.impl.misc.FreeCam;
import cn.hkim.addon.features.impl.misc.RadialMenu;
import cn.hkim.addon.utils.InputLock;
import cn.hkim.addon.utils.KeyAction;
import cn.hkim.addon.utils.rotation.RotationUtils;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MouseHandler.class)
public class MouseHandlerMixin {

    @Shadow private double accumulatedDX;
    @Shadow private double accumulatedDY;

    @Inject(method = "onButton", at = @At("HEAD"), cancellable = true)
    private void onButton(long handle, MouseButtonInfo rawButtonInfo, int action, CallbackInfo ci) {
        if (action != 1 || Hkim.mc.level == null || Hkim.mc.player == null || Hkim.mc.gui.screen() != null) return;
        int button = rawButtonInfo.button();
        KeyAction keyAction = KeyAction.get(1);
        MouseButtonEvent event = MouseButtonEvent.get(button, keyAction);
        Hkim.EVENT_BUS.post(event);

        if (event.isCancelled() || (InputLock.isClickLocked() && (button == 0 || button == 1))) ci.cancel();
    }

    @Redirect(method = "onButton", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/KeyMapping;click(Lcom/mojang/blaze3d/platform/InputConstants$Key;)V"))
    private static void hkim$postInputEvent(InputConstants.Key key, long handle, MouseButtonInfo rawButtonInfo, int action) {
        InputEvent inputEvent = new InputEvent(key, KeyAction.get(action));
        Hkim.EVENT_BUS.post(inputEvent);
        if (!inputEvent.isCancelled()) {
            KeyMapping.click(key);
        }
    }

    @Inject(method = "onScroll", at = @At("HEAD"), cancellable = true)
    private void hkim$onScroll(long handle, double amountX, double amountY, CallbackInfo ci) {
        if (Hkim.mc.gui.screen() != null) return;
        if (InputLock.isScrollLocked() || RadialMenu.onScroll(amountY)) ci.cancel();
    }

    @Inject(method = "turnPlayer", at = @At("HEAD"))
    private void onTurnPlayerHead(CallbackInfo ci) {
        if (isMouseLocked() && !FreeCam.isFreecamActive()) {
            accumulatedDX = 0.0;
            accumulatedDY = 0.0;
        }
    }

    @Redirect(method = "turnPlayer", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;turn(DD)V"))
    private void freecam$onTurnPlayer(LocalPlayer player, double yRot, double xRot) {
        if (FreeCam.onPlayerTurn(yRot, xRot) && !isMouseLocked()) {
            player.turn(yRot, xRot);
        }
    }

    @Inject(method = "turnPlayer", at = @At("TAIL"))
    private void onTurnPlayer(CallbackInfo ci) {
        if (Hkim.mc.player != null) {
            RotationUtils.syncClientRotation(
                Hkim.mc.player.getYRot(),
                Hkim.mc.player.getXRot()
            );
        }
    }

    @Unique
    private static boolean isMouseLocked() {
        return InputLock.isViewLocked();
    }
}
