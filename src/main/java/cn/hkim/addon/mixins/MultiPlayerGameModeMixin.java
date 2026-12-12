package cn.hkim.addon.mixins;

import cn.hkim.addon.Hkim;
import cn.hkim.addon.events.impl.WorldEvent;
import cn.hkim.addon.utils.rotation.RotationUtils;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MultiPlayerGameMode.class)
public class MultiPlayerGameModeMixin {

    @Unique
    private float hkim$savedYaw;

    @Unique
    private float hkim$savedPitch;

    @Unique
    private boolean hkim$rotationSwapped;

    @Inject(method = "startDestroyBlock", at = @At("HEAD"))
    private void onStartDestroyBlock(BlockPos pos, Direction direction, CallbackInfoReturnable<Boolean> cir) {
        if (Hkim.mc.player != null) {
            Hkim.EVENT_BUS.post(new WorldEvent.BlockBreakStart(pos, Hkim.mc.player.tickCount));
        }
    }

    /**
     * ServerboundUseItemPacket copies the player's current yaw/pitch, so while
     * silent aiming we swap in the silent rotation before the packet is built.
     */
    @Inject(method = "useItem", at = @At("HEAD"))
    private void hkim$swapRotationForUseItem(Player player, InteractionHand hand, CallbackInfoReturnable<InteractionResult> cir) {
        this.hkim$rotationSwapped = false;
        if (!(player instanceof LocalPlayer localPlayer) || player != Hkim.mc.player) return;
        if (!RotationUtils.isSilentAiming() && !RotationUtils.isStoppingAiming()) return;

        this.hkim$savedYaw = localPlayer.getYRot();
        this.hkim$savedPitch = localPlayer.getXRot();
        localPlayer.setYRot(RotationUtils.getServerYaw());
        localPlayer.setXRot(RotationUtils.getServerPitch());
        this.hkim$rotationSwapped = true;
    }

    @Inject(method = "useItem", at = @At("RETURN"))
    private void hkim$restoreRotationAfterUseItem(Player player, InteractionHand hand, CallbackInfoReturnable<InteractionResult> cir) {
        if (!this.hkim$rotationSwapped) return;
        this.hkim$rotationSwapped = false;
        if (!(player instanceof LocalPlayer localPlayer)) return;

        localPlayer.setYRot(this.hkim$savedYaw);
        localPlayer.setXRot(this.hkim$savedPitch);
    }
}
