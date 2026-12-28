package com.solegendary.reignofnether.mappack;

import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.util.DirectoryLock;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraftforge.server.ServerLifecycleHooks;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.channels.OverlappingFileLockException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.Set;
import java.util.zip.CRC32;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Downloads the official map pack and adds its worlds to the singleplayer list.
 * The website redirects this address to the current pack, so a new pack needs no mod update.
 * Downloading again is the update check: maps whose files changed since they were installed are replaced,
 * keeping the old folder as a backup when it was played in or edited.
 */
public final class MapPack {

    private MapPack() { }

    public static final String URL = "https://reignofnether.net/download/mappack";
    /** In saves: what was installed. In each installed world: the version of the pack map it is, so a player's own world never counts. */
    /** The tutorial is one of the pack's maps, this world folder; the title screen's Tutorial button plays it. */
    public static final String TUTORIAL = "[1p] Tutorial";
    private static final String MARKER = ".ron-mappack";
    // the pack is ~250 MB zipped; these only stop a broken or hostile download from filling the disk
    static final long MAX_DOWNLOAD = 1L << 30, MAX_EXTRACTED = 4L << 30;
    static final int MAX_ENTRIES = 100_000;

    /** The world folders map pack downloads installed (empty when it was never downloaded here). */
    public static Set<String> installedWorlds() {
        Path saves = saves();
        Set<String> worlds = readMarker(saves).keySet();
        // a player's own world that took the name of a pack map they deleted
        worlds.removeIf(w -> Files.exists(saves.resolve(w)) && !Files.exists(saves.resolve(w).resolve(MARKER))
                && !Files.exists(saves.resolve(w).resolve("rtsmap.json")));
        return worlds;
    }

    /** What the last download changed: maps added, maps replaced by a newer version, and outdated ones left alone because they're open. */
    record Result(int added, int updated, int open) { }

    /** World folder -> version of the pack map in it, one "name<tab>version" line each (older installs have no version). */
    static Map<String, String> readMarker(Path saves) {
        Map<String, String> worlds = new LinkedHashMap<>();
        try {
            for (String line : Files.readAllLines(saves.resolve(MARKER))) {
                int tab = line.indexOf('\t');
                if (!line.isBlank())
                    worlds.put(tab < 0 ? line : line.substring(0, tab), tab < 0 ? "" : line.substring(tab + 1));
            }
        } catch (Exception ignored) { }
        return worlds;
    }

    static void writeMarker(Path saves, Map<String, String> worlds) throws IOException {
        Files.write(saves.resolve(MARKER), worlds.entrySet().stream().map(e -> e.getKey() + "\t" + e.getValue()).toList());
    }

    public enum State { MISSING, DOWNLOADING, INSTALLED, FAILED }

    private static volatile State state;
    private static volatile float progress; // 0..1 while downloading, -1 while installing
    private static volatile String error = "";
    private static volatile Result result;

    public static State state() {
        if (state == null) {
            // ponytail: only an in-game install is detected, worlds copied in by hand show as missing;
            // match save folder names against the pack's if that confuses players
            Path marker = saves().resolve(MARKER);
            state = Files.exists(marker) ? State.INSTALLED : State.MISSING;
        }
        return state;
    }

    public static float progress() { return progress; }
    public static String error() { return error; }
    /** Added, replaced and skipped (open) map counts from this launch's last download, or null. */
    public static int[] result() { return result == null ? null : new int[] { result.added(), result.updated(), result.open() }; }

    private static Path saves() {
        return Minecraft.getInstance().getLevelSource().getBaseDir();
    }

