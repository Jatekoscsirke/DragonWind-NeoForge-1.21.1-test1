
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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

import java.util.ArrayList;
import java.util.List;

@EventBusSubscriber(
        modid = "dragonwind",
        value = Dist.CLIENT,
        bus = EventBusSubscriber.Bus.GAME
)
public class WindController {

    private static final Logger LOGGER =
            LogUtils.getLogger();



    private static final String[] LAYERS = {
            "gentle", "cruise", "highspeed",
            "extreme", "dive"
    };

    public static final float[] volumes = new float[5];

    public static final float[] pitches = {
            1.0F, 1.0F, 1.0F, 1.0F, 1.0F
    };

    private static final WindSound[] sounds =
            new WindSound[5];

    private static final RandomSource RANDOM =
            RandomSource.create();

    private static final List<SoundInstance> activeEffects =
            new ArrayList<>();

    // ==============================
    // VOLUME SETTINGS
    // ==============================




    // Turning gusts are 25% louder.
    private static final float TURN_GUST_MULTIPLIER = 1.25F;


    // Independent braking volumes.


    // ==============================
    // TAKEOFF AND LANDING
    // ==============================

    private static final int TAKEOFF_TICKS = 60;

    // Keep the original takeoff effect exclusion period.
    private static final int TAKEOFF_EFFECT_TICKS = 30;

    private static final float LANDING_FADE = 0.90F;

    // ==============================
    // ADAPTIVE BRAKING
    // ==============================

    private static final float BRAKE_MIN_SPEED = 2.0F;

    private static final float MEDIUM_BRAKE_SPEED = 14.0F;
    private static final float HEAVY_BRAKE_SPEED = 23.0F;

    private static final float GENTLE_BRAKE_LOSS = 1.5F;
    private static final float MEDIUM_BRAKE_LOSS = 3.0F;
    private static final float HEAVY_BRAKE_LOSS = 3.0F;

    // ==============================
    // DIVE RECOVERY
    // ==============================

    private static final float PULLOUT_MIN_DESCENT = 18.0F;
    private static final float PULLOUT_DESCENT_LOSS = 10.0F;
    private static final float PULLOUT_MIN_SPEED = 23.0F;

    private static final int MIN_DIVE_TICKS = 12;
    private static final int DIVE_MEMORY_TICKS = 16;

    // ==============================
    // VELOCITY HISTORY
    // ==============================

    private static final int HISTORY_SIZE = 8;

    private static final float[] speedHistory =
            new float[HISTORY_SIZE];

    private static int historyIndex = 0;

    private static final float[] FADE_IN = {
            0.14F, 0.18F, 0.32F, 0.45F, 0.55F
    };

    private static final float[] FADE_OUT = {
            0.18F, 0.25F, 0.32F, 0.40F, 0.55F
    };

    private static float smoothedSpeed = 0.0F;
    private static float smoothedDescent = 0.0F;
    private static float smoothedTurnRate = 0.0F;
    private static float smoothedAcceleration = 0.0F;

    private static float previousSpeed = 0.0F;
    private static float previousDescent = 0.0F;

    private static Vec3 previousVelocity = Vec3.ZERO;

    private static int gustCooldown = 0;
    private static int whooshCooldown = 0;
    private static int brakeCooldown = 0;
    private static int pulloutCooldown = 0;

    private static int priorityTicks = 0;
    private static int duckTicks = 0;
    private static int turbulenceTimer = 60;

    private static int previousDragonId = -1;
    private static int flightTicks = 0;

    private static boolean wasFlying = false;
    private static boolean takeoffWhooshPlayed = false;

    private static int sustainedDiveTicks = 0;
    private static int diveMemory = 0;

    private static float peakDiveDescent = 0.0F;

    private static boolean diveArmed = false;

