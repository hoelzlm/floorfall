package dev.crawlmode.engine.tide;

import java.util.Optional;

public final class Tide {
    public enum Turn { RISING, FALLING }

    public static final int FULL = 8;
    public static final int LAYERS = 5;
    public static final int HIGHEST = FULL * LAYERS;
    private static final int STEP_TICKS = 2;
    private static final int MOVES_FOR = HIGHEST * STEP_TICKS;
    private static final int WARNING = 60;
    private static final int LOW = 560;
    private static final int HIGH = 480;
    private static final int RISES_AT = LOW + WARNING;
    private static final int FULL_AT = RISES_AT + MOVES_FOR;
    private static final int FALLS_AT = FULL_AT + HIGH + WARNING;
    public static final int CYCLE = FALLS_AT + MOVES_FOR;

    private Tide() {}

    public static int height(long time) {
        int tick = tickOf(time);
        if (tick < FULL_AT) {
            return Math.max(0, tick - RISES_AT) / STEP_TICKS;
        }
        return HIGHEST - Math.max(0, tick - FALLS_AT) / STEP_TICKS;
    }

    public static Optional<Turn> announced(long time) {
        return switch (tickOf(time)) {
            case RISES_AT - WARNING -> Optional.of(Turn.RISING);
            case FALLS_AT - WARNING -> Optional.of(Turn.FALLING);
            default -> Optional.empty();
        };
    }

    public static int filling(int height, int layer) {
        return Math.clamp((long) height - layer * FULL, 0, FULL);
    }

    private static int tickOf(long time) {
        return (int) Math.floorMod(time, (long) CYCLE);
    }
}
