package com.example.seasons.heat;

import com.example.seasons.SeasonState;
import com.example.seasons.SeasonsMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Зимой жители ставят дома печку с дымоходом. */
@Mod.EventBusSubscriber(modid = SeasonsMod.ID)
public final class VillagerStoves {
    private static final int MAX_PIPE = 8;

    @SubscribeEvent
    public static void tick(TickEvent.LevelTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.level instanceof ServerLevel level)
                || level.dimension() != Level.OVERWORLD || !SeasonState.winter
                || level.getGameTime() % 200 != 0
                || !level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)) return;

        for (ServerPlayer player : level.players()) {
            for (Villager villager : level.getEntitiesOfClass(Villager.class, player.getBoundingBox().inflate(64))) {
                GlobalPos home = villager.getBrain().getMemory(MemoryModuleType.HOME).orElse(null);
                if (home == null || home.dimension() != Level.OVERWORLD || !level.isLoaded(home.pos())) continue;
                if (!hasStove(level, home.pos())) build(level, home.pos());
            }
        }
    }

    private static boolean hasStove(ServerLevel level, BlockPos home) {
        for (BlockPos p : BlockPos.betweenClosed(home.offset(-5, -2, -5), home.offset(5, 2, 5))) {
            if (level.getBlockState(p).is(ModContent.STOVE.get())) return true;
        }
        return false;
    }

    private static void build(ServerLevel level, BlockPos home) {
        // Только в доме: кровати под открытым небом пропускаем.
        if (Warmth.openSky(level, home.above())) return;
        for (BlockPos p : BlockPos.betweenClosed(home.offset(-3, 0, -3), home.offset(3, 0, 3))) {
            if (!level.isEmptyBlock(p) || !level.getBlockState(p.below()).isSolidRender(level, p.below())) continue;
            Direction wall = null;
            boolean door = false;
            for (Direction d : Direction.Plane.HORIZONTAL) {
                BlockState n = level.getBlockState(p.relative(d));
                if (n.is(BlockTags.DOORS)) door = true;
                if (n.isSolidRender(level, p.relative(d))) wall = d;
            }
            if (door || wall == null) continue;

            int top = pipeHeight(level, p);
            if (top < 0) continue;
            BlockPos stovePos = p.immutable();
            level.setBlockAndUpdate(stovePos, ModContent.STOVE.get().defaultBlockState()
                    .setValue(BlockStateProperties.HORIZONTAL_FACING, wall.getOpposite()));
            for (int i = 1; i <= top; i++) {
                level.setBlockAndUpdate(stovePos.above(i), ModContent.CHIMNEY.get().defaultBlockState());
            }
            if (level.getBlockEntity(stovePos) instanceof StoveBlockEntity stove) stove.villager = true;
            return;
        }
    }

    /** Сколько блоков трубы нужно до неба; -1, если на пути что-то, что нельзя ломать. */
    private static int pipeHeight(ServerLevel level, BlockPos stove) {
        for (int i = 1; i <= MAX_PIPE; i++) {
            BlockPos p = stove.above(i);
            if (Warmth.openSky(level, p)) return i - 1;
            BlockState s = level.getBlockState(p);
            boolean roof = s.isAir() || s.is(BlockTags.PLANKS) || s.is(BlockTags.LOGS)
                    || s.is(BlockTags.STAIRS) || s.is(BlockTags.SLABS) || s.is(BlockTags.WOOL);
            if (!roof) return -1;
        }
        return -1;
    }
}
