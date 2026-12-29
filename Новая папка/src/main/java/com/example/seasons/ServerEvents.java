package com.example.seasons;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = SeasonsMod.ID)
public final class ServerEvents {
    private static final long WEATHER_SLOT = 12000L;
    private static long weatherSlot = Long.MIN_VALUE;

    @SubscribeEvent
    public static void started(ServerStartedEvent e) {
        weatherSlot = Long.MIN_VALUE;
        SeasonState.winter = Season.at(SeasonData.get(e.getServer().overworld()).ticks) == Season.WINTER;
    }

    @SubscribeEvent
    public static void stopped(ServerStoppedEvent e) { SeasonState.winter = false; }

    @SubscribeEvent
    public static void login(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) {
            Network.send(p, SeasonData.get(p.serverLevel()).ticks);
        }
    }

    @SubscribeEvent
    public static void tick(TickEvent.LevelTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.level instanceof ServerLevel level)
                || level.dimension() != Level.OVERWORLD) return;

        SeasonData data = SeasonData.get(level);
        Season before = Season.at(data.ticks);
        long now = level.getDayTime();
        // Считаем только движение времени вперёд: сон учитывается, /time set назад не сбивает год.
        if (data.lastDayTime >= 0 && now > data.lastDayTime) {
            data.ticks += now - data.lastDayTime;
            data.setDirty();
        }
        data.lastDayTime = now;

        Season season = Season.at(data.ticks);
        SeasonState.winter = season == Season.WINTER;
        if (season != before) {
            weatherSlot = Long.MIN_VALUE;
            level.getServer().getPlayerList().broadcastSystemMessage(
                    Component.literal("Наступил новый сезон: " + season.title), false);
            Network.sendAll(data.ticks);
        } else if (level.getGameTime() % 100 == 0) {
            Network.sendAll(data.ticks);
        }

        updateWeather(level, season, data.ticks);
        if (season != Season.WINTER) melt(level);
    }

    private static void updateWeather(ServerLevel level, Season season, long ticks) {
        if (!level.getGameRules().getBoolean(GameRules.RULE_WEATHER_CYCLE)) return;
        long slot = ticks / WEATHER_SLOT;
        if (slot == weatherSlot) return;
        weatherSlot = slot;

        float chance = switch (season) {
            case SPRING -> 0.7f;
            case SUMMER -> 0f;
            case AUTUMN -> 0.4f;
            case WINTER -> 0.6f;
        };
        boolean rain = level.random.nextFloat() < chance;
        int time = (int) WEATHER_SLOT;
        level.setWeatherParameters(rain ? 0 : time, rain ? time : 0, rain, false);
    }

    /** Постепенно растапливает снег и лёд вокруг игроков там, где биом сам по себе тёплый. */
    private static void melt(ServerLevel level) {
        RandomSource random = level.random;
        for (ServerPlayer player : level.players()) {
            for (int i = 0; i < 128; i++) {
                int x = player.getBlockX() + random.nextInt(257) - 128;
                int z = player.getBlockZ() + random.nextInt(257) - 128;
                if (!level.hasChunkAt(new BlockPos(x, player.getBlockY(), z))) continue;
                int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
                meltAt(level, new BlockPos(x, y, z));
                meltAt(level, new BlockPos(x, y - 1, z));
            }
        }
    }

    private static void meltAt(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        boolean snow = state.is(Blocks.SNOW);
        if (!snow && !state.is(Blocks.ICE)) return;
        if (!level.getBiome(pos).value().warmEnoughToRain(pos)) return;
        if (snow) level.removeBlock(pos, false);
        else level.setBlockAndUpdate(pos, Blocks.WATER.defaultBlockState());
    }

    @SubscribeEvent
    public static void commands(RegisterCommandsEvent e) {
        LiteralArgumentBuilder<CommandSourceStack> set = Commands.literal("set").requires(s -> s.hasPermission(2));
        for (Season season : Season.values()) {
            set.then(Commands.literal(season.id).executes(c -> setSeason(c.getSource(), season)));
        }
        e.getDispatcher().register(Commands.literal("season")
                .executes(c -> {
                    long ticks = SeasonData.get(c.getSource().getLevel()).ticks;
                    Season s = Season.at(ticks);
                    long day = Math.floorMod(ticks, Season.LENGTH) / 24000L + 1;
                    c.getSource().sendSuccess(() -> Component.literal(
                            "Сейчас: " + s.title + ", день " + day + " из 7. Дальше: " + s.next().title), false);
                    return 1;
                })
                .then(set));
    }

    private static int setSeason(CommandSourceStack source, Season season) {
        SeasonData data = SeasonData.get(source.getLevel());
        data.ticks = season.ordinal() * Season.LENGTH;
        data.setDirty();
        weatherSlot = Long.MIN_VALUE;
        SeasonState.winter = season == Season.WINTER;
        Network.sendAll(data.ticks);
        source.sendSuccess(() -> Component.literal("Сезон установлен: " + season.title), true);
        return 1;
    }
}
