package com.example.seasons.heat;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class ChimneyBlock extends Block {
    private static final VoxelShape SHAPE = Shapes.or(
            box(3, 0, 3, 13, 16, 5), box(3, 0, 11, 13, 16, 13),
            box(3, 0, 5, 5, 16, 11), box(11, 0, 5, 13, 16, 11));

    public ChimneyBlock(Properties properties) { super(properties); }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }
}
