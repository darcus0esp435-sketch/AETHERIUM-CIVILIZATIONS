package com.aetherium.civilizations;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class DiplomacyPairTest {
    @Test void pairIsSymmetricAndCanonical() {
        var forward = new DiplomacyService.Pair("north", "south");
        var reverse = new DiplomacyService.Pair("south", "north");
        assertEquals(forward, reverse);
        assertEquals("north", reverse.first());
        assertEquals("south", reverse.second());
    }

    @Test void rejectsSameCivilization() {
        assertThrows(IllegalArgumentException.class, () -> new DiplomacyService.Pair("same", "same"));
    }
}