    @SubscribeEvent
    public static void onClientTick(
            ClientTickEvent.Post event
    ) {

        Minecraft mc = Minecraft.getInstance();

        if (mc.player == null || mc.level == null) {
            reset(mc);
            return;
        }

        if (mc.isPaused()) return;

        boolean flying = false;
        boolean sameFlight = false;

        float speed = 0.0F;
        float descent = 0.0F;
        float acceleration = 0.0F;
        float turnRate = 0.0F;

        Vec3 velocity = Vec3.ZERO;

        Entity vehicle = mc.player.getVehicle();

        if (vehicle instanceof DragonBase dragon) {

            if (dragon.isFlying() && !dragon.bodyOnGround()) {

                flying = true;
                velocity = dragon.getDeltaMovement();

                speed = (float) velocity.length() * 20.0F;

                descent = Math.max(
                        0.0F,
                        (float) -velocity.y * 20.0F
                );

                sameFlight = wasFlying &&
                        previousDragonId == dragon.getId();

                if (sameFlight) {

                    acceleration =
                            (speed - previousSpeed) * 20.0F;

                    if (speed > 8.0F &&
                            previousSpeed > 8.0F) {

                        double dot = velocity.normalize()
                                .dot(previousVelocity.normalize());

                        dot = Mth.clamp(dot, -1.0, 1.0);

                        turnRate = (float) Math.toDegrees(
                                Math.acos(dot)
                        ) * 20.0F;
                    }

                } else {

                    flightTicks = 0;

                    smoothedSpeed = 0.0F;
                    smoothedDescent = 0.0F;
                    smoothedTurnRate = 0.0F;
                    smoothedAcceleration = 0.0F;

                    takeoffWhooshPlayed = false;

                    clearHistory(speed);
                    resetDive();
                }

                previousDragonId = dragon.getId();
            }
        }

        // ==============================
        // LANDING AND DISMOUNTING
        // ==============================

        if (!flying && wasFlying) {

            stopEffects(mc);

            duckTicks = 0;
            priorityTicks = 0;

            resetDive();

            if (DragonWindConfig.LOGGING.get()) {
                LOGGER.info(
                        "[DragonWind] Landing/dismount: stopping effects"
                );
            }
        }

        // ==============================
        // COOLDOWNS
        // ==============================

        if (gustCooldown > 0) gustCooldown--;
        if (whooshCooldown > 0) whooshCooldown--;
        if (brakeCooldown > 0) brakeCooldown--;
        if (pulloutCooldown > 0) pulloutCooldown--;

        if (priorityTicks > 0) priorityTicks--;
        if (duckTicks > 0) duckTicks--;

        activeEffects.removeIf(
                sound -> !mc.getSoundManager().isActive(sound)
        );

        // ==============================
        // MOVEMENT SMOOTHING
        // ==============================

        if (flying) {

            flightTicks = Math.min(
                    flightTicks + 1, 100000
            );

            float speedResponse = speed < smoothedSpeed
                    ? 0.55F : 0.25F;

            smoothedSpeed = Mth.lerp(
                    speedResponse, smoothedSpeed, speed
            );

            float descentResponse =
                    descent < smoothedDescent
                            ? 0.75F : 0.45F;

            smoothedDescent = Mth.lerp(
                    descentResponse,
                    smoothedDescent,
                    descent
            );

            smoothedTurnRate = Mth.lerp(
                    0.25F, smoothedTurnRate, turnRate
            );

            smoothedAcceleration = Mth.lerp(
                    0.45F,
                    smoothedAcceleration,
                    acceleration
            );

        } else {

            smoothedSpeed = 0.0F;
            smoothedDescent = 0.0F;
            smoothedTurnRate = 0.0F;
            smoothedAcceleration = 0.0F;
        }

        // ==============================
        // VELOCITY HISTORY
        // ==============================

        float recentPeakSpeed = speed;

        if (flying && sameFlight) {

            for (int i = 0; i < HISTORY_SIZE; i++) {

                recentPeakSpeed = Math.max(
                        recentPeakSpeed,
                        speedHistory[i]
                );
            }
        }

        float speedLoss = recentPeakSpeed - speed;

        // ==============================
        // SMOOTH THREE-SECOND TAKEOFF
        // ==============================

        boolean takingOff = flying &&
                flightTicks < TAKEOFF_TICKS;

        boolean earlyTakeoff = flying &&
                flightTicks < TAKEOFF_EFFECT_TICKS;

        float takeoffProgress = smoothstep(
                ramp(flightTicks, 0.0F, TAKEOFF_TICKS)
        );

        float takeoffSpeedLimit = Mth.lerp(
                takeoffProgress, 2.0F, 40.0F
        );

        float s = takingOff
                ? Math.min(smoothedSpeed, takeoffSpeedLimit)
                : smoothedSpeed;

        // ==============================
        // SUSTAINED DIVE DETECTION
        // ==============================

        if (flying && !earlyTakeoff) {

            boolean validDive =
                    speed >= PULLOUT_MIN_SPEED &&
                            descent >= PULLOUT_MIN_DESCENT &&
                            descent >= speed * 0.50F;

            if (validDive) {

                sustainedDiveTicks = Math.min(
                        sustainedDiveTicks + 1, 100000
                );

                peakDiveDescent = Math.max(
                        peakDiveDescent, descent
                );

                if (sustainedDiveTicks >= MIN_DIVE_TICKS) {

                    if (!diveArmed && DragonWindConfig.LOGGING.get()) {
                        LOGGER.info(
                                "[DragonWind] Dive armed: speed={}, descent={}",
                                speed, descent
                        );
                    }

                    diveArmed = true;
                    diveMemory = DIVE_MEMORY_TICKS;
                }

            } else {

                sustainedDiveTicks = 0;

                if (diveMemory > 0) {
                    diveMemory--;
                }

                if (diveMemory == 0) {
                    resetDive();
                }
            }

        } else {

            resetDive();
        }

        // ==============================
        // FLIGHT SOUND EFFECTS
        // ==============================

        if (flying && sameFlight) {

            // TAKEOFF WHOOSH

            if (earlyTakeoff &&
                    flightTicks >= 12 &&
                    speed > 18.0F &&
                    !takeoffWhooshPlayed &&
                    priorityTicks == 0) {

                playEffect(
                        mc,
                        "whoosh",
                        DragonWindConfig.volume(DragonWindConfig.WHOOSH_VOLUME) * 0.85F,
                        0.95F
                );

                takeoffWhooshPlayed = true;

                whooshCooldown = 60;
                priorityTicks = 30;
                duckTicks = 20;
            }

            if (!earlyTakeoff) {

                // DIVE RECOVERY

                float descentLoss =
                        peakDiveDescent - descent;

                boolean pullingOut =
                        diveArmed &&
                                diveMemory > 0 &&
                                speed >= PULLOUT_MIN_SPEED &&
                                descentLoss >= PULLOUT_DESCENT_LOSS &&
                                descent <= peakDiveDescent * 0.50F;

                float requiredBrakeLoss;

                if (recentPeakSpeed >= HEAVY_BRAKE_SPEED) {

                    requiredBrakeLoss = HEAVY_BRAKE_LOSS;

                } else if (
                        recentPeakSpeed >= MEDIUM_BRAKE_SPEED
                ) {

                    requiredBrakeLoss = MEDIUM_BRAKE_LOSS;

                } else {

                    requiredBrakeLoss = GENTLE_BRAKE_LOSS;
                }

                boolean braking =
                        recentPeakSpeed >= BRAKE_MIN_SPEED &&
                                speedLoss >= requiredBrakeLoss &&
                                brakeCooldown == 0;

                if (pullingOut && pulloutCooldown == 0) {

                    float intensity = ramp(
                            peakDiveDescent,
                            18.0F,
                            35.0F
                    );

                    playEffect(
                            mc,
                            "pullout",
                            DragonWindConfig.volume(DragonWindConfig.PULLOUT_VOLUME) *
                                    (0.75F + intensity * 0.25F),
                            1.0F
                    );

                    pulloutCooldown = 80;

                    brakeCooldown = Math.max(
                            brakeCooldown, 20
                    );

                    if (DragonWindConfig.LOGGING.get()) {
                        LOGGER.info(
                                "[DragonWind] PULLOUT: speed={}, peakDescent={}, descentLoss={}",
                                speed,
                                peakDiveDescent,
                                descentLoss
                        );
                    }

                    resetDive();
                    clearHistory(speed);

                    // ADAPTIVE BRAKING

                } else if (braking) {

                    playAdaptiveBrake(
                            mc,
                            recentPeakSpeed,
                            speedLoss
                    );

                    clearHistory(speed);

                    // ACCELERATION WHOOSH

                } else if (
                        priorityTicks == 0 &&
                                whooshCooldown == 0 &&
                                (
                                        (smoothedAcceleration > 6.0F &&
                                                speed > 14.0F)
                                                ||
                                                (descent > 10.0F &&
                                                        previousDescent <= 10.0F)
                                )
                ) {

                    playEffect(
                            mc,
                            "whoosh",
                            DragonWindConfig.volume(DragonWindConfig.WHOOSH_VOLUME),
                            randomPitch()
                    );

                    whooshCooldown = 60;
                    priorityTicks = 30;
                    gustCooldown = 30;
                    duckTicks = 20;

                    if (DragonWindConfig.LOGGING.get()) {
                        LOGGER.info(
                                "[DragonWind] ACCELERATION WHOOSH"
                        );
                    }
                }
            }
        }

        // ==============================
        // CONTINUOUS WIND MIXING
        // ==============================

        float gentle = ramp(s, 2.0F, 12.0F)
                * (1.0F - ramp(s, 14.0F, 22.0F))
                * DragonWindConfig.volume(DragonWindConfig.GENTLE_VOLUME);

        float cruise = ramp(s, 12.0F, 20.0F)
                * (1.0F - ramp(s, 23.0F, 35.0F) * 0.85F)
                * DragonWindConfig.volume(DragonWindConfig.CRUISE_VOLUME);

        float highspeed = ramp(s, 19.0F, 27.0F)
                * (1.0F - ramp(s, 30.0F, 38.0F) * 0.6F)
                * DragonWindConfig.volume(DragonWindConfig.HIGH_VOLUME);

        float extreme = ramp(s, 25.0F, 35.0F)
                * DragonWindConfig.volume(DragonWindConfig.EXTREME_VOLUME);

        float dive = ramp(smoothedDescent, 5.0F, 30.0F)
                * ramp(s, 10.0F, 20.0F)
                * DragonWindConfig.volume(DragonWindConfig.DIVE_VOLUME);

        if (takingOff) {
            dive *= takeoffProgress;
        }

        cruise *= 1.0F - dive * 0.65F;
        highspeed *= 1.0F - dive * 0.35F;
        extreme *= 1.0F - dive * 0.25F;

        float[] targets = {
                gentle, cruise, highspeed, extreme, dive
        };

        // Only acceleration and takeoff use ducking.

        float duckMultiplier = 1.0F;

        if (duckTicks > 0) {

            duckMultiplier = 1.0F -
                    0.50F * ramp(duckTicks, 0.0F, 10.0F);
        }

        float total = 0.0F;

        for (float target : targets) {
            total += target;
        }

        float mixScale = total > 1.4F
                ? 1.4F / total
                : 1.0F;

        for (int i = 0; i < LAYERS.length; i++) {

            float target = flying && DragonWindConfig.CONTINUOUS.get()
                    ? targets[i] * DragonWindConfig.volume(DragonWindConfig.MASTER_VOLUME)
                    * mixScale * duckMultiplier
                    : 0.0F;

            float fade;

            if (!flying) {

                fade = LANDING_FADE;

            } else {

                fade = target > volumes[i]
                        ? FADE_IN[i]
                        : FADE_OUT[i];

                if (duckTicks > 0 && target < volumes[i]) {
                    fade = Math.max(fade, 0.50F);
                }
            }

            volumes[i] = Mth.lerp(
                    fade, volumes[i], target
            );

            if (volumes[i] < 0.005F) {
                volumes[i] = 0.0F;
            }

            float targetPitch =
                    0.85F + ramp(s, 2.0F, 36.0F) * 0.30F;

            pitches[i] = Mth.lerp(
                    0.12F, pitches[i], targetPitch
            );

            if (volumes[i] > 0.001F) {

                if (sounds[i] == null ||
                        sounds[i].isStopped() ||
                        !mc.getSoundManager().isActive(sounds[i])) {

                    sounds[i] = new WindSound(
                            LAYERS[i], i
                    );

                    mc.getSoundManager().play(sounds[i]);
                }
            }
        }

        // ==============================
        // LOUDER SHARP-TURN GUSTS
        // ==============================

        if (flying && !earlyTakeoff) {

            if (speed > 8.0F &&
                    smoothedTurnRate > 20.0F &&
                    gustCooldown == 0 &&
                    priorityTicks == 0) {

                float turnIntensity = ramp(
                        smoothedTurnRate, 20.0F, 100.0F
                );

                float speedIntensity = ramp(
                        speed, 8.0F, 30.0F
                );

                float gustStrength =
                        0.20F +
                                turnIntensity * 0.45F +
                                speedIntensity * 0.35F;

                playEffect(
                        mc,
                        "gust",
                        gustStrength * DragonWindConfig.volume(DragonWindConfig.GUST_VOLUME)
                                * TURN_GUST_MULTIPLIER,
                        randomPitch()
                );

                gustCooldown = 30;
                turbulenceTimer = 40;
            }

            // ==============================
            // RANDOM TURBULENCE
            // Unchanged volume and frequency.
            // ==============================

            if (speed > 12.0F) {

                turbulenceTimer--;

                if (turbulenceTimer <= 0 &&
                        gustCooldown == 0 &&
                        priorityTicks == 0) {

                    float intensity = Math.max(
                            ramp(speed, 12.0F, 35.0F),
                            ramp(descent, 5.0F, 30.0F)
                    );

                    playEffect(
                            mc,
                            "gust",
                            (0.15F + intensity * 0.65F)
                                    * DragonWindConfig.volume(DragonWindConfig.GUST_VOLUME),
                            randomPitch()
                    );

                    gustCooldown = 30;

                    turbulenceTimer =
                            35 + RANDOM.nextInt(45)
                                    + (int) ((1.0F - intensity) * 100);
                }
            }

        } else {

            turbulenceTimer = 60;
        }

        // ==============================
        // UPDATE HISTORY
        // ==============================

        if (flying) {

            speedHistory[historyIndex] = speed;

            historyIndex =
                    (historyIndex + 1) % HISTORY_SIZE;

        } else {

            flightTicks = 0;
            previousDragonId = -1;
            takeoffWhooshPlayed = false;

            clearHistory(0.0F);
            resetDive();
        }

        previousSpeed = speed;
        previousDescent = descent;
        previousVelocity = velocity;

        wasFlying = flying;
    }

