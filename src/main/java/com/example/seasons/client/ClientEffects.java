package com.example.seasons.client;

import com.example.seasons.Season;
import com.example.seasons.SeasonState;
import com.example.seasons.SeasonsMod;
import com.example.seasons.heat.ModContent;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Листопад осенью и пар изо рта зимой. */
@Mod.EventBusSubscriber(modid = SeasonsMod.ID, value = Dist.CLIENT)
public final class ClientEffects {
    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent e) {
        Minecraft mc = Minecraft.getInstance();
        if (e.phase != TickEvent.Phase.END || mc.level == null || mc.player == null || mc.isPaused()) return;

        if (ClientSeasons.current() == Season.AUTUMN) {
            var random = mc.level.random;
            for (int i = 0; i < 120; i++) {
                BlockPos p = mc.player.blockPosition().offset(
                        random.nextInt(33) - 16, random.nextInt(20) - 4, random.nextInt(33) - 16);
                BlockState s = mc.level.getBlockState(p);
                if (!(s.getBlock() instanceof LeavesBlock) || s.is(Blocks.SPRUCE_LEAVES)
                        || !mc.level.isEmptyBlock(p.below()) || random.nextInt(4) != 0) continue;
                mc.level.addParticle(ModContent.LEAF.get(), p.getX() + random.nextDouble(),
                        p.getY() - 0.05, p.getZ() + random.nextDouble(), 0, 0, 0);
            }
        }
        if (SeasonState.winter && mc.player.tickCount % 70 < 6 && !mc.player.isUnderWater()
                && mc.level.canSeeSky(mc.player.blockPosition().above())) {
            Vec3 look = mc.player.getLookAngle();
            Vec3 mouth = mc.player.getEyePosition().add(look.scale(0.5)).subtract(0, 0.2, 0);
            mc.level.addParticle(ParticleTypes.POOF, mouth.x, mouth.y, mouth.z,
                    look.x * 0.01, 0.005, look.z * 0.01);
        }
    }
}
