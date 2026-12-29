package com.example.seasons.client;

import com.example.seasons.SeasonsMod;
import com.example.seasons.client.ClientSeasons.Kind;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.world.level.FoliageColor;
import net.minecraft.world.level.GrassColor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = SeasonsMod.ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ClientColors {
    @SubscribeEvent
    public static void register(RegisterColorHandlersEvent.Block e) {
        e.register((state, level, pos, i) -> ClientSeasons.tint(
                        level != null && pos != null ? BiomeColors.getAverageGrassColor(level, pos) : GrassColor.getDefaultColor(),
                        pos, Kind.GRASS),
                Blocks.GRASS_BLOCK, Blocks.GRASS, Blocks.FERN, Blocks.POTTED_FERN);

        e.register((state, level, pos, i) -> ClientSeasons.tint(
                        level != null && pos != null ? BiomeColors.getAverageGrassColor(level,
                                state.getValue(DoublePlantBlock.HALF) == DoubleBlockHalf.UPPER ? pos.below() : pos)
                                : GrassColor.getDefaultColor(),
                        pos, Kind.GRASS),
                Blocks.TALL_GRASS, Blocks.LARGE_FERN);

        e.register((state, level, pos, i) -> ClientSeasons.tint(
                        level != null && pos != null ? BiomeColors.getAverageFoliageColor(level, pos) : FoliageColor.getDefaultColor(),
                        pos, Kind.FOLIAGE),
                Blocks.OAK_LEAVES, Blocks.JUNGLE_LEAVES, Blocks.ACACIA_LEAVES,
                Blocks.DARK_OAK_LEAVES, Blocks.MANGROVE_LEAVES, Blocks.VINE);

        e.register((state, level, pos, i) -> ClientSeasons.tint(FoliageColor.getBirchColor(), pos, Kind.FOLIAGE),
                Blocks.BIRCH_LEAVES);
        e.register((state, level, pos, i) -> ClientSeasons.tint(FoliageColor.getEvergreenColor(), pos, Kind.EVERGREEN),
                Blocks.SPRUCE_LEAVES);
    }
}