    // ==============================
    // ADAPTIVE BRAKE SOUND SELECTION
    // ==============================

    private static void playAdaptiveBrake(
            Minecraft mc,
            float startingSpeed,
            float speedLoss
    ) {

        String soundName;
        float baseVolume;
        float minimumSpeed;
        float maximumSpeed;
        float minimumLoss;
        float maximumLoss;
        int cooldown;

        if (startingSpeed >= HEAVY_BRAKE_SPEED) {

            soundName = "brake_heavy";
            baseVolume = DragonWindConfig.volume(DragonWindConfig.HEAVY_BRAKE_VOLUME);

            minimumSpeed = 23.0F;
            maximumSpeed = 36.0F;

            minimumLoss = HEAVY_BRAKE_LOSS;
            maximumLoss = 16.0F;

            cooldown = 65;

        } else if (
                startingSpeed >= MEDIUM_BRAKE_SPEED
        ) {

            soundName = "brake_medium";
            baseVolume = DragonWindConfig.volume(DragonWindConfig.MEDIUM_BRAKE_VOLUME);

            minimumSpeed = 14.0F;
            maximumSpeed = 23.0F;

            minimumLoss = MEDIUM_BRAKE_LOSS;
            maximumLoss = 10.0F;

            cooldown = 34;

        } else {

            soundName = "brake_gentle";
            baseVolume = DragonWindConfig.volume(DragonWindConfig.GENTLE_BRAKE_VOLUME);

            minimumSpeed = 6.0F;
            maximumSpeed = 14.0F;

            minimumLoss = GENTLE_BRAKE_LOSS;
            maximumLoss = 7.0F;

            cooldown = 25;
        }

        float speedIntensity = ramp(
                startingSpeed,
                minimumSpeed,
                maximumSpeed
        );

        float lossIntensity = ramp(
                speedLoss,
                minimumLoss,
                maximumLoss
        );

        float intensity =
                speedIntensity * 0.40F +
                        lossIntensity * 0.60F;

        float finalVolume =
                baseVolume * (0.55F + intensity * 0.45F);

        playEffect(
                mc,
                soundName,
                finalVolume,
                1.0F
        );

        brakeCooldown = cooldown;

        if (DragonWindConfig.LOGGING.get()) {

            LOGGER.info(
                    "[DragonWind] BRAKE: type={}, startingSpeed={}, speedLoss={}, volume={}",
                    soundName,
                    startingSpeed,
                    speedLoss,
                    finalVolume
            );
        }
    }

