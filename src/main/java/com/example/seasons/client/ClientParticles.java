package com.example.seasons.client;

import com.example.seasons.SeasonsMod;
import com.example.seasons.heat.ModContent;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = SeasonsMod.ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ClientParticles {
    @SubscribeEvent
    public static void register(RegisterParticleProvidersEvent e) {
        e.registerSpriteSet(ModContent.LEAF.get(), sprites ->
                (type, level, x, y, z, dx, dy, dz) -> new LeafParticle(level, x, y, z, sprites));
    }
}
