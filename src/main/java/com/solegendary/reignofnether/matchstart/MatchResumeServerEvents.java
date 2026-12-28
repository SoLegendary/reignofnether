package com.solegendary.reignofnether.matchstart;

import com.solegendary.reignofnether.chat.SystemMessage;
import com.solegendary.reignofnether.registrars.GameRuleRegistrar;
import com.solegendary.reignofnether.rtsmap.RTSMapInfoServerEvents;
import com.solegendary.reignofnether.util.WorldState;
import com.solegendary.reignofnether.worldborder.WorldBorderServerEvents;
import com.solegendary.reignofnether.alliance.AlliancesServerEvents;
import com.solegendary.reignofnether.player.PlayerServerEvents;
import com.solegendary.reignofnether.player.RTSPlayer;
import com.solegendary.reignofnether.registrars.PacketHandler;
import com.solegendary.reignofnether.startpos.StartPosServerEvents;
import com.solegendary.reignofnether.building.BuildingPlacement;
import com.solegendary.reignofnether.building.BuildingServerEvents;
import com.solegendary.reignofnether.fogofwar.FogOfWarServerEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * A saved game reopened mid-match waits behind the resume screen until the host resumes it.
 * In singleplayer that screen pauses the integrated server; a published one (LAN/P2P) is frozen by MinecraftServerMixin.
 * A player leaving a LAN/P2P match mid-game brings the same screen back.
 * On a match server an automated host (ron-instance) runs it instead: RoN doesn't pause by itself there, the host
 * calls pause and unpause, and its text says what the match waits for.
 * A commander can also pause from the pause menu (gamerule maxPauses each): any commander can resume, and it resumes
 * by itself after PLAYER_PAUSE_SECONDS. That one freezes a dedicated server too.
 */
public class MatchResumeServerEvents {

    public static boolean resumePending = false;
    static {
        WorldState.onServerReset(() -> {
            matchEnded = false;
            resumePending = false;
            automatedHost = false;
            waitText = "";
            pausedBy = "";
            autoResumeAt = 0;
        });
    }
    public static final int PLAYER_PAUSE_SECONDS = 120;
    // ponytail: not saved with the world, a reopened saved game gives everyone their pauses back
    private static final Map<String, Integer> pausesUsed = WorldState.server(new HashMap<>());
    /** The commander whose pause holds the match, "" for any other pause. */
    public static volatile String pausedBy = "";
    /** Wall clock (ms) a player's pause ends at, server ticks don't run while paused; 0 for any other pause. */
    public static volatile long autoResumeAt = 0;
    /** An automated host decides when the match pauses (pause/unpause); it freezes a dedicated server too. */
    public static volatile boolean automatedHost = false;
    /** The automated host's reason for a pause, shown on the screen; "" for a saved game's or P2P pause. */
    public static volatile String waitText = "";

    /** The automated host pauses the match behind the resume screen, saying what it waits for. */
    public static void pause(MinecraftServer server, String text) {
        if (matchEnded)
            return;
        waitText = text;
        pausedBy = "";
        autoResumeAt = 0;
        resumePending = true;
        sendScreenToAll(server);
    }

    /** Closes the resume screen for everyone and lets the match run on. */
    public static void unpause() {
        if (!resumePending)
            return;
        resumePending = false;
        waitText = "";
        pausedBy = "";
        autoResumeAt = 0;
        PacketHandler.INSTANCE.send(PacketDistributor.ALL.noArg(),
                new MatchResumeClientboundPacket(false, "", 0, false, List.of(), false, "", "", 0));
    }

    /** A commander's Pause Match from the pause menu. */
    public static void playerPause(ServerPlayer player) {
        MinecraftServer server = player.server;
        String name = player.getName().getString();
        if (resumePending || matchEnded || !PlayerServerEvents.isGameActive() || !PlayerServerEvents.isRTSPlayer(name))
            return;
        int max = server.getGameRules().getInt(GameRuleRegistrar.MAX_PAUSES);
        int used = pausesUsed.getOrDefault(name, 0);
        if (max <= 0 || used >= max) {
            player.sendSystemMessage(SystemMessage.error(Component.translatable(
                    max <= 0 ? "server.reignofnether.pause_off" : "server.reignofnether.no_pauses_left")));
            return;
        }
        pausesUsed.put(name, used + 1);
        waitText = "";
        pausedBy = name;
        autoResumeAt = System.currentTimeMillis() + PLAYER_PAUSE_SECONDS * 1000L;
        resumePending = true;
        server.getPlayerList().broadcastSystemMessage(SystemMessage.important(
                Component.translatable("server.reignofnether.paused", name, used + 1, max)), false);
        sendScreenToAll(server);
    }