    // ponytail: checking downloads the whole pack (~250 MB); compare the response's ETag first if that annoys players
    public static void download() {
        if (state() == State.DOWNLOADING)
            return;
        state = State.DOWNLOADING;
        progress = 0;
        Path saves = saves();
        Path part = Minecraft.getInstance().gameDirectory.toPath().resolve("ron-mappack.zip.part");
        Util.backgroundExecutor().execute(() -> {
            try {
                HttpClient client = HttpClient.newBuilder()
                        .followRedirects(HttpClient.Redirect.NORMAL)
                        .connectTimeout(Duration.ofSeconds(15)).build();
                HttpResponse<InputStream> res = client.send(HttpRequest.newBuilder(URI.create(URL)).build(),
                        HttpResponse.BodyHandlers.ofInputStream());
                if (res.statusCode() != 200)
                    throw new IOException("Server answered " + res.statusCode());
                long total = res.headers().firstValueAsLong("Content-Length").orElse(-1);
                try (InputStream in = res.body(); OutputStream out = Files.newOutputStream(part)) {
                    byte[] buf = new byte[64 * 1024];
                    long done = 0;
                    for (int n; (n = in.read(buf)) > 0; ) {
                        out.write(buf, 0, n);
                        done += n;
                        if (done > MAX_DOWNLOAD)
                            throw new IOException("Map pack download is too big");
                        if (total > 0)
                            progress = (float) done / total;
                    }
                }
                progress = -1;
                Map<String, String> worlds = readMarker(saves);
                Result r = extract(part, saves, worlds);
                writeMarker(saves, worlds);
                result = r;
                state = State.INSTALLED;
            } catch (Exception e) {
                error = e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName();
                state = State.FAILED;
            } finally {
                try {
                    Files.deleteIfExists(part);
                } catch (IOException ignored) { }
            }
        });
    }

    /**
     * Copies every world in the zip (a folder holding a level.dat) into saves, under its folder name.
     * A pack map installed before is replaced when the pack has a new version of it, unless it is open; if its files
     * changed since the install, the old folder stays as "name (backup date)". A player's own world is never touched:
     * a pack map with its name goes next to it as "name (map pack)".
     * Updates {@code installed} with the version of every pack map in place.
     */
    static Result extract(Path zip, Path saves, Map<String, String> installed) throws IOException {
        Path base = saves.toAbsolutePath().normalize();
        int added = 0, updated = 0, open = 0;
        try (ZipFile file = new ZipFile(zip.toFile())) {
            if (file.size() > MAX_ENTRIES)
                throw new IOException("Too many files in map pack");
            long[] budget = { MAX_EXTRACTED };
            List<String> roots = new ArrayList<>();
            for (ZipEntry e : Collections.list(file.entries())) {
                String name = e.getName();
                if (name.equals("level.dat") || name.endsWith("/level.dat"))
                    roots.add(name.substring(0, name.length() - "level.dat".length()));
            }
            // a level.dat further down a world (a backup folder, say) is part of that world
            roots.removeIf(r -> roots.stream().anyMatch(o -> !o.equals(r) && r.startsWith(o)));

            for (String root : roots) {
                String world = root.isEmpty() ? "Map pack" : Path.of(root).getFileName().toString();
                if (Files.exists(base.resolve(world)) && packVersion(base.resolve(world), installed.get(world)) == null) {
                    installed.remove(world);
                    world += " (map pack)";
                }
                Path dest = base.resolve(world).normalize();
                if (!base.equals(dest.getParent()))
                    throw new IOException("Bad world name in map pack: " + world);
                String version = version(file, root);
                boolean exists = Files.exists(dest);
                String current = exists ? packVersion(dest, installed.get(world)) : null;
                if (exists && (current == null || version.equals(current))) {
                    if (current != null)
                        installed.put(world, version); // maybe from an install that failed further on
                    continue;
                }
                // unpacked next to it and moved in at the end, so a failed install leaves no half world behind
                Path tmp = base.resolve(".ron-mappack-tmp");
                deleteTree(tmp);
                try {
                    for (ZipEntry e : Collections.list(file.entries())) {
                        if (!e.getName().startsWith(root))
                            continue;
                        Path target = tmp.resolve(e.getName().substring(root.length())).normalize();
                        if (!target.startsWith(tmp))
                            throw new IOException("Bad path in map pack: " + e.getName());
                        if (e.isDirectory()) {
                            Files.createDirectories(target);
                        } else {
                            Files.createDirectories(target.getParent());
                            try (InputStream in = file.getInputStream(e); OutputStream out = Files.newOutputStream(target)) {
                                copy(in, out, budget);
                            }
                        }
                    }
                    Files.writeString(tmp.resolve(MARKER), version);
                    if (exists && isOpen(dest)) {
                        open++;
                        continue;
                    }
                    if (exists)
                        replace(base, dest, tmp, !current.equals(version(dest)));
                    else
                        Files.move(tmp, dest);
                } finally {
                    deleteTree(tmp);
                }
                installed.put(world, version);
                if (exists)
                    updated++;
                else
                    added++;
            }
        }
        return new Result(added, updated, open);
    }

