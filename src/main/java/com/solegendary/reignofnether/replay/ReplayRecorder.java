package com.solegendary.reignofnether.replay;

import com.google.common.hash.HashCode;
import com.google.common.hash.Hashing;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.solegendary.reignofnether.ReignOfNether;
import com.solegendary.reignofnether.chat.TeamChatClientboundPacket;
import io.netty.buffer.Unpooled;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.network.ConnectionProtocol;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.game.*;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import net.minecraft.world.level.ChunkPos;
import net.minecraftforge.registries.RegistryManager;

import javax.annotation.Nullable;
import java.util.*;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.BiConsumer;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * One match being recorded. Every clientbound packet is encoded on the sending thread and buffered for the tick;
 * a packet sent to several players in one tick (same instance, or same bytes) is stored once with all its
 * recipients as a bitmask. At the end of each server tick the buffer is handed to a writer thread, so the tick
 * thread never touches the disk.
 *
 * While the match runs it's written into the world as gzipped segments (packets-<n>.bin.gz) plus state.json, so
 * a server restart resumes the same recording and FogRestore can read the closed segments. When the match ends
 * the segments are joined into a .ronreplay zip, whose packets.bin is a sequence of:
 * int tick, long recipients, int packetId (-1 = camera), int length, bytes.
 */
public class ReplayRecorder {

    public static final String OMNI = "*"; // what a viewer with no fog and endless view distance gets: not a real name
    public static final int SNAPSHOT_BIT = 63; // the start snapshot: seen by no-one in particular
    public static final int CAMERA_ID = -1;
    private static final int MAX_PLAYER_BITS = 63;
    private static final byte[] END = new byte[0];
    private static final String STATE_FILE = "state.json";
    private static final String DIR_PREFIX = "rec-";
    private static final long SNAPSHOT_QUEUED_BYTES = 64L << 20; // the start snapshot waits while this much is unwritten
    private static final long MAX_QUEUED_BYTES = 256L << 20; // a disk that can't keep up ends the recording, not the server
    // folders and files a writer still uses. Not cleared with the world: a writer can outlive its server
    private static final Set<Path> IN_USE = ConcurrentHashMap.newKeySet();
    private static final int ROLL_TICKS = 20 * 60 * 5; // a closed segment survives a crash: at most this much is lost

    // writer thread: close the current segment, save the state, then open the next one unless suspending
    private record Roll(int tick, String headerJson, int maxEntityId, boolean suspend, CompletableFuture<Integer> done) { }

