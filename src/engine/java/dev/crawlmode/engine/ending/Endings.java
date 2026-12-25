package dev.crawlmode.engine.ending;

import dev.crawlmode.engine.Clock;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public final class Endings {
    public static final long UPHEAVAL_TICKS = 10 * Clock.TICKS_PER_SECOND;
    public static final long SHORT_UPHEAVAL_TICKS = 6 * Clock.TICKS_PER_SECOND;
    public static final long CRUMBLING_TICKS = 60 * Clock.TICKS_PER_SECOND;
    public static final long FAR_RUMBLE_TICKS = 15 * Clock.TICKS_PER_SECOND;
    public static final long FALL_TICKS = 45;
    static final long TELL_AGAIN_TICKS = 5 * Clock.TICKS_PER_SECOND;
    private static final long DRIFT_TICKS = 2;

    private record Told(Show show, long at) {
        private boolean stillHolds(Show now, long tick) {
            return show.scene() == now.scene() && show.floor() == now.floor() && show.lasts() == now.lasts()
                    && Math.abs(show.later(tick - at).ticksLeft() - now.ticksLeft()) <= DRIFT_TICKS;
        }
    }

    private final Map<UUID, Told> told = new HashMap<>();
    private long upheavalLasts = UPHEAVAL_TICKS;

    public void upheavalLasts(long ticks) {
        upheavalLasts = ticks;
    }

    public Show upheaval(long untilTheApocalypse) {
        return untilTheApocalypse > upheavalLasts ? Show.QUIET
                : new Show(Scene.UPHEAVAL, 0, Math.max(0, untilTheApocalypse), upheavalLasts);
    }

    public Show crumbling(int floor, long untilTheCollapse, boolean sheltered) {
        if (sheltered) {
            return untilTheCollapse > FAR_RUMBLE_TICKS ? Show.QUIET
                    : new Show(Scene.FAR_RUMBLE, floor, untilTheCollapse, FAR_RUMBLE_TICKS);
        }
        return untilTheCollapse > CRUMBLING_TICKS ? Show.QUIET : new Show(Scene.CRUMBLING, floor, untilTheCollapse, CRUMBLING_TICKS);
    }

    public Show fall(UUID crawler, int floor) {
        told.remove(crawler);
        return new Show(Scene.FALL, floor, FALL_TICKS, FALL_TICKS);
    }

    public Optional<Show> news(UUID crawler, Show now, long tick) {
        Told before = told.get(crawler);
        if (now.scene() == Scene.QUIET) {
            return before == null ? Optional.empty() : Optional.of(quiet(crawler));
        }
        if (before != null && before.stillHolds(now, tick) && tick - before.at() < TELL_AGAIN_TICKS) {
            return Optional.empty();
        }
        told.put(crawler, new Told(now, tick));
        return Optional.of(now);
    }

    public boolean sees(UUID crawler) {
        return told.containsKey(crawler);
    }

    public void forget(UUID crawler) {
        told.remove(crawler);
    }

    private Show quiet(UUID crawler) {
        told.remove(crawler);
        return Show.QUIET;
    }
}
