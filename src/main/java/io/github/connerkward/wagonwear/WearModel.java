package io.github.connerkward.wagonwear;

/** Pure wear arithmetic — no Minecraft types, so it is unit-testable. Wear is 0 (new wheel) .. 100 (broken). */
public final class WearModel {
    public static final float MAX_WEAR = 100f;

    public enum State { SOUND, WORN, DAMAGED, BROKEN }

    private WearModel() {}

    /** Wear after travelling {@code dist} blocks. Result is clamped to [0, MAX_WEAR]. */
    public static float accrue(float wear, double dist, double terrainMult, double loadMult, double blocksPerPoint) {
        if (dist <= 0 || blocksPerPoint <= 0) return clamp(wear);
        return clamp(wear + (float) (dist * terrainMult * loadMult / blocksPerPoint));
    }

    /** SOUND below 40 wear, WORN below 75, DAMAGED below 100, BROKEN at 100. */
    public static State state(float wear) {
        if (wear >= MAX_WEAR) return State.BROKEN;
        if (wear >= 75f) return State.DAMAGED;
        if (wear >= 40f) return State.WORN;
        return State.SOUND;
    }

    /** Heavier loads wear faster: +perPassenger per rider, never above 1 + cap. */
    public static double loadMultiplier(int passengers, double perPassenger, double cap) {
        return 1.0 + Math.min(Math.max(0, passengers) * perPassenger, cap);
    }

    public static int conditionPercent(float wear) {
        return Math.round(MAX_WEAR - clamp(wear));
    }

    private static float clamp(float w) {
        return Math.max(0f, Math.min(MAX_WEAR, w));
    }
}
