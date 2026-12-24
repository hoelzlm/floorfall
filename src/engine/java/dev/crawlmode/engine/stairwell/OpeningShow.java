package dev.crawlmode.engine.stairwell;

import dev.crawlmode.engine.floorgen.FloorTemplate;
import dev.crawlmode.engine.floorgen.GateBox;
import java.util.Comparator;
import java.util.List;

public final class OpeningShow {
    public record Step(int tick, FloorTemplate.Marker at, String block) {}

    private static final int LIGHT_BEHIND = 8;
    private static final int FIRST_LAMP = 24;
    private static final int TICKS_PER_LAMP = 6;
    public static final int LASTS = 150;

    private OpeningShow() {}

    public static List<Step> steps(FloorTemplate room, Motion motion) {
        GateBox gate = room.gateBox();
        return room.openings().stream().map(opening -> new Step(tickOf(room, gate, motion, opening.at()), opening.at(), opening.open()))
                .sorted(Comparator.comparingInt(Step::tick)).toList();
    }

    private static int tickOf(FloorTemplate room, GateBox gate, Motion motion, FloorTemplate.Marker at) {
        if (room.isSeal(at.x(), at.y(), at.z())) {
            int tick = 0;
            while (!motion.frees(gate.columnOf(at), gate.rowOf(at), gate.width(), gate.height(), tick)) {
                tick++;
            }
            return tick;
        }
        return isBehind(gate, at) ? LIGHT_BEHIND : Math.min(FIRST_LAMP + TICKS_PER_LAMP * Math.max(0, at.y() - gate.from().y()), LASTS);
    }

    private static boolean isBehind(GateBox gate, FloorTemplate.Marker at) {
        return (at.x() - gate.from().x()) * gate.front().dx + (at.z() - gate.from().z()) * gate.front().dz < 0;
    }
}
