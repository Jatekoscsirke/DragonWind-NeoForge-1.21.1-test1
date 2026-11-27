
package com.dragonwind;

import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;

public class DirectionalGustSound
        extends AbstractTickableSoundInstance {

    private static final float MAX_PAN = 0.90F;
    private static final float FOLLOW_SPEED = 0.18F;

    private final float randomDirection;

    private float pan;

    public DirectionalGustSound(float volume, float pitch) {

        super(
                SoundEvent.createVariableRangeEvent(
                        ResourceLocation.fromNamespaceAndPath("dragonwind", "gust")
                ),
                SoundSource.AMBIENT,
                SoundInstance.createUnseededRandom()
        );

        this.volume = volume;
        this.pitch = pitch;

        this.looping = false;
        this.delay = 0;
        this.relative = true;

        this.attenuation =
                SoundInstance.Attenuation.NONE;

        this.randomDirection =
                (this.random.nextFloat() - 0.5F) * 0.70F;

        this.pan = calculateTarget();

        updatePosition();
    }

    private float calculateTarget() {

        if (!DragonWindConfig.STEREO.get()) return 0F;
        float airflow = StereoController.getPan();

        float directionWeight =
                Mth.clamp(Math.abs(airflow) / 0.25F, 0F, 1F);

        return Mth.clamp(
                Mth.lerp(
                        directionWeight,
                        randomDirection,
                        airflow * 1.15F
                ),
                -MAX_PAN,
                MAX_PAN
        );
    }

    @Override
    public void tick() {

        pan = Mth.lerp(
                FOLLOW_SPEED,
                pan,
                calculateTarget()
        );

        updatePosition();
    }

    private void updatePosition() {

        this.x = pan;
        this.y = 0.0;

        this.z = -Math.sqrt(
                Math.max(0.0, 1.0 - pan * pan)
        );
    }
}