    // only ever about the receiving player's own client (their inventory, their camera, their chunk loading...),
    // or private: in a match normal chat goes through TeamChat, so vanilla player chat is only /msg and the like.
    // Playback drops these too, since a shared replay file can hold anything
    static final Set<Class<?>> IGNORED = Set.of(
            ClientboundPlayerChatPacket.class,
            ClientboundLoginPacket.class, ClientboundRespawnPacket.class, ClientboundKeepAlivePacket.class,
            ClientboundPingPacket.class, ClientboundDisconnectPacket.class, ClientboundPlayerPositionPacket.class,
            ClientboundPlayerAbilitiesPacket.class, ClientboundSetHealthPacket.class, ClientboundSetExperiencePacket.class,
            ClientboundSetCarriedItemPacket.class, ClientboundContainerSetContentPacket.class,
            ClientboundContainerSetSlotPacket.class, ClientboundContainerSetDataPacket.class,
            ClientboundContainerClosePacket.class, ClientboundOpenScreenPacket.class, ClientboundOpenBookPacket.class,
            ClientboundOpenSignEditorPacket.class, ClientboundHorseScreenOpenPacket.class,
            ClientboundMerchantOffersPacket.class, ClientboundSetCameraPacket.class,
            ClientboundSetChunkCacheCenterPacket.class, ClientboundSetChunkCacheRadiusPacket.class,
            ClientboundSetSimulationDistancePacket.class, ClientboundForgetLevelChunkPacket.class,
            ClientboundCommandsPacket.class, ClientboundUpdateRecipesPacket.class, ClientboundRecipePacket.class,
            ClientboundUpdateTagsPacket.class, ClientboundUpdateAdvancementsPacket.class,
            ClientboundSelectAdvancementsTabPacket.class, ClientboundCooldownPacket.class,
            ClientboundAwardStatsPacket.class, ClientboundResourcePackPacket.class, ClientboundServerDataPacket.class,
            ClientboundCommandSuggestionsPacket.class, ClientboundTabListPacket.class,
            ClientboundCustomChatCompletionsPacket.class, ClientboundPlayerCombatEnterPacket.class,
            ClientboundPlayerCombatEndPacket.class, ClientboundPlayerCombatKillPacket.class,
            ClientboundPlayerLookAtPacket.class, ClientboundBlockChangedAckPacket.class,
            ClientboundSetDefaultSpawnPositionPacket.class, ClientboundDeleteChatPacket.class,
            ClientboundDisguisedChatPacket.class, ClientboundSetTitleTextPacket.class,
            ClientboundSetSubtitleTextPacket.class, ClientboundSetTitlesAnimationPacket.class,
            ClientboundClearTitlesPacket.class, ClientboundSetActionBarTextPacket.class,
            ClientboundChangeDifficultyPacket.class, ClientboundUpdateEnabledFeaturesPacket.class,
            ClientboundPlaceGhostRecipePacket.class, ClientboundTagQueryPacket.class, ClientboundMoveVehiclePacket.class
    );
    private static final int CHAT_ID = ReplayHeader.currentPacketIds().entrySet().stream()
            .filter(e -> e.getValue().equals(TeamChatClientboundPacket.class.getName()))
            .mapToInt(Map.Entry::getKey).findFirst().orElse(-1);
    private static final Set<ClientboundGameEventPacket.Type> WEATHER = Set.of(
            ClientboundGameEventPacket.START_RAINING, ClientboundGameEventPacket.STOP_RAINING,
            ClientboundGameEventPacket.RAIN_LEVEL_CHANGE, ClientboundGameEventPacket.THUNDER_LEVEL_CHANGE);

    private record Key(int id, ByteBuffer data) { }

    private static class Entry {
        final int id;
        final byte[] bytes;
        final int index;
        long mask;

        Entry(int id, byte[] bytes, long mask, int index) {
            this.id = id;
            this.bytes = bytes;
            this.mask = mask;
            this.index = index;
        }
    }

    public ReplayHeader header = new ReplayHeader();
    public final Path target;
    public final Path dir;
    public final boolean resumed;
    public int resumedMaxEntityId = 0; // the last session's entity ids, which playback has to drop on resume
    private final Path part;
    private final BiConsumer<ReplayRecorder, Path> onWritten;
    private final BlockingQueue<Object> queue = new LinkedBlockingQueue<>(); // blocks, Rolls, END or an IOException to fail with
    private final AtomicLong queuedBytes = new AtomicLong();
    private final Thread writer;
    private int segments = 0; // closed segments; the writer's own after the constructor
    private volatile String headerJson = null;
    private volatile boolean failed = false;

    private int tick = 0;
    private int lastRollTick = 0;
    private final List<Entry> entries = new ArrayList<>();
    private final IdentityHashMap<Packet<?>, Entry> byInstance = new IdentityHashMap<>();
    private final Map<Key, Entry> byContent = new HashMap<>();
    private final int[] lastIndex = new int[64]; // per recipient: their last entry this tick, so merging never reorders
    private final int[] cameraTick = new int[64]; // per recipient: last tick a camera was kept, one per tick at most
    private final Map<String, Integer> bits = new HashMap<>();
    private final Map<Long, HashCode> lastChunks = new HashMap<>(); // fog of war resends chunks a lot, mostly unchanged

    public static Path segment(Path dir, int index) {
        return dir.resolve("packets-" + index + ".bin.gz");
    }

    /** A folder in root for a new recording. */
    public static Path newDir(Path root) {
        return root.resolve(DIR_PREFIX + System.currentTimeMillis());
    }

