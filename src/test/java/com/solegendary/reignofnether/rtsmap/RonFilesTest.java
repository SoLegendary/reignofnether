package com.solegendary.reignofnether.rtsmap;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RonFilesTest {

    @Test
    void commandsAreCountedPerTick() {
        assertEquals(1, RonFiles.spend(10));
        assertEquals(2, RonFiles.spend(10));
        assertEquals(1, RonFiles.spend(11));
    }
}
