package dev.crawlmode.engine.cold;

import dev.crawlmode.engine.boss.Lair;
import dev.crawlmode.engine.boss.Lane;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntUnaryOperator;

public record ChoppingBoard(List<Boolean> beats, int every) {
    public static final int TILES = 4;
    private static final int MOST_ALIKE = 2;

    public ChoppingBoard {
        beats = List.copyOf(beats);
    }

    public static ChoppingBoard of(int count, int every, IntUnaryOperator random) {
        List<Boolean> beats = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            boolean dark = random.applyAsInt(2) == 0;
            boolean tooAlike = i >= MOST_ALIKE && beats.get(i - 1) == dark && beats.get(i - 2) == dark;
            beats.add(tooAlike != dark);
        }
        return new ChoppingBoard(beats, every);
    }

    public int fallsAt(int beat) {
        return beat * every;
    }

    public List<Lane> marked(int beat, Lair lair) {
        double wide = (double) (lair.maxX() - lair.minX()) / TILES;
        double deep = (double) (lair.maxZ() - lair.minZ()) / TILES;
        List<Lane> tiles = new ArrayList<>();
        for (int i = 0; i < TILES; i++) {
            for (int j = 0; j < TILES; j++) {
                if ((i + j) % 2 == 0 == beats.get(beat)) {
                    tiles.add(new Lane(lair.minX() + (i + 0.5) * wide, lair.minZ() + j * deep, 0, 1, deep, wide / 2));
                }
            }
        }
        return tiles;
    }
}
