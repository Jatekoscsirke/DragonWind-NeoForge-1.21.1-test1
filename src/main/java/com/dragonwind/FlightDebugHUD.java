
package com.dragonwind;

import net.magister.bookofdragons.entity.base.dragon.DragonBase;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.world.phys.Vec3;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.sound.PlaySoundEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@EventBusSubscriber(
        modid = "dragonwind",
        value = Dist.CLIENT,
        bus = EventBusSubscriber.Bus.GAME
)
public class FlightDebugHUD {

    // ==============================
    // SETTINGS
    // ==============================



    private static final int TOGGLE_KEY = GLFW.GLFW_KEY_F8;

    private static final int BACKGROUND = 0xCC101010;
    private static final int WHITE = 0xFFFFFFFF;
    private static final int GRAY = 0xFF888888;
    private static final int BLUE = 0xFF8ACBFF;
    private static final int GREEN = 0xFF77DDAA;
    private static final int ORANGE = 0xFFFFAA55;

    private static final String[] LAYERS = {
            "gentle",
            "cruise",
            "highspeed",
            "extreme",
            "dive"
    };

    // ==============================
    // FLIGHT DATA
    // ==============================

    private static float speed = 0;
    private static float horizontal = 0;
    private static float vertical = 0;
    private static float peakSpeed = 0;
    private static float peakDescent = 0;

    private static String flightState = "DISMOUNTED";

    private static boolean keyWasDown = false;
    private static boolean wasFlying = false;

    private static int previousDragonId = -1;
    private static int visibilityTicks = 0;

    // ==============================
    // SOUND TRACKING
    // ==============================

    private static final List<TrackedSound> trackedSounds =
            new ArrayList<>();

    private static final List<String> soundHistory =
            new ArrayList<>();

    private static class TrackedSound {

        final SoundInstance instance;
        final String eventName;

        String recording = "";
        float volume = 0;
        float pitch = 1;

        int age = 0;

        boolean active = false;
        boolean recorded = false;

        TrackedSound(SoundInstance instance) {

            this.instance = instance;
            this.eventName = instance.getLocation().getPath();
        }
    }

    // ==============================
    // CAPTURE SOUND EVENTS
    // ==============================

    @SubscribeEvent
    public static void onSoundPlayed(PlaySoundEvent event) {

        SoundInstance sound = event.getSound();

        if (sound == null) return;

        if (!sound.getLocation()
                .getNamespace().equals("dragonwind")) {
            return;
        }

        // Do not read volume, pitch or resolved
        // recording here. The sound may not
        // have been initialized yet.

        trackedSounds.add(new TrackedSound(sound));
    }

    // ==============================
    // CLIENT TICK
    // ==============================

    @SubscribeEvent
    public static void onClientTick(
            ClientTickEvent.Post event
    ) {

        Minecraft mc = Minecraft.getInstance();

        if (mc.player == null || mc.level == null) {

            trackedSounds.clear();
            soundHistory.clear();

            speed = 0;
            horizontal = 0;
            vertical = 0;
            peakSpeed = 0;
            peakDescent = 0;

            visibilityTicks = 0;
            previousDragonId = -1;
            wasFlying = false;

            return;
        }

        // F8 toggle.

        boolean keyDown = GLFW.glfwGetKey(
                mc.getWindow().getWindow(),
                TOGGLE_KEY
        ) == GLFW.GLFW_PRESS;

        if (keyDown && !keyWasDown && mc.screen == null) {
            DragonWindConfig.FLIGHT_HUD.set(!DragonWindConfig.FLIGHT_HUD.get());
            DragonWindConfig.SPEC.save();
        }

        keyWasDown = keyDown;

        if (mc.isPaused()) return;

        // Read actual dragon movement.

        if (mc.player.getVehicle() instanceof DragonBase dragon) {

            visibilityTicks = 100;

            Vec3 velocity = dragon.getDeltaMovement();

            speed = (float) velocity.length() * 20F;

            horizontal = (float) Math.sqrt(
                    velocity.x * velocity.x +
                            velocity.z * velocity.z
            ) * 20F;

            vertical = (float) velocity.y * 20F;

            boolean flying =
                    dragon.isFlying() &&
                            !dragon.bodyOnGround() &&
                            !dragon.isInWater();

            if (previousDragonId != dragon.getId()
                    || (flying && !wasFlying)) {

                peakSpeed = 0;
                peakDescent = 0;
            }

            if (flying) {

                peakSpeed = Math.max(peakSpeed, speed);

                peakDescent = Math.max(
                        peakDescent,
                        Math.max(0, -vertical)
                );
            }

            if (dragon.isInWater()) {
                flightState = "IN WATER";
            } else if (dragon.bodyOnGround()) {
                flightState = "GROUNDED";
            } else if (flying) {
                flightState = "FLYING";
            } else {
                flightState = "AIRBORNE";
            }

            previousDragonId = dragon.getId();
            wasFlying = flying;

        } else {

            speed = 0;
            horizontal = 0;
            vertical = 0;

            flightState = "DISMOUNTED";

            wasFlying = false;
            previousDragonId = -1;

            if (visibilityTicks > 0) {
                visibilityTicks--;
            }
        }

        updateSounds(mc);
    }

