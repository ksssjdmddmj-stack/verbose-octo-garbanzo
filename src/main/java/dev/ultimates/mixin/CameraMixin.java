package dev.ultimates.mixin;

import dev.ultimates.client.ClientFx;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Camera.class)
public abstract class CameraMixin {
    @Shadow protected abstract void setPosition(Vec3 position);
    @Shadow protected abstract void setRotation(float yRot, float xRot);

    @Inject(method = "setup", at = @At("TAIL"))
    private void ult$cinematic(CallbackInfo ci) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;
        float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        float blend = ClientFx.blend(partial);
        float shake = ClientFx.shake(partial);
        if (blend <= 0 && shake <= 0) return;

        Camera camera = (Camera) (Object) this;
        float yaw = camera.yRot();
        float pitch = camera.xRot();
        Vec3 position = camera.position();

        if (blend > 0) {
            Vec3 forward = Vec3.directionFromRotation(pitch, yaw);
            double extra = ClientFx.distance() * blend;
            Vec3 wanted = position.subtract(forward.scale(extra)).add(0, extra * 0.35, 0);
            HitResult hit = mc.level.clip(new ClipContext(position, wanted,
                    ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, mc.player));
            if (hit.getType() != HitResult.Type.MISS) {
                wanted = position.lerp(hit.getLocation(), 0.9);
            }
            position = wanted;
        }
        if (shake > 0) {
            double time = (ClientFx.age() + partial) * 2.3;
            yaw += (float) Math.sin(time * 1.7) * shake * 2.0f;
            pitch += (float) Math.cos(time * 2.9) * shake * 1.6f;
            position = position.add(0, Math.sin(time * 3.7) * shake * 0.18, 0);
        }
        setRotation(yaw, pitch);
        setPosition(position);
    }
}
