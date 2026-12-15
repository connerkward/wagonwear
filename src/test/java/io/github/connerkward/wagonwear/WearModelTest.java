package io.github.connerkward.wagonwear;

import static org.junit.jupiter.api.Assertions.*;

import io.github.connerkward.wagonwear.WearModel.State;
import org.junit.jupiter.api.Test;

class WearModelTest {
    @Test void accruesDistanceOverBlocksPerPoint() {
        assertEquals(10f, WearModel.accrue(0f, 600, 1.0, 1.0, 60), 1e-4);
    }

    @Test void roadsWearSlowerThanOffRoad() {
        float road = WearModel.accrue(0f, 600, 0.5, 1.0, 60);
        float rough = WearModel.accrue(0f, 600, 1.0, 1.0, 60);
        assertTrue(road < rough);
        assertEquals(5f, road, 1e-4);
    }

    @Test void loadMultipliesWear() {
        double load = WearModel.loadMultiplier(4, 0.1, 1.0);
        assertEquals(1.4, load, 1e-9);
        assertEquals(14f, WearModel.accrue(0f, 600, 1.0, load, 60), 1e-4);
    }

    @Test void loadIsCapped() {
        assertEquals(1.5, WearModel.loadMultiplier(50, 0.1, 0.5), 1e-9);
        assertEquals(1.0, WearModel.loadMultiplier(-3, 0.1, 0.5), 1e-9);
    }

    @Test void wearClampsAtBroken() {
        assertEquals(WearModel.MAX_WEAR, WearModel.accrue(99f, 100000, 1.0, 1.0, 60), 0f);
        assertEquals(State.BROKEN, WearModel.state(WearModel.accrue(99f, 100000, 1.0, 1.0, 60)));
    }

    @Test void zeroOrNegativeInputsDoNotChangeWear() {
        assertEquals(30f, WearModel.accrue(30f, 0, 1.0, 1.0, 60), 0f);
        assertEquals(30f, WearModel.accrue(30f, -5, 1.0, 1.0, 60), 0f);
        assertEquals(30f, WearModel.accrue(30f, 100, 1.0, 1.0, 0), 0f);
    }

    @Test void stateBoundaries() {
        assertEquals(State.SOUND, WearModel.state(0f));
        assertEquals(State.SOUND, WearModel.state(39.9f));
        assertEquals(State.WORN, WearModel.state(40f));
        assertEquals(State.WORN, WearModel.state(74.9f));
        assertEquals(State.DAMAGED, WearModel.state(75f));
        assertEquals(State.DAMAGED, WearModel.state(99.9f));
        assertEquals(State.BROKEN, WearModel.state(100f));
    }

    @Test void conditionPercentIsInverseOfWear() {
        assertEquals(100, WearModel.conditionPercent(0f));
        assertEquals(58, WearModel.conditionPercent(42f));
        assertEquals(0, WearModel.conditionPercent(100f));
    }
}
