package cn.hkim.addon.mixins;

import cn.hkim.addon.Hkim;
import cn.hkim.addon.events.impl.GuiEvent;
import cn.hkim.addon.features.impl.render.CameraHelper;
import cn.hkim.addon.utils.rotation.RotationUtils;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.network.protocol.game.ClientboundPlayerRotationPacket;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Set;

import static cn.hkim.addon.Hkim.mc;

@Mixin(ClientPacketListener.class)
public class ClientPacketListenerMixin {

    @ModifyExpressionValue(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/DebugScreenOverlay;showNetworkCharts()Z"))
    private boolean showNetworkCharts(boolean original) {
        return true;
    }

    @Inject(method = "handleContainerSetSlot", at = @At("TAIL"))
    private void handleContainerSetSlot(ClientboundContainerSetSlotPacket packet, CallbackInfo ci) {
        if (mc.gui.screen() instanceof AbstractContainerScreen<?> containerScreen && mc.gui.screen() != null) {
            GuiEvent.SlotUpdate event = new GuiEvent.SlotUpdate(mc.gui.screen(), packet, containerScreen.getMenu());
            Hkim.EVENT_BUS.post(event);
        }
    }

    @Redirect(method = "handleMovePlayer", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;getYRot()F"))
    private float hkim$silentAcceptTeleportYaw(Player player) {
        if (RotationUtils.isSilentAiming() || RotationUtils.isStoppingAiming()) {
            return RotationUtils.getServerYaw();
        }
        return player.getYRot();
    }

    @Redirect(method = "handleMovePlayer", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;getXRot()F"))
    private float hkim$silentAcceptTeleportPitch(Player player) {
        if (RotationUtils.isSilentAiming() || RotationUtils.isStoppingAiming()) {
            return RotationUtils.getServerPitch();
        }
        return player.getXRot();
    }

    @Inject(method = "handleMovePlayer", at = @At("TAIL"))
    private void hkim$smoothTeleportAfterMovePlayer(ClientboundPlayerPositionPacket packet, CallbackInfo ci) {
        CameraHelper.onPlayerTeleport();
    }

    @Inject(method = "handleMovePlayer", at = @At("TAIL"))
    private void hkim$resyncSilentAfterTeleport(ClientboundPlayerPositionPacket packet, CallbackInfo ci) {
        if (!RotationUtils.isSilentAiming() && !RotationUtils.isStoppingAiming()) return;
        if (mc.player == null || mc.player.isPassenger()) return;

        Set<Relative> relatives = packet.relatives();
        boolean relativeYaw = relatives.contains(Relative.Y_ROT);
        boolean relativePitch = relatives.contains(Relative.X_ROT);

        float yaw = relativeYaw ? RotationUtils.getServerYaw() : mc.player.getYRot();
        float pitch = relativePitch ? RotationUtils.getServerPitch() : mc.player.getXRot();
        RotationUtils.resyncServerRotation(yaw, pitch);
    }

    @Inject(method = "handleRotatePlayer", at = @At("TAIL"))
    private void hkim$resyncSilentAfterForcedRotation(ClientboundPlayerRotationPacket packet, CallbackInfo ci) {
        if (!RotationUtils.isSilentAiming() && !RotationUtils.isStoppingAiming()) return;
        if (mc.player == null || mc.player.isPassenger()) return;

        RotationUtils.resyncServerRotation(mc.player.getYRot(), mc.player.getXRot());
    }
}