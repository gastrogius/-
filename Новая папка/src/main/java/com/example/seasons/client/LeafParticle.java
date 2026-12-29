package com.example.seasons.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;

public class LeafParticle extends TextureSheetParticle {
    private static final int[] COLORS = {0xE0A020, 0xD96A16, 0xB83A1B, 0xC9B02A, 0x8A5A20};

    LeafParticle(ClientLevel level, double x, double y, double z, SpriteSet sprites) {
        super(level, x, y, z);
        pickSprite(sprites);
        int c = COLORS[random.nextInt(COLORS.length)];
        setColor((c >> 16 & 255) / 255f, (c >> 8 & 255) / 255f, (c & 255) / 255f);
        gravity = 0.04f;
        lifetime = 160 + random.nextInt(80);
        quadSize = 0.08f + random.nextFloat() * 0.04f;
        xd = 0;
        yd = -0.02;
        zd = 0;
        roll = oRoll = random.nextFloat() * 6.28f;
    }

    @Override
    public void tick() {
        oRoll = roll;
        super.tick();
        if (!onGround) {
            // Покачивание на ветру
            xd += Math.sin(age * 0.1) * 0.002;
            zd += Math.cos(age * 0.07) * 0.002;
            roll += 0.08f;
        }
    }

    @Override
    public ParticleRenderType getRenderType() { return ParticleRenderType.PARTICLE_SHEET_OPAQUE; }
}
