package dev.crawlmode.engine.faction;

import dev.crawlmode.engine.space.Vector;
import java.util.ArrayList;
import java.util.List;

public final class Scatter {
    private static final int RING = 6;
    private static final double SPREAD = Math.tan(Math.toRadians(11));

    private Scatter() {}

    public static List<Vector> around(Vector shot) {
        double speed = shot.length();
        double flat = Math.hypot(shot.x(), shot.z());
        Vector aside = flat == 0 ? new Vector(1, 0, 0) : new Vector(-shot.z() / flat, 0, shot.x() / flat);
        Vector ahead = shot.times(1 / speed);
        Vector over = new Vector(aside.y() * ahead.z() - aside.z() * ahead.y(), aside.z() * ahead.x() - aside.x() * ahead.z(),
                aside.x() * ahead.y() - aside.y() * ahead.x());
        List<Vector> pellets = new ArrayList<>(List.of(shot));
        for (int i = 0; i < RING; i++) {
            double turn = 2 * Math.PI * i / RING;
            Vector way = ahead.plus(aside.times(Math.cos(turn) * SPREAD)).plus(over.times(Math.sin(turn) * SPREAD));
            pellets.add(way.times(speed / way.length()));
        }
        return List.copyOf(pellets);
    }
}
