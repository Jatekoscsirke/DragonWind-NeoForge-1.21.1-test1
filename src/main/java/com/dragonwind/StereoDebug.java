
package com.dragonwind;

import com.mojang.logging.LogUtils;
import org.slf4j.Logger;

import net.magister.bookofdragons.entity.base.dragon.DragonBase;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

import org.joml.Vector3f;

import java.util.Locale;

@EventBusSubscriber(
        modid = "dragonwind",
        value = Dist.CLIENT,
        bus = EventBusSubscriber.Bus.GAME
)
public class StereoDebug {

    private static final Logger LOGGER = LogUtils.getLogger();



    private static boolean flying = false;

    private static int previousDragonId = -1;
    private static int flightTick = 0;

    private static float cameraYaw = 0F;
    private static float cameraPitch = 0F;

    private static float dragonYaw = 0F;
    private static float dragonPitch = 0F;

    private static float flightYaw = 0F;
    private static float flightPitch = 0F;

    private static float previousYaw = 0F;
    private static float previousPitch = 0F;

    private static float yawRate = 0F;
    private static float pitchRate = 0F;

    private static float speed = 0F;
    private static float horizontalSpeed = 0F;
    private static float verticalSpeed = 0F;

    private static float airflowAngle = 0F;

    private static float lateralFlow = 0F;
    private static float verticalFlow = 0F;
    private static float forwardFlow = 0F;

    private static float stereoPan = 0F;
    private static float peakLeft = 0F;
    private static float peakRight = 0F;

    private static float movementTurnRate = 0F;

    private static Vec3 previousVelocity = Vec3.ZERO;

    @SubscribeEvent
    public static void onClientTick(
            ClientTickEvent.Post event
    ) {

        Minecraft mc = Minecraft.getInstance();

        if (mc.player == null || mc.level == null) {
            finishFlight();
            return;
        }

        if (mc.isPaused()) return;

        if (!(mc.player.getVehicle() instanceof DragonBase dragon)) {
            finishFlight();
            return;
        }

        if (!dragon.isFlying()
                || dragon.bodyOnGround()
                || dragon.isInWater()) {

            finishFlight();
            return;
        }

        Camera camera = mc.gameRenderer.getMainCamera();

        cameraYaw = Mth.wrapDegrees(camera.getYRot());
        cameraPitch = camera.getXRot();

        dragonYaw = Mth.wrapDegrees(dragon.getYRot());
        dragonPitch = dragon.getXRot();

        Vec3 velocity = dragon.getDeltaMovement();

        speed = (float) velocity.length() * 20F;

        horizontalSpeed = (float) Math.sqrt(
                velocity.x * velocity.x
                        + velocity.z * velocity.z
        ) * 20F;

        verticalSpeed = (float) velocity.y * 20F;

        boolean newFlight =
                !flying || previousDragonId != dragon.getId();

        if (newFlight) {

            finishFlight();

            flightTick = 0;

            previousYaw = cameraYaw;
            previousPitch = cameraPitch;
            previousVelocity = velocity;

            stereoPan = 0F;
            peakLeft = 0F;
            peakRight = 0F;

            if (DragonWindConfig.LOGGING.get()) {
                LOGGER.info(
                        "[DragonWindStereo] START dragon={} id={}",
                        dragon.getType(),
                        dragon.getId()
                );
            }
        }

        flying = true;
        previousDragonId = dragon.getId();
        flightTick++;

        // Camera rotation rates.

        yawRate = Mth.wrapDegrees(
                cameraYaw - previousYaw
        ) * 20F;

        pitchRate = (
                cameraPitch - previousPitch
        ) * 20F;

        // Actual movement direction.

        if (horizontalSpeed > 0.1F) {

            flightYaw = Mth.wrapDegrees(
                    (float) Math.toDegrees(
                            Math.atan2(-velocity.x, velocity.z)
                    )
            );

        } else {

            flightYaw = cameraYaw;
        }

        if (speed > 0.1F) {

            flightPitch = (float) -Math.toDegrees(
                    Math.atan2(verticalSpeed, horizontalSpeed)
            );

        } else {

            flightPitch = cameraPitch;
        }

        airflowAngle = Mth.wrapDegrees(
                flightYaw - cameraYaw
        );

        // Full 3D camera-relative airflow.

        Vector3f cameraLeft = camera.getLeftVector();
        Vector3f cameraUp = camera.getUpVector();
        Vector3f cameraForward = camera.getLookVector();

        Vec3 right = new Vec3(
                -cameraLeft.x(),
                -cameraLeft.y(),
                -cameraLeft.z()
        );

        Vec3 up = new Vec3(
                cameraUp.x(),
                cameraUp.y(),
                cameraUp.z()
        );

        Vec3 forward = new Vec3(
                cameraForward.x(),
                cameraForward.y(),
                cameraForward.z()
        );

        Vec3 velocityPerSecond = velocity.scale(20F);

        lateralFlow = (float) velocityPerSecond.dot(right);
        verticalFlow = (float) velocityPerSecond.dot(up);
        forwardFlow = (float) velocityPerSecond.dot(forward);

        // Actual 3D change in movement direction.

        movementTurnRate = 0F;

        if (speed > 2F
                && previousVelocity.length() * 20F > 2F) {

            double dot = velocity.normalize().dot(
                    previousVelocity.normalize()
            );

            dot = Mth.clamp(dot, -1.0, 1.0);

            movementTurnRate = (float) Math.toDegrees(
                    Math.acos(dot)
            ) * 20F;
        }

        // Experimental stereo calculation.

        float targetPan = 0F;

        if (speed > 2F) {

            targetPan = Mth.clamp(
                    lateralFlow / speed,
                    -1F,
                    1F
            );
        }

        stereoPan = Mth.lerp(
                0.20F,
                stereoPan,
                targetPan
        );

        peakLeft = Math.min(peakLeft, stereoPan);
        peakRight = Math.max(peakRight, stereoPan);

        // Record every client tick.

        if (DragonWindConfig.LOGGING.get()) {

            LOGGER.info(
                    "[DragonWindStereo] DATA " +
                            "tick={} " +
                            "speed={} horizontal={} vertical={} " +
                            "camYaw={} camPitch={} " +
                            "dragonYaw={} dragonPitch={} " +
                            "flightYaw={} flightPitch={} " +
                            "yawRate={} pitchRate={} " +
                            "movementTurn={} airflowAngle={} " +
                            "lateralFlow={} verticalFlow={} " +
                            "forwardFlow={} pan={} " +
                            "peakLeft={} peakRight={} " +
                            "upX={} upY={} upZ={}",

                    flightTick,

                    format(speed),
                    format(horizontalSpeed),
                    format(verticalSpeed),

                    format(cameraYaw),
                    format(cameraPitch),

                    format(dragonYaw),
                    format(dragonPitch),

                    format(flightYaw),
                    format(flightPitch),

                    format(yawRate),
                    format(pitchRate),

                    format(movementTurnRate),
                    format(airflowAngle),

                    format(lateralFlow),
                    format(verticalFlow),
                    format(forwardFlow),

                    format(stereoPan),
                    format(peakLeft),
                    format(peakRight),

                    format(up.x),
                    format(up.y),
                    format(up.z)
            );
        }

        previousYaw = cameraYaw;
        previousPitch = cameraPitch;
        previousVelocity = velocity;
    }

