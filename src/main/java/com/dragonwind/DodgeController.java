package com.dragonwind;
import net.magister.bookofdragons.entity.base.dragon.DragonBase;
import net.magister.liberanimalium.chassis.component.RollComponent;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
@EventBusSubscriber(modid="dragonwind", value=Dist.CLIENT, bus=EventBusSubscriber.Bus.GAME)
public final class DodgeController {
 private static boolean wasDodging;
 private static int dragonId=-1;
 private static DirectionalDodgeSound active;
 @SubscribeEvent public static void onClientTick(ClientTickEvent.Post event) {
  Minecraft mc=Minecraft.getInstance();
  if(mc.player==null || mc.level==null){reset();return;}
  if(mc.isPaused())return;
  if(!(mc.player.getVehicle() instanceof DragonBase dragon) || !dragon.isFlying() || dragon.bodyOnGround()){reset();return;}
  if(dragonId!=dragon.getId()){reset();dragonId=dragon.getId();}
  RollComponent roll=dragon.componentRegistry.get(RollComponent.class);
  if(roll==null){reset();return;}
  boolean dodging=roll.dodging();
  if(!DragonWindConfig.DODGE.get())stopSound();
  if(dodging && !wasDodging && DragonWindConfig.DODGE.get()){
   stopSound();
   Vec3 v=dragon.getDeltaMovement();
   double speed=v.length()*20.0;
   double dive=Math.toDegrees(Math.atan2(-v.y,Math.hypot(v.x,v.z)));
   String name = dive >= 30 ? "dodge_dive"
           : speed < 20 ? "dodge_low"
           : speed < 35 ? "dodge_medium"
           : "dodge_high";
   active=new DirectionalDodgeSound(name,roll.dodgeSide(),roll.spinDegrees());
   mc.getSoundManager().play(active);
   if(DragonWindConfig.LOGGING.get())com.mojang.logging.LogUtils.getLogger().info("[DragonWindDodge] {} speed={} dive={} side={}",name,speed,dive,roll.dodgeSide());
  }
  if(active!=null && dodging)active.updateRoll(roll.spinDegrees(),roll.dodgeSpeedShare());
  if(active!=null && !dodging && wasDodging)active.finish();
  wasDodging=dodging;
 }
 private static void stopSound(){if(active!=null){Minecraft.getInstance().getSoundManager().stop(active);active=null;}}
 private static void reset(){stopSound();wasDodging=false;dragonId=-1;}
}
