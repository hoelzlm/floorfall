package dev.crawlmode.engine.finale;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntUnaryOperator;

public final class Medley {
    public static final int SHOWN = 24;
    public static final int BEAT = 32;

    public enum Hit {
        NEAR, WIDE, JUMP;

        public boolean strikes(double distance, double near, boolean onTheGround) {
            return switch (this) {
                case NEAR -> distance <= near;
                case WIDE -> distance > near;
                case JUMP -> onTheGround;
            };
        }
    }

    private Medley() {}

    public static List<Hit> compose(int count, IntUnaryOperator random) {
        List<Hit> hits = new ArrayList<>();
        while (hits.size() < count) {
            List<Hit> next = new ArrayList<>(List.of(Hit.values()));
            if (!hits.isEmpty()) {
                next.remove(hits.getLast());
            }
            hits.add(next.get(random.applyAsInt(next.size())));
        }
        return List.copyOf(hits);
    }

    public static int previewTicks(int count) {
        return count * SHOWN;
    }
}
