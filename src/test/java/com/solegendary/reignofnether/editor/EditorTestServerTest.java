package com.solegendary.reignofnether.editor;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class EditorTestServerTest {

    @TempDir
    Path saves;
    private Path world;

    @BeforeEach
    void makeWorld() throws IOException {
        world = saves.resolve("My map");
        Files.createDirectories(world.resolve("region"));
        Files.writeString(world.resolve("region/r.mca"), "before");
    }

    private void play() throws IOException {
        Files.writeString(world.resolve("region/r.mca"), "played");
        Files.writeString(world.resolve("added"), "by the test");
    }

    private void assertBack() throws IOException {
        assertEquals("before", Files.readString(world.resolve("region/r.mca")));
        assertFalse(Files.exists(world.resolve("added")));
        assertFalse(EditorTestServer.isTesting(world));
        assertFalse(Files.exists(EditorTestServer.snapshot(world)));
        assertFalse(Files.exists(saves.resolve(".ron-test/after/My map")));
    }

    @Test
    void stopPutsTheWorldBack() throws IOException {
        EditorTestServer.takeSnapshot(world);
        assertTrue(EditorTestServer.isTesting(world));
        play();
        EditorTestServer.restore(world);
        assertBack();
    }

    @Test
    void killedMidCopyIsNotATest() throws IOException {
        Path half = saves.resolve(".ron-test/copying/My map");
        Files.createDirectories(half);
        Files.writeString(half.resolve("leftover"), "");
        assertFalse(EditorTestServer.isTesting(world));
        EditorTestServer.takeSnapshot(world);
        assertFalse(Files.exists(EditorTestServer.snapshot(world).resolve("leftover")));
    }

    @Test
    void killedBetweenTheRenamesIsFinishedAtTheNextStart() throws IOException {
        EditorTestServer.takeSnapshot(world);
        play();
        Files.createDirectories(saves.resolve(".ron-test/after"));
        Files.move(world, saves.resolve(".ron-test/after/My map"));
        EditorTestServer.recover(saves);
        assertBack();
    }

    @Test
    void killedBeforeTheCleanupKeepsTheRestoredWorld() throws IOException {
        Files.createDirectories(saves.resolve(".ron-test/after/My map"));
        EditorTestServer.recover(saves);
        assertBack();
    }

    @Test
    void aSnapshotNeverReplacesAReinstalledMap() throws IOException {
        EditorTestServer.takeSnapshot(world);
        Files.delete(world.resolve("ron-test-id")); // a new folder under the same name has no id
        Files.writeString(world.resolve("region/r.mca"), "reinstalled");
        assertFalse(EditorTestServer.isTesting(world));
        assertThrows(IOException.class, () -> EditorTestServer.restore(world));
        EditorTestServer.takeSnapshot(world); // the old copy is moved aside, not deleted
        EditorTestServer.restore(world);
        assertEquals("reinstalled", Files.readString(world.resolve("region/r.mca")));
        try (var parts = Files.list(saves.resolve(".ron-test"))) {
            assertTrue(parts.anyMatch(p -> p.getFileName().toString().startsWith("stale-") && Files.exists(p.resolve("My map/region/r.mca"))));
        }
    }
}
