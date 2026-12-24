package dev.crawlmode.engine.floorgen;

import dev.crawlmode.engine.content.DataFile;
import java.util.List;
import java.util.Random;
import java.util.Set;

final class StairwellRooms {
    static final String RESOURCE = "/data/crawlmode/stairwell/shapes.txt";

    private StairwellRooms() {}

    static List<FloorTemplate> in(FloorStyle style) {
        return TemplateLibrary.parse(style.dress(DataFile.read(RESOURCE).text())).stairwellRooms();
    }

    static FloorTemplate pick(List<FloorTemplate> rooms, Set<Side> open, Random random) {
        List<FloorTemplate> fitting = rooms.stream().filter(room -> open.contains(room.front()))
                .filter(room -> !room.standsAtTheHead() || !open.contains(room.front().opposite())).toList();
        return fitting.get(random.nextInt(fitting.size()));
    }
}
