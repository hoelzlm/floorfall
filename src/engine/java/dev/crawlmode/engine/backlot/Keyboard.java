package dev.crawlmode.engine.backlot;

import dev.crawlmode.engine.boss.Lane;
import java.util.List;
import java.util.stream.IntStream;

public final class Keyboard {
    private Keyboard() {}

    public static List<Lane> keys(Lane middle, int count) {
        double width = middle.halfWidth() * 2;
        return IntStream.range(0, count).mapToObj(key -> {
            double aside = (key - (count - 1) / 2.0) * width;
            return new Lane(middle.x() - middle.towardsZ() * aside, middle.z() + middle.towardsX() * aside,
                    middle.towardsX(), middle.towardsZ(), middle.length(), middle.halfWidth());
        }).toList();
    }

    public static boolean isWhite(int key) {
        return key % 2 == 0;
    }
}
