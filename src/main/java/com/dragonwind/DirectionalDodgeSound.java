package com.dragonwind;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
public final class DirectionalDodgeSound extends AbstractTickableSoundInstance {
 private final int side;
 private final float startSpin;
 private float angle, intensity=0.136F;
 private int age, tail=-1;
 public DirectionalDodgeSound(String name,int side,float startSpin){
  super(SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("dragonwind",name)),SoundSource.AMBIENT,SoundInstance.createUnseededRandom());
  this.side=side>=0?1:-1;this.startSpin=startSpin;
  relative=true;attenuation=SoundInstance.Attenuation.NONE;looping=false;delay=0;
  pitch=0.95F+random.nextFloat()*0.10F;
  updatePosition();updateVolume();
 }
 public void updateRoll(float spin,float share){
  angle=Mth.clamp(Math.abs(spin-startSpin),0F,360F);
  intensity=Mth.clamp(share,0F,1F);
 }
 public void finish(){angle=360F;tail=0;}
 @Override public void tick(){
  age++;if(tail>=0)tail++;
  if(age>30 || tail>8 || !DragonWindConfig.DODGE.get()){stop();return;}
  updatePosition();updateVolume();
 }
 private void updateVolume(){
  float envelope=tail>=0?0.35F*(1F-Mth.clamp(tail/8F,0F,1F)):0.35F+0.65F*intensity;
  volume=DragonWindConfig.volume(DragonWindConfig.MASTER_VOLUME)*DragonWindConfig.volume(DragonWindConfig.DODGE_VOLUME)*envelope;
 }
 private void updatePosition(){
  double radians=Math.toRadians(angle*side);
  double strength=DragonWindConfig.STEREO.get()?0.85:0.0;
  x=Math.sin(radians)*strength;y=Math.cos(radians)*strength;z=-Math.sqrt(1-strength*strength);
 }
}