    // each recording has its own folder in root; older versions recorded into root itself
    private static List<Path> recordings(Path root) {
        List<Path> dirs = new ArrayList<>(List.of(root));
        if (Files.isDirectory(root)) {
            try (var files = Files.list(root)) {
                files.filter(f -> f.getFileName().toString().startsWith(DIR_PREFIX)).forEach(dirs::add);
            } catch (IOException e) {
                ReignOfNether.LOGGER.warn("[Replay] couldn't list the recordings in {}", root, e);
            }
        }
        dirs.removeIf(IN_USE::contains);
        return dirs;
    }

    /** The recording a restart left paused, or null. */
    @Nullable
    public static Path findPaused(Path root) {
        return recordings(root).stream().filter(ReplayRecorder::canResume)
                .max(Comparator.comparingLong(d -> d.resolve(STATE_FILE).toFile().lastModified())).orElse(null);
    }

    /** Every recording but keep and the ones still being written, which clean up after themselves. */
    public static void deleteRecordings(Path root, @Nullable Path keep) {
        for (Path dir : recordings(root))
            if (!dir.equals(keep))
                deleteRecording(dir);
    }

    public static boolean isInUse(Path path) {
        return IN_USE.contains(path);
    }

    /** The segments and state; not the snapshot, which ReplaySnapshot clears with the match. */
    private static void deleteRecording(Path dir) {
        if (!Files.isDirectory(dir))
            return;
        try (var files = Files.list(dir)) {
            for (Path f : (Iterable<Path>) files::iterator) {
                String name = f.getFileName().toString();
                if (name.startsWith(STATE_FILE) || name.startsWith("packets-"))
                    Files.deleteIfExists(f);
            }
            if (dir.getFileName().toString().startsWith(DIR_PREFIX))
                Files.deleteIfExists(dir);
        } catch (IOException e) {
            ReignOfNether.LOGGER.warn("[Replay] couldn't clear the recording in {}", dir, e);
        }
    }

    public static boolean canResume(Path dir) {
        return Files.isRegularFile(dir.resolve(STATE_FILE));
    }

    /**
     * Records into dir, resuming what's there if canResume, and at the match end saves the replay to target.
     * onWritten gets this and the saved file, or null if it couldn't be saved; called on the writer thread, or
     * from finish if the recording had already failed.
     */
    public ReplayRecorder(Path dir, Path target, BiConsumer<ReplayRecorder, Path> onWritten) throws IOException {
        this.dir = dir;
        this.target = target;
        this.part = target.resolveSibling(target.getFileName() + ".part");
        this.onWritten = onWritten;
        this.resumed = canResume(dir) && loadState();
        if (!resumed) {
            deleteRecording(dir);
            Files.createDirectories(dir);
            header.date = System.currentTimeMillis();
        }
        Files.createDirectories(target.getParent());
        Arrays.fill(lastIndex, -1);

        byte[] registries = registrySnapshot();
        writer = new Thread(() -> {
            try {
                write(registries);
            } finally {
                IN_USE.remove(dir);
                IN_USE.remove(part);
                IN_USE.remove(target);
            }
        }, "RoN replay writer");
        writer.setDaemon(false); // a dedicated server shutting down waits for the replay to be saved
        IN_USE.addAll(List.of(dir, part, target));
        writer.start();
    }

    // @return false if the state is damaged: the match is recorded afresh from here
    private boolean loadState() {
        try {
            JsonObject state = JsonParser.parseString(Files.readString(dir.resolve(STATE_FILE))).getAsJsonObject();
            int savedTick = state.get("tick").getAsInt();
            int savedSegments = state.get("segments").getAsInt();
            int savedMaxEntityId = state.get("maxEntityId").getAsInt();
            ReplayHeader saved = new Gson().fromJson(state.get("header"), ReplayHeader.class);
            if (saved == null)
                throw new IOException("no header");
            saved.validate();
            for (int i = 0; i < savedSegments; i++)
                if (!Files.isRegularFile(segment(dir, i)))
                    throw new IOException("segment " + i + " is missing");
            tick = lastRollTick = savedTick;
            segments = savedSegments;
            resumedMaxEntityId = savedMaxEntityId;
            header = saved;
            for (int i = 0; i < header.recipients.size(); i++)
                bits.put(header.recipients.get(i), i);
            return true;
        } catch (IOException | RuntimeException e) {
            ReignOfNether.LOGGER.warn("[Replay] can't resume the recording in {}, starting a new one", dir, e);
            return false;
        }
    }

