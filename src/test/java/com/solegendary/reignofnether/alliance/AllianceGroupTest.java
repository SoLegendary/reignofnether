package com.solegendary.reignofnether.alliance;

import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.function.BiPredicate;

import static org.junit.jupiter.api.Assertions.*;

class AllianceGroupTest {

    // a - b - c in a chain, d on their own
    private static final BiPredicate<String, String> CHAIN =
            (x, y) -> Set.of("ab", "ba", "bc", "cb").contains(x + y);

    @Test
    void onlyThePlayersLeftDecideTheGroup() {
        assertTrue(AlliancesServerEvents.areAllConnected(Set.of("a", "b", "c"), CHAIN));
        assertTrue(AlliancesServerEvents.areAllConnected(Set.of("a", "b"), CHAIN)); // c is out of the match
        assertFalse(AlliancesServerEvents.areAllConnected(Set.of("a", "c"), CHAIN)); // b, who linked them, is out
        assertFalse(AlliancesServerEvents.areAllConnected(Set.of("a", "b", "d"), CHAIN));
    }

    @Test
    void oneOrNobodyIsAGroup() {
        assertTrue(AlliancesServerEvents.areAllConnected(Set.of("a"), CHAIN));
        assertTrue(AlliancesServerEvents.areAllConnected(Set.of(), CHAIN));
    }
}
