
package com.dragonwind;

import net.magister.bookofdragons.entity.base.dragon.DragonBase;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

import org.joml.Vector3f;

@EventBusSubscriber(
        modid = "dragonwind",
        value = Dist.CLIENT,
        bus = EventBusSubscriber.Bus.GAME
)
public class StereoController {

    // Stereo configuration.


    private static final float MAX_PAN = 0.85F;

    private static final float MIN_SPEED = 2.0F;
    private static final float FULL_EFFECT_SPEED = 12.0F;

    private static final float ATTACK = 0.25F;
    private static final float RELEASE = 0.15F;

    private static final float DEADZONE = 0.015F;

    private static float pan = 0F;
    private static int previousDragonId = -1;

    @SubscribeEvent
    public static void onClientTick(
            ClientTickEvent.Post event
    ) {

        Minecraft mc = Minecraft.getInstance();

        if (mc.player == null || mc.level == null) {
            reset();
            return;
        }

        if (mc.isPaused()) return;

        if (!(mc.player.getVehicle() instanceof DragonBase dragon)) {
            reset();
            return;
        }

        if (!dragon.isFlying()
                || dragon.bodyOnGround()
                || dragon.isInWater()) {

            reset();
            return;
        }

        if (previousDragonId != dragon.getId()) {
            reset();
            previousDragonId = dragon.getId();
        }

        Vec3 velocity = dragon.getDeltaMovement();

        float speed = (float) velocity.length() * 20F;

        float targetPan = 0F;

        if (speed > MIN_SPEED) {

            Camera camera = mc.gameRenderer.getMainCamera();

            Vector3f cameraLeft = camera.getLeftVector();

            Vec3 cameraRight = new Vec3(
                    -cameraLeft.x(),
                    -cameraLeft.y(),
                    -cameraLeft.z()
            );

            Vec3 direction = velocity.normalize();

            float lateralFlow = (float)
                    direction.dot(cameraRight);

// Calculate the actual descent angle.
            float diveAngle = (float) Math.toDegrees(
                    Math.atan2(
                            -velocity.y,
                            Math.sqrt(
                                    velocity.x * velocity.x
                                            + velocity.z * velocity.z
                            )
                    )
            );

// Smoothly restore original stereo during dives.
            float diveBlend = Mth.clamp(
                    (diveAngle - 10.0F) / 20.0F,
                    0.0F,
                    1.0F
            );

// Smoothstep transition.
            diveBlend = diveBlend * diveBlend
                    * (3.0F - 2.0F * diveBlend);

            lateralFlow *= Mth.lerp(
                    diveBlend,
                    -1.0F,
                    1.0F
            );

            if (Math.abs(lateralFlow) < DEADZONE) {
                lateralFlow = 0F;
            }

            float speedFactor = Mth.clamp(
                    (speed - MIN_SPEED)
                            / (FULL_EFFECT_SPEED - MIN_SPEED),
                    0F,
                    1F
            );

            targetPan = Mth.clamp(
                    lateralFlow
                            * DragonWindConfig.STRENGTH.get().floatValue()
                            * speedFactor,
                    -MAX_PAN,
                    MAX_PAN
            );
        }

        float smoothing =
                Math.abs(targetPan) > Math.abs(pan)
                        ? ATTACK
                        : RELEASE;

        pan = Mth.lerp(
                smoothing,
                pan,
                targetPan
        );

        if (Math.abs(pan) < 0.001F) {
            pan = 0F;
        }
    }

    public static float getPan() {
        return DragonWindConfig.STEREO.get() ? pan : 0F;
    }

    private static void reset() {
        pan = 0F;
        previousDragonId = -1;
    }
}