    private static void resetDive() {

        sustainedDiveTicks = 0;
        diveMemory = 0;
        peakDiveDescent = 0.0F;
        diveArmed = false;
    }

    private static void clearHistory(float speed) {

        for (int i = 0; i < HISTORY_SIZE; i++) {
            speedHistory[i] = speed;
        }

        historyIndex = 0;
    }

    private static float ramp(
            float value, float start, float end
    ) {

        return Mth.clamp(
                (value - start) / (end - start),
                0.0F,
                1.0F
        );
    }

    private static float smoothstep(float value) {

        return value * value *
                (3.0F - 2.0F * value);
    }

    private static float randomPitch() {

        return 0.85F + RANDOM.nextFloat() * 0.30F;
    }


    private static SoundInstance playEffect(
            Minecraft mc,
            String name,
            float volume,
            float pitch
    ) {

        if (!DragonWindConfig.effectEnabled(name)) return null;
        SoundInstance sound;

        if ("gust".equals(name)) {

            sound = new DirectionalGustSound(
                    volume * DragonWindConfig.volume(DragonWindConfig.MASTER_VOLUME),
                    pitch
            );

        } else {

            sound = new SimpleSoundInstance(
                    ResourceLocation.fromNamespaceAndPath(
                            "dragonwind", name
                    ),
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
        }

        mc.getSoundManager().play(sound);

        activeEffects.add(sound);

        return sound;
    }


    private static void stopEffects(Minecraft mc) {

        for (SoundInstance sound : activeEffects) {
            mc.getSoundManager().stop(sound);
        }

        activeEffects.clear();
    }

    private static void reset(Minecraft mc) {

        stopEffects(mc);

        for (int i = 0; i < sounds.length; i++) {

            if (sounds[i] != null) {

                mc.getSoundManager().stop(sounds[i]);
                sounds[i] = null;
            }

            volumes[i] = 0.0F;
            pitches[i] = 1.0F;
        }

        smoothedSpeed = 0.0F;
        smoothedDescent = 0.0F;
        smoothedTurnRate = 0.0F;
        smoothedAcceleration = 0.0F;

        previousSpeed = 0.0F;
        previousDescent = 0.0F;
        previousVelocity = Vec3.ZERO;

        previousDragonId = -1;

        wasFlying = false;
        takeoffWhooshPlayed = false;

        gustCooldown = 0;
        whooshCooldown = 0;
        brakeCooldown = 0;
        pulloutCooldown = 0;

        priorityTicks = 0;
        duckTicks = 0;
        flightTicks = 0;
        turbulenceTimer = 60;

        clearHistory(0.0F);
        resetDive();
    }
}
