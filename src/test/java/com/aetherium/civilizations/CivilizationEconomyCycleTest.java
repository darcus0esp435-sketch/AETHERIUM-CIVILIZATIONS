package com.aetherium.civilizations;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class CivilizationEconomyCycleTest {
    @Test void productionOffsetsConsumptionAndAddsTreasuryIncome() {
        var result = CivilizationEconomyCycle.advance(100, 0, 0, 50, 10, 0.025, 0.01);
        assertEquals(25, result.foodProduced());
        assertEquals(20, result.foodConsumed());
        assertEquals(5, result.foodAfter());
        assertEquals(10, result.treasuryAfter());
        assertTrue(result.stabilityAfter() > 50);
    }

    @Test void starvationReducesStability() {
        var result = CivilizationEconomyCycle.advance(100, 0, 0, 50, 10, 0, 0);
        assertEquals(0, result.foodAfter());
        assertEquals(48.5, result.stabilityAfter(), 0.0001);
    }

    @Test void offlineCatchupIsCappedAtThirtyDays() {
        var capped = CivilizationEconomyCycle.advance(10, 0, 0, 50, 10000, 0.01, 0.01);
        var thirtyDays = CivilizationEconomyCycle.advance(10, 0, 0, 50, 720, 0.01, 0.01);
        assertEquals(thirtyDays.foodProduced(), capped.foodProduced());
        assertEquals(thirtyDays.treasuryAfter(), capped.treasuryAfter());
    }

    @Test void invalidEconomicInputsAreRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> CivilizationEconomyCycle.advance(-1, 0, 0, 50, 1, 0.1, 0.1));
    }
}
