package cn.hkim.addon.mixins;

import cn.hkim.addon.features.impl.render.CameraHelper;
import cn.hkim.addon.features.impl.render.CleanView;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EntityRenderer.class)
public class EntityRendererMixin {

    @Inject(method = "shouldRender", at = @At("HEAD"), cancellable = true)
    private void onShouldRender(Entity entity, Frustum culler, double camX, double camY, double camZ, float partialTicks, CallbackInfoReturnable<Boolean> cir) {
        if (CleanView.shouldHideLightning() && entity instanceof LightningBolt) {
            cir.setReturnValue(false);
            return;
        }
        if (CleanView.shouldHideExperienceOrbs() && entity instanceof ExperienceOrb) {
            cir.setReturnValue(false);
            return;
        }
        if (CleanView.shouldHideWitherborn() && entity instanceof WitherBoss && ((WitherBoss) entity).getInvulnerableTicks() == 800) {
            cir.setReturnValue(false);
        }
    }

    @Redirect(method = "extractNameTags(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/client/renderer/entity/state/EntityRenderState;FDD)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/entity/EntityRenderDispatcher;distanceToSqr(Lnet/minecraft/world/entity/Entity;)D"))
    private double hkim$unsmoothedNameTagDistance(EntityRenderDispatcher dispatcher, Entity entity) {
        Vec3 offset = CameraHelper.getSmoothTeleportOffset();
        if (offset == Vec3.ZERO) return dispatcher.distanceToSqr(entity);
        return dispatcher.camera.position().subtract(offset).distanceToSqr(entity.position());
    }
}