    /** Runs while the server is frozen: ends a player's pause once its time is up. */
    public static void tickFrozen(MinecraftServer server) {
        if (autoResumeAt > 0 && System.currentTimeMillis() >= autoResumeAt) {
            unpause();
            server.getPlayerList().broadcastSystemMessage(SystemMessage.info(
                    Component.translatable("server.reignofnether.pause_timed_out")), false);
        }
    }
    public static boolean matchEnded = false; // the end screen is up: nobody to wait for

    /** A player dropping out of a LAN/P2P match, maybe from a crash, freezes it behind the resume screen until the host resumes. */
    public static void onPlayerLeft(ServerPlayer player) {
        MinecraftServer server = player.server;
        if (automatedHost || resumePending && autoResumeAt == 0 || matchEnded || server.isDedicatedServer() || server.isSingleplayerOwner(player.getGameProfile())
                || !WorldBorderServerEvents.isRtsOptimisedMap(server.overworld())
                || !PlayerServerEvents.inRtsList(player.getName().getString()))
            return;
        // a player's pause running when someone drops out turns into this one: no timer, the host resumes
        pausedBy = "";
        autoResumeAt = 0;
        resumePending = true;
    }

    /** Shows (or refreshes) the resume screen for everyone online while the match waits: who is back changes it. */
    public static void sendScreenToAll(MinecraftServer server) {
        if (resumePending)
            for (ServerPlayer p : server.getPlayerList().getPlayers())
                sendScreen(p);
    }

    /** Shows the resume screen to one player. */
    public static void sendScreen(ServerPlayer player) {
        boolean fog = FogOfWarServerEvents.isEnabled();
        String viewer = player.getName().getString();
        List<MatchResumeClientboundPacket.Row> rows = new ArrayList<>();
        synchronized (PlayerServerEvents.rtsPlayers) {
            for (RTSPlayer p : PlayerServerEvents.rtsPlayers) {
                boolean bot = p.id < 0;
                boolean online = bot || player.server.getPlayerList().getPlayerByName(p.name) != null;
                // under fog, only your own and your allies' bases are shown
                BlockPos base = !fog || AlliancesServerEvents.isAlliedOrOwned(viewer, p.name) ? base(p.name) : null;
                rows.add(new MatchResumeClientboundPacket.Row(p.name, p.faction.key.toString(), p.startPosColorId, bot,
                        String.join(", ", AlliancesServerEvents.getAllAllies(p.name)), online,
                        base != null ? base.getX() : MatchResumeClientboundPacket.NO_BASE, base != null ? base.getZ() : 0));
            }
        }
        PacketHandler.INSTANCE.send(PacketDistributor.PLAYER.with(() -> player), new MatchResumeClientboundPacket(
                true, player.server.getWorldData().getLevelName(), PlayerServerEvents.rtsGameTicks,
                canResume(player), rows, fog, waitText, pausedBy,
                autoResumeAt > 0 ? (int) Math.max(0, (autoResumeAt - System.currentTimeMillis()) / 1000) : 0));
    }

    /** A player's base: their capitol, else their first building. */
    private static BlockPos base(String owner) {
        BlockPos first = null;
        for (BuildingPlacement b : BuildingServerEvents.getBuildings())
            if (owner.equals(b.ownerName)) {
                if (b.isCapitol)
                    return b.centrePos;
                if (first == null)
                    first = b.centrePos;
            }
        return first;
    }

    // under an automated host only a real op may force it on; the match's online host can't
    // a player's pause: any commander, so nobody can pause just before losing and stall
    private static boolean canResume(ServerPlayer player) {
        if (autoResumeAt > 0)
            return PlayerServerEvents.isRTSPlayer(player.getName().getString()) || PlayerServerEvents.isOpOrHost(player);
        return automatedHost ? PlayerServerEvents.isOpOrHost(player) : StartPosServerEvents.isHost(player);
    }

    public static void resume(ServerPlayer host) {
        if (!resumePending || !canResume(host))
            return;
        // a saved game of an old or newer format map stays frozen: it can't be played
        Component refusal = RTSMapInfoServerEvents.playRefusal();
        if (refusal != null) {
            host.sendSystemMessage(SystemMessage.error(refusal));
            return;
        }
        boolean playerPaused = autoResumeAt > 0;
        unpause();
        if (playerPaused)
            host.server.getPlayerList().broadcastSystemMessage(SystemMessage.info(
                    Component.translatable("server.reignofnether.resumed", host.getName().getString())), false);
    }
}
