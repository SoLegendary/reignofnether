package com.solegendary.reignofnether.matchstart;

import com.solegendary.reignofnether.registrars.PacketHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** The host's RESUME on the resume screen, or a commander's Pause Match from the pause menu (pause = true). */
public class MatchResumeServerboundPacket {

    private final boolean pause;

    public static void resume() {
        PacketHandler.INSTANCE.sendToServer(new MatchResumeServerboundPacket(false));
    }

    public static void pause() {
        PacketHandler.INSTANCE.sendToServer(new MatchResumeServerboundPacket(true));
    }

    public MatchResumeServerboundPacket(boolean pause) {
        this.pause = pause;
    }

    public MatchResumeServerboundPacket(FriendlyByteBuf buffer) {
        this.pause = buffer.readBoolean();
    }

    public void encode(FriendlyByteBuf buffer) {
        buffer.writeBoolean(pause);
    }

    public boolean handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player != null && pause)
                MatchResumeServerEvents.playerPause(player); // checks pauses left
            else if (player != null)
                MatchResumeServerEvents.resume(player); // checks the sender may resume
        });
        ctx.get().setPacketHandled(true);
        return true;
    }
}