    // ==============================
    // UPDATE ACTIVE SOUNDS
    // ==============================

    private static void updateSounds(Minecraft mc) {

        for (int i = trackedSounds.size() - 1; i >= 0; i--) {

            TrackedSound sound = trackedSounds.get(i);

            sound.age++;

            sound.active = mc.getSoundManager()
                    .isActive(sound.instance);

            if (!sound.active) {

                // Allow time for newly submitted
                // sounds to initialize.

                if (sound.recorded || sound.age > 10) {
                    trackedSounds.remove(i);
                }

                continue;
            }

            // Only inspect initialized sounds.

            if (sound.instance.getSound() == null) {
                continue;
            }

            sound.volume = sound.instance.getVolume();
            sound.pitch = sound.instance.getPitch();

            sound.recording = sound.instance
                    .getSound()
                    .getLocation()
                    .getPath();

            if (!sound.recorded) {

                sound.recorded = true;

                if (!isContinuousLayer(sound.eventName)) {

                    soundHistory.add(
                            0,
                            sound.recording +
                                    " | " +
                                    format(sound.volume * 100) +
                                    "%"
                    );

                    while (soundHistory.size() > 5) {
                        soundHistory.remove(
                                soundHistory.size() - 1
                        );
                    }
                }
            }
        }
    }

    private static boolean isContinuousLayer(String name) {

        for (String layer : LAYERS) {
            if (layer.equals(name)) return true;
        }

        return false;
    }

    private static TrackedSound findLayer(String name) {

        for (TrackedSound sound : trackedSounds) {

            if (sound.active &&
                    sound.eventName.equals(name)) {

                return sound;
            }
        }

        return null;
    }

    // ==============================
    // HUD RENDERING
    // ==============================

