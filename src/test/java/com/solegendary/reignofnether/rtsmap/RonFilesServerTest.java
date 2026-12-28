package com.solegendary.reignofnether.rtsmap;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RonFilesServerTest {

    @Test
    void onlyPlainRelativePathsAreValid() {
        for (String ok : new String[] { "main", "events/unit_trained/villager", "src/script-1.old" })
            assertTrue(RonFilesServer.isValidPath(ok), ok);
        for (String bad : new String[] { "", "my script", "caf\u00e9", "../main", "a/../b", "a//b", "./a", "a/./b", "/a", "a/" })
            assertFalse(RonFilesServer.isValidPath(bad), bad);
    }
}
