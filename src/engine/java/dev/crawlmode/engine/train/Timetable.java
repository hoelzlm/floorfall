package dev.crawlmode.engine.train;

public final class Timetable {
    private static final long EVERY = 1200;
    private static final long SPREAD = 400;
    private static final int STAGGERED = 7919;

    private Timetable() {}

    public static boolean isCalledAt(TrainLine line, long now) {
        return Math.floorMod(now - offset(line), every(line)) == 0;
    }

    public static TrainRun next(TrainLine line, long now) {
        return new TrainRun(line, Math.floorMod(Math.floorDiv(now - offset(line), every(line)), 2) == 0);
    }

    private static long every(TrainLine line) {
        return EVERY + Math.floorMod(key(line), SPREAD);
    }

    private static long offset(TrainLine line) {
        return Math.floorMod(key(line) * STAGGERED, EVERY);
    }

    private static long key(TrainLine line) {
        return line.cells().getFirst().x() * 31L + line.cells().getFirst().z() * 131L + line.towards().ordinal();
    }
}
