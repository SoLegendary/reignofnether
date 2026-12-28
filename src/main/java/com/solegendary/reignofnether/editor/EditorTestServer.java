package com.solegendary.reignofnether.editor;

import com.solegendary.reignofnether.ReignOfNether;
import com.solegendary.reignofnether.ai.BotDifficulty;
import com.solegendary.reignofnether.building.BuildingServerEvents;
import com.solegendary.reignofnether.chat.SystemMessage;
import com.solegendary.reignofnether.faction.Faction;
import com.solegendary.reignofnether.faction.Factions;
import com.solegendary.reignofnether.player.PlayerServerEvents;
import com.solegendary.reignofnether.resources.ResourcesServerEvents;
import com.solegendary.reignofnether.rtsmap.RTSMapInfoServerEvents;
import com.solegendary.reignofnether.startpos.StartPos;
import com.solegendary.reignofnether.startpos.StartPosServerEvents;
import com.solegendary.reignofnether.unit.UnitServerEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.LevelResource;
import org.apache.commons.io.FileUtils;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

/**
 * The server half of the editor's Test mode (see EditorTest): saves the world, copies its folder aside and starts a
 * real match in place. The copy is the whole state: Stop (on the host's client) puts it back and reopens the world.
 * Whether a world is being tested is just whether its own copy exists, so a crash mid-test still ends in a Stop.
 */
public final class EditorTestServer {

    private EditorTestServer() { }

    // in the world while it's tested and in its copy: which snapshot belongs to which world
    private static final String ID_FILE = "ron-test-id";

    public static Path world(MinecraftServer server) {
        return server.getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize();
    }

    // saves/.ron-test/<part>/<world folder>: on the same disk as the world, so each step is one rename; a folder
    // without a level.dat of its own, so it never shows up as a world
    private static Path part(Path world, String part) {
        return world.resolveSibling(".ron-test").resolve(part).resolve(world.getFileName().toString());
    }

    /** The world as it was before its test: always complete, it's only renamed to here once it is. */
    public static Path snapshot(Path world) {
        return part(world, "before");
    }

    // the tested world, out of the way while the snapshot takes its place
    private static Path tested(Path world) {
        return part(world, "after");
    }

    /** Whether the snapshot is this very world's: both hold the id its test wrote. A reinstalled map doesn't. */
    public static boolean isTesting(Path world) {
        try {
            Path id = world.resolve(ID_FILE), snapshotId = snapshot(world).resolve(ID_FILE);
            return Files.isRegularFile(id) && Files.isRegularFile(snapshotId) && Files.readString(id).equals(Files.readString(snapshotId));
        } catch (IOException e) {
            ReignOfNether.LOGGER.error("[EditorTest] could not read the test id of {}", world, e);
            return false;
        }
    }

    /**
     * Keeps a copy of the world to put back. The world itself is only read, but for its id file, so a kill at any
     * point leaves it whole; until the last rename there's no snapshot, only an unfinished copy the next test drops.
     */
    static void takeSnapshot(Path world) throws IOException {
        if (Files.isSymbolicLink(world)) // swapping folders would replace the link, not the world behind it
            throw new IOException(world + " is a link");
        Path snapshot = snapshot(world);
        if (Files.exists(snapshot)) { // another world's that had this folder name: kept, but out of the way
            Path stale = part(world, "stale-" + System.currentTimeMillis());
            Files.createDirectories(stale.getParent());
            Files.move(snapshot, stale, StandardCopyOption.ATOMIC_MOVE);
            ReignOfNether.LOGGER.warn("[EditorTest] {} was of another world, moved to {}", snapshot, stale);
        }
        Path copying = part(world, "copying");
        if (Files.exists(copying))
            FileUtils.deleteDirectory(copying.toFile());
        Files.writeString(world.resolve(ID_FILE), UUID.randomUUID().toString());
        FileUtils.copyDirectory(world.toFile(), copying.toFile(), f -> !f.getName().equals("session.lock"));
        Files.createDirectories(snapshot.getParent());
        Files.move(copying, snapshot, StandardCopyOption.ATOMIC_MOVE);
    }

