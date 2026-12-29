package ru.worldreforged;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Block-built decorative tree silhouettes. These are custom shapes, not a new
 * animated/modelled block; they intentionally use vanilla log and leaf blocks.
 */
public class CustomTreeFeature extends Feature<NoneFeatureConfiguration> {
    public CustomTreeFeature() {
        super(Codec.unit(NoneFeatureConfiguration.INSTANCE));
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        BlockPos base = context.origin();
        RandomSource random = context.random();

        BlockState ground = level.getBlockState(base.below());
        if (!ground.is(Blocks.GRASS_BLOCK) && !ground.is(Blocks.DIRT)
                && !ground.is(Blocks.PODZOL) && !ground.is(Blocks.COARSE_DIRT)) return false;

        int style = random.nextInt(3);
        int height = style == 0 ? 5 + random.nextInt(2) : 7 + random.nextInt(3);
        BlockState log = style == 1 ? Blocks.SPRUCE_LOG.defaultBlockState()
                : style == 2 ? Blocks.BIRCH_LOG.defaultBlockState() : Blocks.OAK_LOG.defaultBlockState();
        BlockState leaves = (style == 1 ? Blocks.SPRUCE_LEAVES : style == 2
                ? Blocks.BIRCH_LEAVES : Blocks.OAK_LEAVES).defaultBlockState()
                .setValue(LeavesBlock.PERSISTENT, true);

        // Clearance check prevents the feature from replacing existing structures.
        for (int y = 0; y <= height + 3; y++) {
            for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) {
                if (level.getBlockState(base.offset(dx, y, dz)).isAir()) continue;
                if (dx == 0 && dz == 0 && y < height
                        && level.getBlockState(base.offset(dx, y, dz)).canBeReplaced()) continue;
                return false;
            }
        }

        for (int y = 0; y < height; y++) level.setBlock(base.above(y), log, 2);

        if (style == 0) {
            // Wide layered oak crown.
            crown(level, base.above(height - 1), leaves, random, 3, 3);
            crown(level, base.above(height + 1), leaves, random, 2, 2);
        } else if (style == 1) {
            // Spruce: narrowing conical tiers.
            for (int tier = 0; tier < 4; tier++) {
                int radius = tier == 0 ? 3 : tier == 1 ? 2 : 1;
                crown(level, base.above(height - 2 + tier), leaves, random, radius, radius);
            }
            level.setBlock(base.above(height + 2), leaves, 2);
        } else {
            // Birch: airy, taller crown.
            crown(level, base.above(height - 1), leaves, random, 2, 2);
            crown(level, base.above(height + 1), leaves, random, 2, 2);
            crown(level, base.above(height + 3), leaves, random, 1, 1);
        }
        return true;
    }

    private static void crown(WorldGenLevel level, BlockPos center, BlockState leaves,
                              RandomSource random, int rx, int rz) {
        for (int dx = -rx; dx <= rx; dx++) for (int dz = -rz; dz <= rz; dz++) {
            if (dx * dx + dz * dz > rx * rz + 2) continue;
            if (Math.abs(dx) == rx && Math.abs(dz) == rz && random.nextBoolean()) continue;
            BlockPos p = center.offset(dx, 0, dz);
            if (level.getBlockState(p).isAir()) level.setBlock(p, leaves, 2);
        }
    }
}
