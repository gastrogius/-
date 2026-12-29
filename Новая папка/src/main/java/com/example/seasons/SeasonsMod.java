package com.example.seasons;

import com.example.seasons.heat.ModContent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(SeasonsMod.ID)
public class SeasonsMod {
    public static final String ID = "seasons";

    public SeasonsMod() {
        Network.register();
        ModContent.register(FMLJavaModLoadingContext.get().getModEventBus());
    }
}
