package com.example.seasons.client;

import com.example.seasons.Season;
import com.example.seasons.SeasonState;
import com.example.seasons.SeasonsMod;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = SeasonsMod.ID, value = Dist.CLIENT)
public final class ClientSeasons {
    private static final int STEPS = 24;
    private static volatile Season season = Season.SPRING;
    private static volatile float blend = 0f;
    private static int lastKey = -1;

    public static Season current() { return season; }

    public static void receive(long ticks) {
        season = Season.at(ticks);
        blend = Math.round(Season.blend(ticks) * STEPS) / (float) STEPS;
        SeasonState.winter = season == Season.WINTER;
        int key = season.ordinal() * (STEPS + 1) + Math.round(blend * STEPS);
        if (key != lastKey) {
            lastKey = key;
            redraw();
        }
    }

    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut e) {
        lastKey = -1;
        season = Season.SPRING;
        blend = 0f;
        SeasonState.winter = false;
    }

    /** Помечает секции на перестройку без полной перезагрузки мира (без мигания). */
    private static void redraw() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;
        SectionPos center = SectionPos.of(mc.player.blockPosition());
        int r = mc.options.getEffectiveRenderDistance();
        for (int x = center.x() - r; x <= center.x() + r; x++)
            for (int z = center.z() - r; z <= center.z() + r; z++)
                for (int y = mc.level.getMinSection(); y < mc.level.getMaxSection(); y++)
                    mc.levelRenderer.setSectionDirty(x, y, z);
    }

    public enum Kind { GRASS, FOLIAGE, EVERGREEN }

    public static int tint(int base, BlockPos pos, Kind kind) {
        Season s = season;
        float t = blend;
        int current = apply(base, s, pos, kind);
        return t <= 0f ? current : mix(current, apply(base, s.next(), pos, kind), t);
    }

    private static int apply(int base, Season s, BlockPos pos, Kind kind) {
        if (kind == Kind.EVERGREEN) {
            return s == Season.WINTER ? mix(base, 0x8FA8A0, 0.35f) : base;
        }
        boolean grass = kind == Kind.GRASS;
        return switch (s) {
            case SPRING -> mix(base, grass ? 0x6FD13A : 0x7BD648, 0.4f);
            case SUMMER -> mix(base, grass ? 0x7FAE2E : 0x3F8F1F, 0.3f);
            case AUTUMN -> grass ? mix(base, 0xB8984A, 0.6f) : mix(base, autumnLeaf(pos), 0.85f);
            case WINTER -> mix(base, grass ? 0xA9AE9C : 0x8C7F68, 0.65f);
        };
    }

    private static int autumnLeaf(BlockPos pos) {
        int[] colors = {0xE0A020, 0xD96A16, 0xB83A1B, 0xC9B02A};
        if (pos == null) return colors[1];
        int hash = (pos.getX() >> 2) * 73428767 ^ (pos.getZ() >> 2) * 9122713;
        return colors[Math.floorMod(hash >> 8, colors.length)];
    }

    private static int mix(int a, int b, float t) {
        int r = (int) (((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
        int g = (int) (((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
        int bl = (int) ((a & 255) * (1 - t) + (b & 255) * t);
        return r << 16 | g << 8 | bl;
    }
}
