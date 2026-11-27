package com.dragonwind;
import net.neoforged.neoforge.common.ModConfigSpec;
public final class DragonWindConfig {
 private static final ModConfigSpec.Builder B = new ModConfigSpec.Builder();
 public static final ModConfigSpec.DoubleValue MASTER_VOLUME = B.defineInRange("master_volume", 0.85, 0.0, 1.0);
 public static final ModConfigSpec.DoubleValue GENTLE_VOLUME = B.defineInRange("gentle_volume", 0.3, 0.0, 1.0);
 public static final ModConfigSpec.DoubleValue CRUISE_VOLUME = B.defineInRange("cruise_volume", 0.75, 0.0, 1.0);
 public static final ModConfigSpec.DoubleValue HIGH_VOLUME = B.defineInRange("high_volume", 0.85, 0.0, 1.0);
 public static final ModConfigSpec.DoubleValue EXTREME_VOLUME = B.defineInRange("extreme_volume", 0.2, 0.0, 1.0);
 public static final ModConfigSpec.DoubleValue DIVE_VOLUME = B.defineInRange("dive_volume", 1.0, 0.0, 1.0);
 public static final ModConfigSpec.DoubleValue GUST_VOLUME = B.defineInRange("gust_volume", 0.65, 0.0, 1.0);
 public static final ModConfigSpec.DoubleValue WHOOSH_VOLUME = B.defineInRange("whoosh_volume", 1.0, 0.0, 1.0);
 public static final ModConfigSpec.DoubleValue GENTLE_BRAKE_VOLUME = B.defineInRange("gentle_brake_volume", 0.4, 0.0, 1.0);
 public static final ModConfigSpec.DoubleValue MEDIUM_BRAKE_VOLUME = B.defineInRange("medium_brake_volume", 0.48, 0.0, 1.0);
 public static final ModConfigSpec.DoubleValue HEAVY_BRAKE_VOLUME = B.defineInRange("heavy_brake_volume", 0.55, 0.0, 1.0);
 public static final ModConfigSpec.DoubleValue PULLOUT_VOLUME = B.defineInRange("pullout_volume", 0.5, 0.0, 1.0);
 public static final ModConfigSpec.DoubleValue GROUND_VOLUME = B.defineInRange("ground_volume", 0.85, 0.0, 1.0);
 public static final ModConfigSpec.DoubleValue WATER_VOLUME = B.defineInRange("water_volume", 0.9, 0.0, 1.0);
 public static final ModConfigSpec.DoubleValue GROUND_CRASH_VOLUME = B.defineInRange("ground_crash_volume", 1.0, 0.0, 1.0);
 public static final ModConfigSpec.DoubleValue WATER_CRASH_VOLUME = B.defineInRange("water_crash_volume", 1.0, 0.0, 1.0);
 public static final ModConfigSpec.DoubleValue STRENGTH = B.defineInRange("stereo_strength", 2.2, 0.0, 4.0);
 public static final ModConfigSpec.BooleanValue STEREO = B.define("stereo", true);
 public static final ModConfigSpec.BooleanValue CONTINUOUS = B.define("continuous", true);
 public static final ModConfigSpec.BooleanValue GUST = B.define("gust", true);
 public static final ModConfigSpec.BooleanValue WHOOSH = B.define("whoosh", true);
 public static final ModConfigSpec.BooleanValue BRAKE = B.define("brake", true);
 public static final ModConfigSpec.BooleanValue PULLOUT = B.define("pullout", true);
 public static final ModConfigSpec.BooleanValue LANDING = B.define("landing", true);
 public static final ModConfigSpec.BooleanValue CRASH = B.define("crash", true);
 public static final ModConfigSpec.BooleanValue FLIGHT_HUD = B.define("flight_hud", false);
 public static final ModConfigSpec.BooleanValue STEREO_HUD = B.define("stereo_hud", false);
 public static final ModConfigSpec.BooleanValue LOGGING = B.define("logging", false);
 public static final ModConfigSpec.DoubleValue DODGE_VOLUME = B.defineInRange("dodge_volume", 0.375, 0.0, 1.0);
 public static final ModConfigSpec.BooleanValue DODGE = B.define("dodge", true);
 public static final ModConfigSpec SPEC = B.build();
 public static float volume(ModConfigSpec.DoubleValue v) { return v.get().floatValue(); }
 public static boolean effectEnabled(String name) {
  return switch(name) {
   case "gust" -> GUST.get(); case "whoosh" -> WHOOSH.get(); case "pullout" -> PULLOUT.get();
   case "brake_gentle", "brake_medium", "brake_heavy" -> BRAKE.get(); default -> true;
  };
 }
}