    // in one move, so a crash leaves the old state or the new one, never half of it
    private void saveState(Roll roll) throws IOException {
        JsonObject state = new JsonObject();
        state.addProperty("tick", roll.tick);
        state.addProperty("segments", segments);
        state.addProperty("maxEntityId", roll.maxEntityId);
        state.add("header", JsonParser.parseString(roll.headerJson));
        Path tmp = dir.resolve(STATE_FILE + ".tmp");
        Files.writeString(tmp, state.toString(), StandardCharsets.UTF_8);
        Files.move(tmp, dir.resolve(STATE_FILE), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
    }

    // the writer thread
    private void write(byte[] registries) {
        OutputStream out = null;
        try {
            out = openSegment();
            while (true) {
                Object item = queue.take();
                if (item instanceof IOException e)
                    throw e;
                if (item instanceof Roll roll) {
                    out.close();
                    out = null;
                    segments++;
                    saveState(roll);
                    roll.done.complete(segments);
                    if (roll.suspend)
                        return;
                    out = openSegment();
                    continue;
                }
                byte[] block = (byte[]) item;
                if (block == END)
                    break;
                out.write(block);
                queuedBytes.addAndGet(-block.length);
            }
            Files.deleteIfExists(dir.resolve(STATE_FILE)); // the match is over: never resume it
            out.close();
            out = null;
            segments++;
            try (ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(part))) {
                zip.putNextEntry(new ZipEntry(ReplayHeader.PACKETS_ENTRY));
                for (int i = 0; i < segments; i++)
                    try (InputStream in = openSegmentForRead(dir, i)) {
                        in.transferTo(zip);
                    }
                zip.closeEntry();
                zip.putNextEntry(new ZipEntry(ReplayHeader.HEADER_ENTRY));
                zip.write(headerJson.getBytes(StandardCharsets.UTF_8));
                zip.closeEntry();
                zip.putNextEntry(new ZipEntry(ReplayHeader.REGISTRIES_ENTRY));
                zip.write(registries);
                zip.closeEntry();
            }
            Files.move(part, target, StandardCopyOption.REPLACE_EXISTING);
        } catch (Throwable e) { // an OutOfMemoryError too: nobody else would notice a dead writer
            failed = true;
            for (Object item; (item = queue.poll()) != null; )
                if (item instanceof Roll roll)
                    roll.done.completeExceptionally(e);
            ReignOfNether.LOGGER.error("[Replay] failed to write {}", dir, e);
            try {
                if (out != null) out.close();
            } catch (IOException ignored) { }
            if (headerJson != null) // the match is over; otherwise a restart can still resume the last state
                deleteRecording(dir);
            onWritten.accept(this, null);
            return;
        }
        deleteRecording(dir);
        ReignOfNether.LOGGER.info("[Replay] saved {}", target);
        onWritten.accept(this, target);
    }

    private OutputStream openSegment() throws IOException {
        return new GZIPOutputStream(new BufferedOutputStream(Files.newOutputStream(segment(dir, segments)), 1 << 16), 1 << 16);
    }

    public static InputStream openSegmentForRead(Path dir, int index) throws IOException {
        return new GZIPInputStream(new BufferedInputStream(Files.newInputStream(segment(dir, index)), 1 << 16), 1 << 16);
    }

    public int tick() {
        return tick;
    }

