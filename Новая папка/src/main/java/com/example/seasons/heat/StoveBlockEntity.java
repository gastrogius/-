package com.example.seasons.heat;

import com.example.seasons.SeasonState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

public class StoveBlockEntity extends BlockEntity {
    public static final int MAX_FUEL = 72000;
    /** Секунды топки без тяги до пожара. */
    private static final int FIRE_AT = 90;

    public int fuel;
    public boolean villager;
    private int smoke;

    public StoveBlockEntity(BlockPos pos, BlockState state) {
        super(ModContent.STOVE_ENTITY.get(), pos, state);
    }

    /** Тяга: печка под открытым небом или труба из дымоходов, выходящая наружу. */
    public static boolean hasDraft(Level level, BlockPos pos) {
        BlockPos p = pos.above();
        while (level.getBlockState(p).is(ModContent.CHIMNEY.get())) p = p.above();
        return Warmth.openSky(level, p);
    }

    public static void tick(Level level, BlockPos pos, BlockState state, StoveBlockEntity stove) {
        if (!(level instanceof ServerLevel server)) return;
        if (stove.villager) stove.fuel = SeasonState.winter ? 200 : 0;

        boolean lit = stove.fuel > 0;
        if (lit) stove.fuel--;
        if (state.getValue(BlockStateProperties.LIT) != lit) {
            level.setBlock(pos, state.setValue(BlockStateProperties.LIT, lit), 3);
        }
        if (level.getGameTime() % 20 != 0) return;
        stove.setChanged();

        boolean draft = hasDraft(level, pos);
        if (lit && draft) {
            BlockPos p = pos.above();
            while (level.getBlockState(p).is(ModContent.CHIMNEY.get())) p = p.above();
            server.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE,
                    p.getX() + 0.5, p.getY() + 0.1, p.getZ() + 0.5, 0, 0, 0.07, 0, 1);
        }
        if (!lit || draft) {
            stove.smoke = Math.max(0, stove.smoke - 3);
            return;
        }

        stove.smoke = Math.min(FIRE_AT, stove.smoke + 1);
        int radius = 1 + stove.smoke / 20;
        server.sendParticles(ParticleTypes.LARGE_SMOKE,
                pos.getX() + 0.5, pos.getY() + 1.5, pos.getZ() + 0.5,
                stove.smoke, radius, 0.6, radius, 0.01);

        for (ServerPlayer player : server.players()) {
            if (player.distanceToSqr(pos.getX(), pos.getY(), pos.getZ()) > 64) continue;
            player.displayClientMessage(Component.literal("Дым заполняет дом! Нужен дымоход!"), true);
            if (stove.smoke > 30) player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 120));
            if (stove.smoke > 60 && !player.isCreative() && !player.isSpectator()) {
                player.hurt(player.damageSources().inWall(), 1f);
            }
        }
        if (stove.smoke >= FIRE_AT && level.getGameRules().getBoolean(GameRules.RULE_DOFIRETICK)) {
            ignite(server, pos);
        }
    }

    private static void ignite(ServerLevel level, BlockPos center) {
        for (int i = 0; i < 40; i++) {
            BlockPos p = center.offset(level.random.nextInt(7) - 3,
                    level.random.nextInt(4), level.random.nextInt(7) - 3);
            if (!level.isEmptyBlock(p)) continue;
            for (Direction d : Direction.values()) {
                BlockPos n = p.relative(d);
                if (level.getBlockState(n).isFlammable(level, n, d.getOpposite())) {
                    level.setBlockAndUpdate(p, BaseFireBlock.getState(level, p));
                    return;
                }
            }
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt("fuel", fuel);
        tag.putInt("smoke", smoke);
        tag.putBoolean("villager", villager);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        fuel = tag.getInt("fuel");
        smoke = tag.getInt("smoke");
        villager = tag.getBoolean("villager");
    }
}
