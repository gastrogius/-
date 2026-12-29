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

/**
 * Conservative, explicit converter for the player's nearby already-generated
 * flat chunks. It fills the underground down to the vanilla bottom (-64) and
 * raises clear natural columns into gentle hills. Columns with blocks above
 * their surface are skipped to reduce the risk to buildings.
 */
public class ConvertCommand {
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
                        int changed = convert(level, player, radius);
                        source.sendSuccess(() -> net.minecraft.network.chat.Component.literal(
                            "World Reforged: обработано чанков: " + changed
                            + ". Проверьте местность и сделайте резервную копию перед продолжением."), true);
                        return changed;
                    }))));
    }

    private int convert(ServerLevel level, BlockPos center, int radius) {
        int centerX = center.getX() >> 4;
        int centerZ = center.getZ() >> 4;
        int changed = 0;
        for (int cx = centerX - radius; cx <= centerX + radius; cx++) {
            for (int cz = centerZ - radius; cz <= centerZ + radius; cz++) {
                var chunk = level.getChunk(cx, cz);
                boolean touched = false;
                for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) {
                    int x = (cx << 4) + lx, z = (cz << 4) + lz;
                    int surfaceY = chunk.getHeight(Heightmap.Types.WORLD_SURFACE, lx, lz) - 1;
                    BlockPos surface = new BlockPos(x, surfaceY, z);
                    BlockState top = level.getBlockState(surface);
                    if (!top.is(Blocks.GRASS_BLOCK) && !top.is(Blocks.DIRT)) continue;

                    // Preserve columns with visible structures, trees, containers or other blocks above.
                    boolean clear = true;
                    for (int y = surfaceY + 1; y <= Math.min(level.getMaxBuildHeight() - 1, surfaceY + 24); y++) {
                        if (!level.getBlockState(new BlockPos(x, y, z)).isAir()) { clear = false; break; }
                    }
                    if (!clear) continue;

                    Terrain terrain = terrainAt(x, z);
                    int newTop = Math.min(level.getMaxBuildHeight() - 8, terrain.height());

                    // Rebuild the column to the vanilla bottom. Ocean/river water is
                    // placed after the seabed so the surface is continuous.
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
                }
                if (touched) changed++;
            }
        }
        return changed;
    }

    private static final int SEA_LEVEL = 62;

    private record Terrain(int height, boolean water) {}

    /**
     * Deterministic broad terrain with ocean basins and winding river valleys.
     * This is a surface converter, not Minecraft's native noise-based worldgen.
     */
    private Terrain terrainAt(int x, int z) {
        double broad = Math.sin(x * 0.010) * 0.55 + Math.cos(z * 0.012) * 0.45
                + Math.sin((x + z) * 0.006) * 0.30;
        double detail = Math.sin(x * 0.041 + z * 0.025) * 1.8
                + Math.cos(z * 0.038 - x * 0.019) * 1.4;

        // Large low-lying basins become seas; the threshold keeps them separated
        // by belts of beaches and land in most generated areas.
        boolean ocean = broad < -0.78;

        // Two crossing, slowly meandering river curves. The narrow channel is
        // lowered below sea level and filled with water.
        double riverA = Math.abs(z - (Math.sin(x * 0.009) * 105.0 + Math.sin(x * 0.022) * 28.0));
        double riverB = Math.abs(x - (Math.cos(z * 0.008) * 92.0 + Math.sin(z * 0.017) * 24.0));
        boolean river = Math.min(riverA, riverB) < 5.0 && !ocean;

        int height;
        if (ocean) {
            height = 53 + (int)Math.round(Math.max(0, broad + 1.0) * 5.0) + (int)Math.round(detail * 0.35);
        } else if (Math.min(riverA, riverB) < 20.0) {
            double distance = Math.min(riverA, riverB);
            height = 57 + (int)Math.round((distance - 5.0) * 0.85);
        } else {
            double hills = broad * 7.0 + detail;
            double ridge = Math.max(0.0, Math.sin(x * 0.004 + z * 0.006) - 0.70) * 20.0;
            // A gradual coastal shelf avoids a sheer wall at the sea boundary.
            double coast = Math.max(0.0, Math.min(1.0, (broad + 0.78) / 0.33));
            height = 59 + (int)Math.round(coast * 6.0 + hills * 0.65 + ridge);
        }
        height = Math.max(48, Math.min(104, height));
        return new Terrain(height, ocean || river);
    }
}
