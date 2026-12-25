package dev.crawlmode.engine.ending;

import dev.crawlmode.engine.Clock;
import java.util.List;

public final class Quake {
    private record Point(double at, double strength) {}

    private static final List<Point> UPHEAVAL_SHAKE = List.of(new Point(0, 0.12), new Point(0.35, 0.3), new Point(0.7, 0.6), new Point(1, 1));
    private static final List<Point> UPHEAVAL_DARK = List.of(new Point(0, 0), new Point(0.25, 0.25), new Point(0.7, 0.8), new Point(1, 1));
    private static final List<Point> CRUMBLING_SHAKE = List.of(new Point(0, 0.03), new Point(0.5, 0.12), new Point(0.83, 0.4), new Point(1, 1));
    private static final List<Point> CRUMBLING_DARK = List.of(new Point(0, 0.05), new Point(0.5, 0.3), new Point(0.83, 0.7), new Point(1, 1));
    private static final List<Double> UPHEAVAL_JOLTS = List.of(0.02, 0.27, 0.45, 0.6, 0.72, 0.82, 0.9);
    private static final List<Double> CRUMBLING_JOLTS = List.of(59.0, 51.0, 43.0, 36.0, 30.0, 25.0, 20.0, 16.0, 13.0, 10.0, 8.0, 6.5, 5.0, 4.0, 3.0, 2.0, 1.0);
    private static final List<Point> PIECES = List.of(new Point(0, 0.6), new Point(0.5, 2), new Point(0.83, 5), new Point(1, 12));
    private static final List<Point> ROOMS = List.of(new Point(0.15, 0), new Point(0.3, 0.15), new Point(0.5, 0.35), new Point(0.83, 0.8), new Point(1, 1.5));
    private static final double JOLT_FADES = 14;
    private static final double JOLT_SHARE = 0.45;
    private static final double FIRST_FLASH = 0.4;
    private static final double BRIGHTEST = 0.35;
    private static final double FLASH_LASTS = 16;
    private static final long FLASHES_APART = Clock.TICKS_PER_SECOND;
    private static final double SLOW_WAVE = 32;
    private static final double SLOWER_WAVE = 51;
    private static final double SKY_LEFT = 0.38;
    private static final double LAMPS_LEFT = 0.5;
    private static final double FAR = 0.25;

    private Quake() {}

    public static double shake(Show show) {
        double steady = switch (show.scene()) {
            case QUIET, FAR_RUMBLE -> 0;
            case UPHEAVAL -> along(UPHEAVAL_SHAKE, show.progress());
            case CRUMBLING -> along(CRUMBLING_SHAKE, show.progress());
            case FALL -> 1 - 0.7 * show.progress();
        };
        return Math.min(1, steady + JOLT_SHARE * (0.35 + 0.65 * steady) * afterAJolt(show));
    }

    public static double dark(Show show) {
        return switch (show.scene()) {
            case QUIET, FAR_RUMBLE -> 0;
            case UPHEAVAL -> along(UPHEAVAL_DARK, show.progress());
            case CRUMBLING -> along(CRUMBLING_DARK, show.progress());
            case FALL -> 1;
        };
    }

    public static double rumble(Show show) {
        return switch (show.scene()) {
            case QUIET -> 0;
            case FAR_RUMBLE -> FAR * show.progress();
            case UPHEAVAL, CRUMBLING, FALL -> 0.25 + 0.75 * shake(show);
        };
    }

    public static double piecesPerSecond(Show show) {
        return show.scene() == Scene.CRUMBLING ? along(PIECES, show.progress()) : 0;
    }

    public static double roomsPerSecond(Show show) {
        return show.scene() == Scene.CRUMBLING ? along(ROOMS, show.progress()) : 0;
    }

    public static boolean jolts(Show show) {
        return joltTicks(show).contains(show.ticksLeft());
    }

    private static List<Long> joltTicks(Show show) {
        return switch (show.scene()) {
            case QUIET, FAR_RUMBLE, FALL -> List.of();
            case UPHEAVAL -> UPHEAVAL_JOLTS.stream().map(at -> Math.round((1 - at) * show.lasts())).toList();
            case CRUMBLING -> CRUMBLING_JOLTS.stream().map(seconds -> Math.round(seconds * Clock.TICKS_PER_SECOND)).toList();
        };
    }

    public static double flash(Show show) {
        if (show.scene() != Scene.UPHEAVAL) {
            return 0;
        }
        long last = Long.MAX_VALUE;
        for (long jolt : joltTicks(show)) {
            if (jolt <= (1 - FIRST_FLASH) * show.lasts() && last - jolt >= FLASHES_APART) {
                last = jolt;
                long age = jolt - show.ticksLeft();
                if (age >= 0 && age < FLASH_LASTS) {
                    return BRIGHTEST * Math.pow(Math.sin(Math.PI * age / FLASH_LASTS), 2);
                }
            }
        }
        return 0;
    }

    public static double skyLight(Show show, boolean steady) {
        return 1 - dark(show) * (1 - SKY_LEFT) + (steady ? 0 : flash(show));
    }

    public static double lampLight(Show show, double calm, boolean steady) {
        return show.scene() == Scene.UPHEAVAL ? 1 : 1 - (1 - calm) * dark(show) * (1 - LAMPS_LEFT) * (steady ? 0.5 : flicker(show));
    }

    private static double flicker(Show show) {
        long left = show.scene() == Scene.FALL ? show.ticksLeft() - show.lasts() : show.ticksLeft();
        return 0.5 + 0.35 * Math.sin(2 * Math.PI * left / SLOW_WAVE) + 0.15 * Math.sin(2 * Math.PI * left / SLOWER_WAVE);
    }

    private static double afterAJolt(Show show) {
        double strongest = 0;
        for (long jolt : joltTicks(show)) {
            long age = jolt - show.ticksLeft();
            if (age >= 0) {
                strongest = Math.max(strongest, 1 - age / JOLT_FADES);
            }
        }
        return strongest;
    }

    private static double along(List<Point> curve, double at) {
        Point before = curve.getFirst();
        for (Point next : curve) {
            if (at <= next.at()) {
                double span = next.at() - before.at();
                return span == 0 ? next.strength() : before.strength() + (next.strength() - before.strength()) * (at - before.at()) / span;
            }
            before = next;
        }
        return before.strength();
    }
}
