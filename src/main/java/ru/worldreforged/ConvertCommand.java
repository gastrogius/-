package ru.worldreforged;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/** Converts already-generated natural surface columns around the command user. */
public class ConvertCommand {
    private static final int SEA_LEVEL = 62;

    @SubscribeEvent
    public void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("worldreforged")
            .requires(source -> source.hasPermission(2))
            .then(Commands.literal("convert")
                .then(Commands.argument("radius", IntegerArgumentType.integer(1, 8))
                    .executes(ctx -> {
                        var source = ctx.getSource();
                        ServerLevel level = source.getLevel();
                        if (level.dimension() != Level.OVERWORLD) {
                            source.sendFailure(net.minecraft.network.chat.Component.literal(
                                "Команда преобразования доступна только в обычном мире."));
                            return 0;
                        }
                        BlockPos player = source.getPlayerOrException().blockPosition();
                        int radius = IntegerArgumentType.getInteger(ctx, "radius");
                        Result result = convert(level, player, radius);
                        source.sendSuccess(() -> net.minecraft.network.chat.Component.literal(
                            "World Reforged: обработано чанков: " + result.chunks
                            + ", изменено столбцов: " + result.columns
                            + ", пропущено неподходящих столбцов: " + result.skipped
                            + ". Сделайте резервную копию мира."), true);
                        return result.chunks;
                    }))));
    }

    private Result convert(ServerLevel level, BlockPos center, int radius) {
        int centerX = center.getX() >> 4;
        int centerZ = center.getZ() >> 4;
        int changedChunks = 0;
        int changedColumns = 0;
        int skippedColumns = 0;

        for (int cx = centerX - radius; cx <= centerX + radius; cx++) {
            for (int cz = centerZ - radius; cz <= centerZ + radius; cz++) {
                var chunk = level.getChunk(cx, cz);
                boolean touched = false;
                for (int lx = 0; lx < 16; lx++) {
                    for (int lz = 0; lz < 16; lz++) {
                        int x = (cx << 4) + lx;
                        int z = (cz << 4) + lz;

                        // Level#getHeight takes WORLD coordinates. The previous version
                        // passed chunk-local coordinates to ChunkAccess#getHeight, which
                        // could sample the wrong columns and skip an entire chunk.
                        int firstAirY = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
                        int surfaceY = firstAirY - 1;
                        if (surfaceY < level.getMinBuildHeight() || surfaceY >= level.getMaxBuildHeight()) {
                            skippedColumns++;
                            continue;
                        }

                        BlockPos surfacePos = new BlockPos(x, surfaceY, z);
                        BlockState top = level.getBlockState(surfacePos);
                        if (!isNaturalSurface(top)) {
                            skippedColumns++;
                            continue;
                        }

                        // WORLD_SURFACE already identifies the highest non-air/fluid
                        // block. Do not run a second 24-block air test: it incorrectly
                        // rejects natural columns under leaves/overhangs and adds no
                        // protection beyond checking the actual top block above.
                        Terrain terrain = terrainAt(x, z);
                        int newTop = Math.max(level.getMinBuildHeight() + 5,
                                Math.min(level.getMaxBuildHeight() - 8, terrain.height()));

                        level.setBlock(new BlockPos(x, level.getMinBuildHeight(), z),
                                Blocks.BEDROCK.defaultBlockState(), 2);
                        for (int y = level.getMinBuildHeight() + 1; y < newTop - 3; y++) {
                            level.setBlock(new BlockPos(x, y, z), Blocks.STONE.defaultBlockState(), 2);
                        }
                        BlockState soil = terrain.water() ? Blocks.SAND.defaultBlockState() : Blocks.DIRT.defaultBlockState();
                        for (int y = newTop - 3; y < newTop; y++) {
                            level.setBlock(new BlockPos(x, y, z), soil, 2);
                        }
                        level.setBlock(new BlockPos(x, newTop, z),
                                terrain.water() ? Blocks.SAND.defaultBlockState() : Blocks.GRASS_BLOCK.defaultBlockState(), 2);
                        if (terrain.water()) {
                            for (int y = newTop + 1; y <= SEA_LEVEL; y++) {
                                level.setBlock(new BlockPos(x, y, z), Blocks.WATER.defaultBlockState(), 2);
                            }
                        }
                        touched = true;
                        changedColumns++;
                    }
                }
                if (touched) changedChunks++;
            }
        }
        return new Result(changedChunks, changedColumns, skippedColumns);
    }

    private boolean isNaturalSurface(BlockState state) {
        return state.is(Blocks.GRASS_BLOCK)
                || state.is(Blocks.DIRT)
                || state.is(Blocks.COARSE_DIRT)
                || state.is(Blocks.ROOTED_DIRT)
                || state.is(Blocks.PODZOL)
                || state.is(Blocks.MYCELIUM)
                || state.is(Blocks.SAND)
                || state.is(Blocks.RED_SAND)
                || state.is(Blocks.GRAVEL)
                || state.is(Blocks.STONE);
    }

    private record Result(int chunks, int columns, int skipped) {}
    private record Terrain(int height, boolean water) {}

    /** Deterministic broad terrain with ocean basins and winding river valleys. */
    private Terrain terrainAt(int x, int z) {
        double broad = Math.sin(x * 0.010) * 0.55 + Math.cos(z * 0.012) * 0.45
                + Math.sin((x + z) * 0.006) * 0.30;
        double detail = Math.sin(x * 0.041 + z * 0.025) * 1.8
                + Math.cos(z * 0.038 - x * 0.019) * 1.4;
        boolean ocean = broad < -0.78;
        double riverA = Math.abs(z - (Math.sin(x * 0.009) * 105.0 + Math.sin(x * 0.022) * 28.0));
        double riverB = Math.abs(x - (Math.cos(z * 0.008) * 92.0 + Math.sin(z * 0.017) * 24.0));
        double riverDistance = Math.min(riverA, riverB);
        boolean river = riverDistance < 5.0 && !ocean;

        int height;
        if (ocean) {
            height = 53 + (int)Math.round(Math.max(0, broad + 1.0) * 5.0)
                    + (int)Math.round(detail * 0.35);
        } else if (riverDistance < 20.0) {
            height = 57 + (int)Math.round((riverDistance - 5.0) * 0.85);
        } else {
            double hills = broad * 7.0 + detail;
            double ridge = Math.max(0.0, Math.sin(x * 0.004 + z * 0.006) - 0.70) * 20.0;
            double coast = Math.max(0.0, Math.min(1.0, (broad + 0.78) / 0.33));
            height = 59 + (int)Math.round(coast * 6.0 + hills * 0.65 + ridge);
        }
        height = Math.max(48, Math.min(104, height));
        return new Terrain(height, ocean || river);
    }
}