    /** A packet sent to this player. */
    public synchronized void record(String playerName, Packet<?> packet) {
        if (failed)
            return;
        if (packet instanceof ClientboundBundlePacket bundle) {
            for (Packet<?> p : bundle.subPackets())
                record(playerName, p);
            return;
        }
        if (IGNORED.contains(packet.getClass()))
            return;
        // other mods' channels can carry per-player secrets (voice chat keys...): only ours and Forge's entity spawns
        if (packet instanceof ClientboundCustomPayloadPacket cp && !cp.getIdentifier().getNamespace().equals(ReignOfNether.MOD_ID)
                && !cp.getIdentifier().toString().equals("fml:play"))
            return;
        // chat isn't saved: a replay is a file anyone can be sent. Pings and the like still are
        if (packet instanceof ClientboundCustomPayloadPacket cp && cp.getIdentifier().getNamespace().equals(ReignOfNether.MOD_ID)
                && cp.getData().getUnsignedByte(0) == CHAT_ID)
            return;
        if (packet instanceof ClientboundGameEventPacket ge && !WEATHER.contains(ge.getEvent()))
            return;
        int bit = bit(playerName);
        Entry e = byInstance.get(packet);
        if (e != null && canMerge(e, bit)) {
            merge(e, bit);
            return;
        }
        byte[] bytes = encode(packet);
        if (bytes == null || unchangedChunk(packet, bytes))
            return;
        int id = ConnectionProtocol.PLAY.getPacketId(PacketFlow.CLIENTBOUND, packet);
        Key key = new Key(id, ByteBuffer.wrap(bytes));
        e = byContent.get(key);
        if (e != null && canMerge(e, bit)) {
            merge(e, bit);
            byInstance.put(packet, e);
            return;
        }
        e = add(id, bytes, 1L << bit);
        lastIndex[bit] = e.index;
        byInstance.put(packet, e);
        byContent.put(key, e);
    }

    /** Part of the start snapshot, as if seen by the players in mask (SNAPSHOT_BIT for nobody in particular). */
    public synchronized void recordSnapshot(Packet<?> packet, long mask) {
        if (packet instanceof ClientboundBundlePacket bundle) {
            for (Packet<?> p : bundle.subPackets())
                recordSnapshot(p, mask);
            return;
        }
        if (byInstance.containsKey(packet)) // a capture broadcast reaches every connection
            return;
        byte[] bytes = encode(packet);
        if (bytes != null && !unchangedChunk(packet, bytes))
            byInstance.put(packet, add(ConnectionProtocol.PLAY.getPacketId(PacketFlow.CLIENTBOUND, packet), bytes, mask));
    }

    // playback keeps every chunk it was given, so a chunk identical to the last one recorded adds nothing
    private boolean unchangedChunk(Packet<?> packet, byte[] bytes) {
        if (!(packet instanceof ClientboundLevelChunkWithLightPacket c))
            return false;
        HashCode hash = Hashing.murmur3_128().hashBytes(bytes);
        return hash.equals(lastChunks.put(ChunkPos.asLong(c.getX(), c.getZ()), hash));
    }

    // packets name blocks, entity types and items by number, and each world numbers modded ones its own way
    private static byte[] registrySnapshot() {
        CompoundTag tag = new CompoundTag();
        RegistryManager.ACTIVE.takeSnapshot(true).forEach((key, snapshot) -> tag.put(key.toString(), snapshot.write()));
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try {
            NbtIo.writeCompressed(tag, out);
        } catch (IOException ignored) { } // in memory
        return out.toByteArray();
    }

    public synchronized void recordCamera(String playerName, float x, float z, float zoom, float rot) {
        ByteBuffer b = ByteBuffer.allocate(16).putFloat(x).putFloat(z).putFloat(zoom).putFloat(rot);
        int bit = bit(playerName);
        if (cameraTick[bit] == tick + 1)
            return;
        cameraTick[bit] = tick + 1;
        lastIndex[bit] = add(CAMERA_ID, b.array(), 1L << bit).index;
    }

    public synchronized long maskOf(String playerName) {
        return 1L << bit(playerName);
    }

    /** -1 if nothing was ever recorded for this player. */
    public synchronized int bitOf(String playerName) {
        Integer bit = bits.get(playerName);
        return bit == null ? -1 : bit;
    }

    public boolean failed() {
        return failed;
    }

