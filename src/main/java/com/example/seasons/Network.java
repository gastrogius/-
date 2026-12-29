package com.example.seasons;

import com.example.seasons.client.ClientSeasons;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public final class Network {
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(SeasonsMod.ID, "main"), () -> "1", "1"::equals, "1"::equals);

    public record Sync(long ticks) {}

    public static void register() {
        CHANNEL.registerMessage(0, Sync.class,
                (Sync msg, FriendlyByteBuf buf) -> buf.writeLong(msg.ticks()),
                buf -> new Sync(buf.readLong()),
                (msg, ctx) -> {
                    ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                            () -> () -> ClientSeasons.receive(msg.ticks())));
                    ctx.get().setPacketHandled(true);
                });
    }

    public static void sendAll(long ticks) { CHANNEL.send(PacketDistributor.ALL.noArg(), new Sync(ticks)); }

    public static void send(ServerPlayer player, long ticks) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new Sync(ticks));
    }
}
