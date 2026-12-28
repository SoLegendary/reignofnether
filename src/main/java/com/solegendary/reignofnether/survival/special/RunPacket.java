package com.solegendary.reignofnether.survival.special;

import com.solegendary.reignofnether.registrars.PacketHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;

import java.util.function.Supplier;

// server to one client: the active modifiers, plus anything that player still has to choose
public class RunPacket {
    private final String text;

    RunPacket(String text) { this.text = text; }
    public RunPacket(FriendlyByteBuf buffer) { this.text = buffer.readUtf(); }
    public void encode(FriendlyByteBuf buffer) { buffer.writeUtf(text); }

    static void send(ServerPlayer player, String text) {
        PacketHandler.INSTANCE.send(PacketDistributor.PLAYER.with(() -> player), new RunPacket(text));
    }

    public boolean handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, (Supplier<Runnable>) () -> () -> RunClient.receive(text)));
        ctx.get().setPacketHandled(true);
        return true;
    }
}