    /** The version of the pack map in this folder ("" = unknown), or null when it isn't one but a player's own world. */
    private static String packVersion(Path world, String recorded) throws IOException {
        Path marker = world.resolve(MARKER);
        if (Files.isRegularFile(marker))
            return Files.readString(marker).trim();
        // installed before maps carried their own marker: only an untouched one can be told from a player's world
        return recorded == null || recorded.isEmpty() || recorded.equals(version(world)) ? recorded : null;
    }

    /** Whether a world is being played or edited, by this game or another. */
    private static boolean isOpen(Path world) throws IOException {
        // asked first: checking the lock file of a world this very process has open would drop its lock
        var server = ServerLifecycleHooks.getCurrentServer();
        if (server != null && server.getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize().equals(world))
            return true;
        try {
            return DirectoryLock.isLocked(world);
        } catch (OverlappingFileLockException e) {
            return true;
        }
    }

    /** Swaps the new world in, putting the old one back if that fails. A changed old world is kept as a backup. */
    private static void replace(Path base, Path dest, Path tmp, boolean changed) throws IOException {
        Path old = base.resolve(".ron-mappack-old");
        if (changed) {
            String name = dest.getFileName() + " (backup " + LocalDate.now() + ")";
            old = base.resolve(name);
            for (int i = 2; Files.exists(old); i++)
                old = base.resolve(name + " (" + i + ")");
        } else {
            deleteTree(old);
        }
        Files.move(dest, old);
        try {
            Files.move(tmp, dest);
        } catch (IOException e) {
            Files.move(old, dest);
            throw e;
        }
        if (!changed)
            deleteTree(old);
    }

    /** A checksum of a world's file names, sizes and CRCs: changes whenever the pack ships a different version of it. */
    private static String version(ZipFile file, String root) {
        TreeMap<String, String> files = new TreeMap<>();
        file.stream().filter(e -> !e.isDirectory() && e.getName().startsWith(root))
                .forEach(e -> files.put(e.getName().substring(root.length()), e.getSize() + ":" + e.getCrc()));
        return version(files);
    }

    /** The same checksum of a world folder: equals the installed version until the world is played in or edited. */
    private static String version(Path world) throws IOException {
        TreeMap<String, String> files = new TreeMap<>();
        try (var walk = Files.walk(world)) {
            for (Path p : walk.filter(Files::isRegularFile).toList()) {
                String name = world.relativize(p).toString().replace('\\', '/');
                if (name.equals(MARKER))
                    continue;
                CRC32 crc = new CRC32();
                try (InputStream in = Files.newInputStream(p)) {
                    byte[] buf = new byte[64 * 1024];
                    for (int n; (n = in.read(buf)) > 0; )
                        crc.update(buf, 0, n);
                }
                files.put(name, Files.size(p) + ":" + crc.getValue());
            }
        }
        return version(files);
    }

    private static String version(TreeMap<String, String> files) {
        CRC32 crc = new CRC32();
        files.forEach((name, sizeAndCrc) -> crc.update((name + ":" + sizeAndCrc + "\n").getBytes()));
        return Long.toHexString(crc.getValue());
    }

    private static void copy(InputStream in, OutputStream out, long[] budget) throws IOException {
        byte[] buf = new byte[64 * 1024];
        for (int n; (n = in.read(buf)) > 0; ) {
            if ((budget[0] -= n) < 0)
                throw new IOException("Map pack is too big");
            out.write(buf, 0, n);
        }
    }

    private static void deleteTree(Path dir) throws IOException {
        if (!Files.exists(dir))
            return;
        try (var walk = Files.walk(dir)) {
            for (Path p : walk.sorted(Comparator.reverseOrder()).toList())
                Files.delete(p);
        }
    }
}