    /** Whether the writer keeps up well enough to be handed more of the start snapshot. */
    public boolean hasRoom() {
        return queuedBytes.get() < SNAPSHOT_QUEUED_BYTES;
    }

    /** Hands this tick's packets to the writer. */
    public synchronized void endTick(int maxEntityId) {
        flush();
        tick++;
        if (tick - lastRollTick >= ROLL_TICKS)
            roll(maxEntityId);
    }

    /** Closes the current segment. @return the number of closed segments, once everything recorded so far is in them */
    public synchronized CompletableFuture<Integer> roll(int maxEntityId) {
        return queueRoll(maxEntityId, false);
    }

    /** The server is stopping mid-match: close the segment and keep the state, so the next session resumes it. */
    public synchronized void suspend(int maxEntityId) {
        flush();
        queueRoll(maxEntityId, true);
    }

    /** Waits for the writer to be done, at most this long: a world reopened right away needs its state. */
    public void awaitWriter(long millis) {
        try {
            writer.join(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private CompletableFuture<Integer> queueRoll(int maxEntityId, boolean suspend) {
        CompletableFuture<Integer> done = new CompletableFuture<>();
        if (failed) {
            done.completeExceptionally(new IOException("replay recording failed"));
            return done;
        }
        flush();
        lastRollTick = tick;
        queue.add(new Roll(tick, header.toJson(), maxEntityId, suspend, done));
        return done;
    }

    /** Hands what's buffered so far to the writer, still in this tick (the start snapshot is big). */
    public synchronized void flush() {
        if (!entries.isEmpty() && !failed) {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            try (DataOutputStream out = new DataOutputStream(bytes)) {
                for (Entry e : entries) {
                    out.writeInt(tick);
                    out.writeLong(e.mask);
                    out.writeInt(e.id);
                    out.writeInt(e.bytes.length);
                    out.write(e.bytes);
                }
            } catch (IOException ignored) { } // in memory
            byte[] block = bytes.toByteArray();
            queue.add(block);
            if (queuedBytes.addAndGet(block.length) > MAX_QUEUED_BYTES) {
                failed = true;
                queue.add(new IOException("the disk can't keep up with the recording"));
            }
        }
        entries.clear();
        byInstance.clear();
        byContent.clear();
        Arrays.fill(lastIndex, -1);
    }

    /** Writes the header and closes the file on the writer thread. */
    public synchronized void finish() {
        flush();
        tick++;
        header.durationTicks = tick;
        headerJson = header.toJson();
        queue.add(END);
        if (failed) { // the writer may be gone already
            deleteRecording(dir);
            onWritten.accept(this, null);
        }
    }

    private int bit(String name) {
        return bits.computeIfAbsent(name, n -> {
            // ponytail: past 63 players everyone else shares the last bit; add a wider mask if that ever matters
            if (header.recipients.size() < MAX_PLAYER_BITS)
                header.recipients.add(n);
            return header.recipients.size() - 1;
        });
    }

    private boolean canMerge(Entry e, int bit) {
        return (e.mask & (1L << bit)) == 0 && e.index > lastIndex[bit];
    }

    private void merge(Entry e, int bit) {
        e.mask |= 1L << bit;
        lastIndex[bit] = e.index;
    }

    private Entry add(int id, byte[] bytes, long mask) {
        Entry e = new Entry(id, bytes, mask, entries.size());
        entries.add(e);
        return e;
    }

    private static boolean warnedEncode = false;

    private static byte[] encode(Packet<?> packet) {
        if (ConnectionProtocol.PLAY.getPacketId(PacketFlow.CLIENTBOUND, packet) < 0)
            return null;
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        try {
            packet.write(buf);
            byte[] bytes = new byte[buf.readableBytes()];
            buf.readBytes(bytes);
            return bytes;
        } catch (Exception e) {
            if (!warnedEncode) {
                warnedEncode = true;
                ReignOfNether.LOGGER.warn("[Replay] could not encode {}, skipping packets like it", packet.getClass().getName(), e);
            }
            return null;
        } finally {
            buf.release();
        }
    }
}
