package dev.crawlmode.engine.finale;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntUnaryOperator;

public final class MusicalChairs {
    public enum Call { MUSIC, STOP, HUSH, SIT, OVER }

    public static final int GRACE = 32;
    private static final int SHORTEST_SONG = 26;
    private static final int MORE_SONG = 20;
    private static final int FULL_CIRCLE = 300;
    private static final int KEPT_HIS_SEAT = 3;

    private final List<Integer> songs;

    private MusicalChairs(List<Integer> songs) {
        this.songs = songs;
    }

    public static MusicalChairs play(int rounds, IntUnaryOperator random) {
        List<Integer> songs = new ArrayList<>();
        for (int i = 0; i < rounds; i++) {
            songs.add(SHORTEST_SONG + random.applyAsInt(MORE_SONG));
        }
        return new MusicalChairs(List.copyOf(songs));
    }

    public static int longest(int rounds) {
        return rounds * (SHORTEST_SONG + MORE_SONG + GRACE);
    }

    public int round(int tick) {
        int from = 0;
        for (int round = 0; round < songs.size(); round++) {
            from += songs.get(round) + GRACE;
            if (tick < from) {
                return round;
            }
        }
        return songs.size();
    }

    public Call at(int tick) {
        int round = round(tick);
        if (round == songs.size()) {
            return Call.OVER;
        }
        int sung = tick - startOf(round);
        int song = songs.get(round);
        if (sung < song) {
            return Call.MUSIC;
        }
        return sung == song ? Call.STOP : sung == song + GRACE - 1 ? Call.SIT : Call.HUSH;
    }

    private int startOf(int round) {
        return songs.stream().limit(round).mapToInt(song -> song + GRACE).sum();
    }

    public boolean isLast(int round) {
        return round == songs.size() - 1;
    }

    public int chairs(int round, int crawlers) {
        return Math.max(1, crawlers) + songs.size() - round;
    }

    public static double turn(int chair, int chairs, int turned) {
        return 2 * Math.PI * ((double) chair / chairs + (double) turned / FULL_CIRCLE);
    }

    public static int reels(boolean lostHisThrone, int stun) {
        return lostHisThrone ? stun : stun / KEPT_HIS_SEAT;
    }
}