    /**
     * Puts the world folder back as it was before the test, by two renames: the snapshot is whole until it is the
     * world, and recover finishes it if the game is killed between them. Only while its server is stopped.
     */
    public static void restore(Path world) throws IOException {
        if (!isTesting(world))
            throw new IOException(snapshot(world) + " is not a copy of " + world);
        Path tested = tested(world);
        if (Files.exists(tested)) // left by an earlier test whose world is back already
            FileUtils.deleteDirectory(tested.toFile());
        Files.createDirectories(tested.getParent());
        Files.move(world, tested, StandardCopyOption.ATOMIC_MOVE);
        try {
            Files.move(snapshot(world), world, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException e) {
            Files.move(tested, world, StandardCopyOption.ATOMIC_MOVE); // still being tested: Stop can be tried again
            throw e;
        }
        Files.deleteIfExists(world.resolve(ID_FILE));
        FileUtils.deleteQuietly(tested.toFile()); // the world is back: what's left of this goes at the next start
    }

    /** At game start, before any world opens: finishes a restore that was cut short. */
    public static void recover(Path saves) {
        File[] left = saves.resolve(".ron-test").resolve("after").toFile().listFiles();
        if (left == null)
            return;
        for (File tested : left) {
            Path world = saves.resolve(tested.getName());
            try {
                if (!Files.exists(world)) {
                    if (!Files.isDirectory(snapshot(world)))
                        continue; // deleted since: this is the only copy left
                    Files.move(snapshot(world), world, StandardCopyOption.ATOMIC_MOVE);
                    Files.deleteIfExists(world.resolve(ID_FILE));
                    ReignOfNether.LOGGER.info("[EditorTest] put {} back as it was before its test", world);
                }
                FileUtils.deleteDirectory(tested);
            } catch (IOException e) {
                ReignOfNether.LOGGER.error("[EditorTest] could not put {} back from {}", world, snapshot(world), e);
            }
        }
    }

    // only the player hosting the world: Stop has to close and reopen it on their client
    public static void start(ServerPlayer player, Faction faction) {
        MinecraftServer server = player.server;
        String name = player.getName().getString();
        if (!isHost(player)) {
            error(player, "editor.reignofnether.test.host_only");
            return;
        }
        Component refusal = RTSMapInfoServerEvents.playRefusal();
        if (refusal != null) {
            refuse(player, refusal);
            return;
        }
        Path world = world(server);
        Path snapshot = snapshot(world);
        if (isTesting(world)) {
            error(player, "editor.reignofnether.test.already");
            return;
        }
        if (PlayerServerEvents.rtsPlayers.stream().anyMatch(p -> p.faction != Factions.NONE)) {
            error(player, "editor.reignofnether.test.match_running");
            return;
        }
        // the seats as map.json has them now: the first free player seat is the editor's
        StartPosServerEvents.loadPositionsFromMapInfo();
        StartPos seat = StartPosServerEvents.startPoses.stream()
                .filter(sp -> sp.enabled && !sp.mapBot && (sp.playerName.isBlank() || sp.playerName.equals(name)))
                .findFirst().orElse(null);
        if (seat == null) {
            error(player, "editor.reignofnether.test.no_seat");
            return;
        }

        ServerLevel level = server.overworld();
        // what the mod keeps in memory goes to its save data first, as when the world closes
        PlayerServerEvents.saveRTSPlayers();
        BuildingServerEvents.saveBuildings(level);
        BuildingServerEvents.saveNetherZones(level);
        UnitServerEvents.saveGatherTargets(level);
        UnitServerEvents.saveFallenHeroUnits(level);
        ResourcesServerEvents.saveResources(level);
        server.saveEverything(true, true, true);
        // ponytail: copied on the server thread, a short freeze on big worlds; RTS maps are small
        try {
            takeSnapshot(world);
        } catch (IOException e) {
            ReignOfNether.LOGGER.error("[EditorTest] could not copy {} to {}", world, snapshot, e);
            FileUtils.deleteQuietly(part(world, "copying").toFile());
            error(player, "editor.reignofnether.test.snapshot_failed", e.getMessage());
            return;
        }
        ReignOfNether.LOGGER.info("[EditorTest] test match started, world saved to {}", snapshot);
        EditorTestClientboundPacket.testing(player, true);

        // the lobby's start: the editor in their seat, map.json bots in theirs, other seats stay empty
        PlayerServerEvents.resetRTS(false);
        seat.playerName = name;
        seat.faction = seat.fixedFaction != Factions.NONE ? seat.fixedFaction
                : faction == Factions.NONE || faction == Factions.NEUTRAL ? Factions.RANDOM : faction;
        for (StartPos sp : StartPosServerEvents.startPoses) {
            if (!sp.mapBot)
                continue;
            sp.enabled = true;
            StartPosServerEvents.reserveBotPos(sp.pos, Factions.RANDOM, BotDifficulty.NORMAL.ordinal());
            if (!sp.isBot()) // bots can't play here
                sp.enabled = false;
        }
        StartPosServerEvents.syncAll();
        StartPosServerEvents.startGameCountdown(); // ends in StartPosServerEvents' start, RonFiles.matchStart included
        PlayerServerEvents.sendMessageToPlayer(name, "editor.reignofnether.test.started", true);
    }

    private static boolean isHost(ServerPlayer player) {
        return !player.server.isDedicatedServer() && player.server.isSingleplayerOwner(player.getGameProfile());
    }

    // the client shows "Starting..." from the click: a refusal tells it the test isn't coming
    private static void refuse(ServerPlayer player, Component reason) {
        player.sendSystemMessage(SystemMessage.error(reason));
        EditorTestClientboundPacket.testing(player, false);
    }

    private static void error(ServerPlayer player, String key, Object... args) {
        refuse(player, Component.translatable(key, args));
    }
}
