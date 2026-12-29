package ru.worldreforged;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(WorldReforged.MOD_ID)
public class WorldReforged {
    public static final String MOD_ID = "worldreforged";

    public WorldReforged() {
        ModFeatures.FEATURES.register(FMLJavaModLoadingContext.get().getModEventBus());
        MinecraftForge.EVENT_BUS.register(new ConvertCommand());
    }
}
