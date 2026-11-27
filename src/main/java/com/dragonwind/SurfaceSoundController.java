
package com.dragonwind;

import com.mojang.logging.LogUtils;
import org.slf4j.Logger;
import net.magister.bookofdragons.entity.base.dragon.DragonBase;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

@EventBusSubscriber(
        modid = "dragonwind",
        value = Dist.CLIENT,
        bus = EventBusSubscriber.Bus.GAME
)
public class SurfaceSoundController {

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final RandomSource RANDOM = RandomSource.create();

    // ==============================
    // CONFIGURATION
    // ==============================






    private static final float CRASH_SPEED = 23.0F;

    private static final int HISTORY_SIZE = 10;
    private static final int IMPACT_COOLDOWN = 15;

    // ==============================
    // INTERNAL STATE
    // ==============================

    private static final float[] descentHistory =
            new float[HISTORY_SIZE];

    private static int historyIndex = 0;
    private static int previousDragonId = -1;
    private static int impactCooldown = 0;
    private static int recentFlightTicks = 0;

    private static boolean wasOnGround = false;
    private static boolean wasInWater = false;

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

        boolean onGround = dragon.bodyOnGround();
        boolean inWater = dragon.isInWater();

        boolean flying =
                dragon.isFlying() && !onGround && !inWater;

        float descent = Math.max(
                0.0F,
                (float) -dragon.getDeltaMovement().y * 20.0F
        );

        // Reset when switching dragons.

        if (previousDragonId != dragon.getId()) {

            reset();

            previousDragonId = dragon.getId();
            wasOnGround = onGround;
            wasInWater = inWater;

            if (flying) {
                recentFlightTicks = HISTORY_SIZE;
                recordDescent(descent);
            }

            return;
        }

        if (impactCooldown > 0) {
            impactCooldown--;
        }

        // Detect surface contact.

        boolean enteredWater =
                inWater && !wasInWater;

        boolean touchedGround =
                onGround && !wasOnGround;

        boolean recentFlight = recentFlightTicks > 0;

        if (recentFlight && impactCooldown == 0) {

            if (enteredWater) {

                playImpact(mc, true, getPeakDescent());

                impactCooldown = IMPACT_COOLDOWN;
                recentFlightTicks = 0;
                clearHistory();

            } else if (touchedGround) {

                playImpact(mc, false, getPeakDescent());

                impactCooldown = IMPACT_COOLDOWN;
                recentFlightTicks = 0;
                clearHistory();
            }
        }

        // Store recent airborne descent speeds.

        if (flying) {

            recentFlightTicks = HISTORY_SIZE;
            recordDescent(descent);

        } else {

            if (recentFlightTicks > 0) {
                recentFlightTicks--;
            }

            recordDescent(0.0F);

            if (recentFlightTicks == 0) {
                clearHistory();
            }
        }

        wasOnGround = onGround;
        wasInWater = inWater;
    }

    // ==============================
    // IMPACT SOUND SELECTION
    // ==============================

    private static void playImpact(
            Minecraft mc,
            boolean water,
            float impactSpeed
    ) {

        boolean crash = impactSpeed >= CRASH_SPEED;

        String soundName;
        float volume;
        float pitch;

        float intensity = Mth.clamp(
                impactSpeed / CRASH_SPEED,
                0.0F,
                1.0F
        );

        if (crash) {

            soundName = water
                    ? "water_crash"
                    : "ground_crash";

            volume = water
                    ? DragonWindConfig.volume(DragonWindConfig.WATER_CRASH_VOLUME)
                    : DragonWindConfig.volume(DragonWindConfig.GROUND_CRASH_VOLUME);

            pitch = 0.90F + RANDOM.nextFloat() * 0.10F;

        } else {

            soundName = water
                    ? "water_impact"
                    : "ground_landing";

            float baseVolume = water
                    ? DragonWindConfig.volume(DragonWindConfig.WATER_VOLUME)
                    : DragonWindConfig.volume(DragonWindConfig.GROUND_VOLUME);

            volume = baseVolume *
                    (0.35F + intensity * 0.65F);

            pitch = 1.10F - intensity * 0.20F;

            pitch += (RANDOM.nextFloat() - 0.5F) * 0.10F;
        }

        if (!(crash ? DragonWindConfig.CRASH.get() : DragonWindConfig.LANDING.get())) return;

        SimpleSoundInstance sound = new SimpleSoundInstance(
                ResourceLocation.fromNamespaceAndPath("dragonwind", soundName),
                SoundSource.AMBIENT,
                volume * DragonWindConfig.volume(DragonWindConfig.MASTER_VOLUME),
                pitch,
                SoundInstance.createUnseededRandom(),
                false,
                0,
                SoundInstance.Attenuation.NONE,
                0.0,
                0.0,
                0.0,
                true
        );

        mc.getSoundManager().play(sound);

        if (DragonWindConfig.LOGGING.get()) {
            LOGGER.info(
                    "[DragonWind] IMPACT: type={}, speed={}, volume={}, pitch={}",
                    soundName,
                    impactSpeed,
                    volume * DragonWindConfig.volume(DragonWindConfig.MASTER_VOLUME),
                    pitch
            );
        }
    }

    // ==============================
    // VELOCITY HISTORY
    // ==============================

    private static void recordDescent(float descent) {

        descentHistory[historyIndex] = descent;

        historyIndex =
                (historyIndex + 1) % HISTORY_SIZE;
    }

    private static float getPeakDescent() {

        float peak = 0.0F;

        for (float descent : descentHistory) {
            peak = Math.max(peak, descent);
        }

        return peak;
    }

    private static void clearHistory() {

        for (int i = 0; i < HISTORY_SIZE; i++) {
            descentHistory[i] = 0.0F;
        }

        historyIndex = 0;
    }

    private static void reset() {

        previousDragonId = -1;
        impactCooldown = 0;
        recentFlightTicks = 0;

        wasOnGround = false;
        wasInWater = false;

        clearHistory();
    }
}