    @SubscribeEvent
    public static void onRenderGui(RenderGuiEvent.Post event) {

        Minecraft mc = Minecraft.getInstance();

        if (!DragonWindConfig.FLIGHT_HUD.get()) return;
        if (visibilityTicks <= 0) return;
        if (mc.player == null) return;
        if (mc.options.hideGui) return;

        GuiGraphics gui = event.getGuiGraphics();

        gui.pose().pushPose();

        // HUD size. Reduce this if the panel
        // takes up too much screen space.

        gui.pose().scale(0.85F, 0.85F, 1F);

        int x = 8;
        int y = 8;
        int width = 270;

        List<TrackedSound> effects = new ArrayList<>();

        for (TrackedSound sound : trackedSounds) {

            if (sound.active &&
                    !isContinuousLayer(sound.eventName)) {

                effects.add(sound);
            }
        }

        int effectRows = Math.max(
                1,
                Math.min(effects.size(), 6)
        );

        int panelHeight =
                236 +
                        effectRows * 12 +
                        Math.max(1, soundHistory.size()) * 12;

        gui.fill(
                x,
                y,
                x + width,
                y + panelHeight,
                BACKGROUND
        );

        x += 8;
        y += 8;

        draw(gui, "DRAGON WIND | DEBUG", x, y, BLUE);

        y += 18;

        draw(gui, "Total speed:    " +
                format(speed) + " b/s", x, y, WHITE);

        y += 12;

        draw(gui, "Horizontal:     " +
                format(horizontal) + " b/s", x, y, WHITE);

        y += 12;

        draw(gui, "Vertical:       " +
                format(vertical) + " b/s", x, y, WHITE);

        y += 12;

        draw(gui, "Peak speed:     " +
                format(peakSpeed) + " b/s", x, y, WHITE);

        y += 12;

        draw(gui, "Peak descent:   " +
                format(peakDescent) + " b/s", x, y, WHITE);

        y += 12;

        draw(gui, "State: " + flightState, x, y, GREEN);

        y += 12;

        boolean crashRange = vertical <= -23F;

        draw(
                gui,
                crashRange
                        ? "Impact: CRASH RANGE"
                        : "Impact: NORMAL RANGE",
                x,
                y,
                crashRange ? ORANGE : GRAY
        );

        y += 16;

        divider(gui, x, y, width - 16);

        y += 8;

        // Continuous wind layers.

        draw(gui, "CONTINUOUS WIND", x, y, BLUE);

        y += 15;

        for (String layer : LAYERS) {

            TrackedSound sound = findLayer(layer);

            float volume = sound == null ? 0 : sound.volume;
            float pitch = sound == null ? 1 : sound.pitch;

            draw(
                    gui,
                    layer,
                    x,
                    y,
                    volume > 0 ? WHITE : GRAY
            );

            int barX = x + 65;
            int barWidth = 75;

            gui.fill(
                    barX,
                    y,
                    barX + barWidth,
                    y + 7,
                    0xFF333333
            );

            int filled = (int) (
                    Math.min(1F, Math.max(0F, volume))
                            * barWidth
            );

            if (filled > 0) {

                gui.fill(
                        barX,
                        y,
                        barX + filled,
                        y + 7,
                        GREEN
                );
            }

            draw(
                    gui,
                    format(volume * 100) + "%",
                    x + 148,
                    y,
                    WHITE
            );

            draw(
                    gui,
                    format(pitch) + "x",
                    x + 207,
                    y,
                    GRAY
            );

            y += 14;
        }

        divider(gui, x, y, width - 16);

        y += 8;

        // Currently playing effects.

        draw(gui, "ACTIVE SOUND EFFECTS", x, y, BLUE);

        y += 15;

        if (effects.isEmpty()) {

            draw(gui, "None", x, y, GRAY);

            y += 12;

        } else {

            int count = 0;

            for (TrackedSound sound : effects) {

                if (count >= 6) break;

                String name = sound.recording.isEmpty()
                        ? sound.eventName
                        : sound.recording;

                draw(
                        gui,
                        shorten(name, 26),
                        x,
                        y,
                        GREEN
                );

                draw(
                        gui,
                        format(sound.volume * 100) + "%",
                        x + 180,
                        y,
                        WHITE
                );

                draw(
                        gui,
                        format(sound.pitch) + "x",
                        x + 218,
                        y,
                        GRAY
                );

                y += 12;
                count++;
            }
        }

        divider(gui, x, y, width - 16);

        y += 8;

        // Recent sound history.

        draw(gui, "RECENT SOUND HISTORY", x, y, BLUE);

        y += 15;

        if (soundHistory.isEmpty()) {

            draw(gui, "No recent effects", x, y, GRAY);

            y += 12;

        } else {

            for (String entry : soundHistory) {

                draw(
                        gui,
                        shorten(entry, 42),
                        x,
                        y,
                        GRAY
                );

                y += 12;
            }
        }

        y += 5;

        draw(gui, "F8 - Toggle debug HUD", x, y, GRAY);

        gui.pose().popPose();
    }

    // ==============================
    // DRAWING HELPERS
    // ==============================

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

    private static void divider(
            GuiGraphics gui,
            int x,
            int y,
            int width
    ) {

        gui.fill(
                x,
                y,
                x + width,
                y + 1,
                0xFF444444
        );
    }

    private static String format(float value) {

        return String.format(
                Locale.ROOT,
                "%.2f",
                value
        );
    }

    private static String shorten(String text, int length) {

        if (text.length() <= length) {
            return text;
        }

        return text.substring(0, length - 3) + "...";
    }
}
