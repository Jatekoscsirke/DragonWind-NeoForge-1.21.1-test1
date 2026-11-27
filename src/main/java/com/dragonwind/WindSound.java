
package com.dragonwind;

import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;

public class WindSound extends AbstractTickableSoundInstance {

    private final int layer;

    public WindSound(String name, int layer) {

        super(
                SoundEvent.createVariableRangeEvent(
                        ResourceLocation.fromNamespaceAndPath("dragonwind", name)
                ),
                SoundSource.AMBIENT,
                SoundInstance.createUnseededRandom()
        );

        this.layer = layer;

        this.looping = true;
        this.delay = 0;

        this.volume = 0.0F;
        this.pitch = 1.0F;

        this.relative = true;

        this.attenuation =
                SoundInstance.Attenuation.NONE;

        updateStereoPosition();
    }

    @Override
    public void tick() {

        this.volume = WindController.volumes[layer];
        this.pitch = WindController.pitches[layer];

        updateStereoPosition();

        if (this.volume <= 0.001F) {
            this.stop();
        }
    }

    private void updateStereoPosition() {

        float pan = StereoController.getPan();

        // Position relative to the audio listener.
        // Negative X = left.
        // Positive X = right.
        // Keep continuous wind centered without forward positioning.

        this.x = pan;
        this.y = 0.0;
        this.z = 0.0;
    }

    @Override
    public boolean canStartSilent() {
        return true;
    }
}
