package ru.worldreforged;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public final class ModFeatures {
    public static final DeferredRegister<Feature<?>> FEATURES =
            DeferredRegister.create(Registries.FEATURE, WorldReforged.MOD_ID);

    public static final RegistryObject<Feature<NoneFeatureConfiguration>> CUSTOM_TREE =
            FEATURES.register("custom_tree", () -> new CustomTreeFeature());

    private ModFeatures() {}
}
