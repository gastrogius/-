package com.example.seasons.heat;

import com.example.seasons.SeasonState;
import com.example.seasons.SeasonsMod;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterials;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Замерзание игрока зимой. Холод от 0 до MAX. */
@Mod.EventBusSubscriber(modid = SeasonsMod.ID)
public final class Warmth {
    private static final String KEY = "seasonsCold";
    private static final float MAX = 300f;

    public static boolean openSky(Level level, BlockPos pos) {
        return level.getHeight(Heightmap.Types.MOTION_BLOCKING, pos.getX(), pos.getZ()) <= pos.getY();
    }

    private static boolean nearHeat(Level level, BlockPos center) {
        for (BlockPos p : BlockPos.betweenClosed(center.offset(-5, -2, -5), center.offset(5, 3, 5))) {
            BlockState s = level.getBlockState(p);
            if (s.is(Blocks.FIRE) || s.is(Blocks.SOUL_FIRE) || s.is(Blocks.LAVA)) return true;
            boolean burner = s.getBlock() instanceof StoveBlock || s.getBlock() instanceof CampfireBlock
                    || s.getBlock() instanceof AbstractFurnaceBlock;
            if (burner && s.getValue(BlockStateProperties.LIT)) return true;
        }
        return false;
    }

    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer player)) return;
        CompoundTag data = player.getPersistentData();
        float cold = data.getFloat(KEY);

        if (player.isCreative() || player.isSpectator() || !player.isAlive()) {
            data.putFloat(KEY, 0);
            return;
        }
        if (player.tickCount % 20 == 0) {
            cold = update(player, cold);
            data.putFloat(KEY, cold);
        }
        // Иней на экране и замедление. 139 - чуть меньше порога ванильного урона.
        if (cold > 60) player.setTicksFrozen(Math.min(139, (int) ((cold - 60) / (MAX - 60) * 139) + 2));
    }

    private static float update(ServerPlayer player, float cold) {
        Level level = player.level();
        BlockPos pos = player.blockPosition();
        boolean freezing = SeasonState.winter && level.dimension() == Level.OVERWORLD
                && level.getBiome(pos).value().getBaseTemperature() <= 1.0f;

        if (!freezing || nearHeat(level, pos)) return Math.max(0, cold - 10);

        float rate = openSky(level, player.blockPosition().above()) ? 1f : 0.4f;
        if (level.isNight()) rate *= 1.5f;
        if (player.isInWater()) rate *= 3f;
        for (ItemStack armor : player.getArmorSlots()) {
            if (armor.getItem() instanceof ArmorItem item && item.getMaterial() == ArmorMaterials.LEATHER) {
                rate *= 0.65f;
            }
        }
        float next = Math.min(MAX, cold + rate);
        if (next >= MAX) {
            player.displayClientMessage(Component.literal("Вы замерзаете насмерть! Срочно к печке!"), true);
            player.hurt(player.damageSources().freeze(), 2f);
        } else if (next > 200) {
            player.displayClientMessage(Component.literal("Очень холодно... найдите тепло"), true);
        } else if (next > 100) {
            player.displayClientMessage(Component.literal("Вы мёрзнете"), true);
        }
        return next;
    }

    /** Еда согревает. */
    @SubscribeEvent
    public static void eat(LivingEntityUseItemEvent.Finish e) {
        if (e.getEntity() instanceof Player player && !player.level().isClientSide && e.getItem().isEdible()) {
            CompoundTag data = player.getPersistentData();
            data.putFloat(KEY, Math.max(0, data.getFloat(KEY) - 50));
        }
    }

    @SubscribeEvent
    public static void respawn(PlayerEvent.PlayerRespawnEvent e) {
        e.getEntity().getPersistentData().putFloat(KEY, 0);
    }

    /** Зимой под открытым небом посевы не растут. */
    @SubscribeEvent
    public static void crops(BlockEvent.CropGrowEvent.Pre e) {
        if (SeasonState.winter && e.getLevel() instanceof Level level
                && level.dimension() == Level.OVERWORLD && openSky(level, e.getPos().above())) {
            e.setResult(Event.Result.DENY);
        }
    }
}