    @SubscribeEvent
    public static void onRenderGui(
            RenderGuiEvent.Post event
    ) {

        Minecraft mc = Minecraft.getInstance();

        if (!DragonWindConfig.STEREO_HUD.get() || !flying || mc.options.hideGui) return;

        GuiGraphics gui = event.getGuiGraphics();

        int width = 225;
        int height = 254;

        int x = gui.guiWidth() - width - 8;
        int y = 8;

        gui.fill(
                x, y,
                x + width,
                y + height,
                0xCC101010
        );

        x += 8;
        y += 8;

        draw(gui, "STEREO DIAGNOSTICS", x, y, 0xFF8ACBFF);

        y += 18;

        draw(gui, "LOGGING: " + (DragonWindConfig.LOGGING.get() ? "ON" : "OFF"),
                x, y, 0xFF77DDAA);
        y += 14;

        draw(gui, "Speed: " + format(speed) + " b/s", x, y, -1);
        y += 12;

        draw(gui, "Camera yaw: " + format(cameraYaw), x, y, -1);
        y += 12;

        draw(gui, "Camera pitch: " + format(cameraPitch), x, y, -1);
        y += 12;

        draw(gui, "Dragon yaw: " + format(dragonYaw), x, y, -1);
        y += 12;

        draw(gui, "Dragon pitch: " + format(dragonPitch), x, y, -1);
        y += 12;

        draw(gui, "Flight yaw: " + format(flightYaw), x, y, -1);
        y += 12;

        draw(gui, "Flight pitch: " + format(flightPitch), x, y, -1);
        y += 12;

        draw(gui, "Yaw rate: " + format(yawRate), x, y, -1);
        y += 12;

        draw(gui, "Pitch rate: " + format(pitchRate), x, y, -1);
        y += 12;

        draw(gui, "Movement turn: " + format(movementTurnRate), x, y, -1);
        y += 12;

        draw(gui, "Lateral flow: " + format(lateralFlow), x, y, -1);
        y += 12;

        draw(gui, "Vertical flow: " + format(verticalFlow), x, y, -1);
        y += 12;

        draw(gui, "Stereo pan: " + format(stereoPan),
                x, y, 0xFF77DDAA);
        y += 12;

        draw(gui, "Peak L/R: " + format(peakLeft)
                + " / " + format(peakRight), x, y, -1);

        y += 18;

        int barX = x + 12;
        int barWidth = 180;
        int center = barX + barWidth / 2;

        gui.fill(
                barX, y,
                barX + barWidth, y + 8,
                0xFF333333
        );

        gui.fill(
                center, y - 2,
                center + 1, y + 10,
                0xFF888888
        );

        int marker = center + (int) (
                stereoPan * (barWidth / 2F - 3F)
        );

        gui.fill(
                marker - 3, y - 1,
                marker + 3, y + 9,
                0xFF77DDAA
        );

        draw(gui, "L", x, y, -1);
        draw(gui, "R", barX + barWidth + 4, y, -1);
    }

    private static void finishFlight() {

        if (flying && DragonWindConfig.LOGGING.get()) {

            LOGGER.info(
                    "[DragonWindStereo] END ticks={} peakLeft={} peakRight={}",
                    flightTick,
                    format(peakLeft),
                    format(peakRight)
            );
        }

        flying = false;
        previousDragonId = -1;
        flightTick = 0;

        stereoPan = 0F;
        peakLeft = 0F;
        peakRight = 0F;

        previousVelocity = Vec3.ZERO;
    }

    private static void draw(
            GuiGraphics gui,
            String text,
            int x,
            int y,
            int color
    ) {

        gui.drawString(
                Minecraft.getInstance().font,
                text,
                x,
                y,
                color,
                false
        );
    }

    private static String format(double value) {

        return String.format(
                Locale.ROOT,
                "%.3f",
                value
        );
    }
}
