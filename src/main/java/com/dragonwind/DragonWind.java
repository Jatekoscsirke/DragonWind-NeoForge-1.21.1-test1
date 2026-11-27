package com.dragonwind;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
@Mod(value = "dragonwind", dist = Dist.CLIENT)
public class DragonWind {
    public DragonWind(ModContainer container) {
        container.registerConfig(ModConfig.Type.CLIENT, DragonWindConfig.SPEC);
        DragonWindConfigScreen.register(container);
    }
}
