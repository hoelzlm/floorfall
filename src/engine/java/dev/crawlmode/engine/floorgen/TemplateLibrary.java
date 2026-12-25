package dev.crawlmode.engine.floorgen;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

public final class TemplateLibrary {
    private final List<FloorTemplate> rooms = new ArrayList<>();
    private final List<FloorTemplate> corridors = new ArrayList<>();
    private final List<FloorTemplate> villages = new ArrayList<>();
    private final List<FloorTemplate> stairwellRooms = new ArrayList<>();

    private TemplateLibrary() {}

    public static TemplateLibrary shipped(FloorSpec spec) {
        TemplateLibrary library = parse(FloorFile.TEMPLATES.of(spec).text());
        if (!library.stairwellRooms.isEmpty()) {
            throw new FloorTemplateFormatException("Stairwells are shared by all Floors (" + StairwellRooms.RESOURCE + "), take out "
                    + library.stairwellRooms.getFirst().name());
        }
        library.stairwellRooms.addAll(StairwellRooms.in(FloorStyle.shipped(spec)));
        return library;
    }

    public static TemplateLibrary parse(String text) {
        TemplateLibrary lib = new TemplateLibrary();
        for (String chunk : text.split("(?m)^---\\s*$")) {
            FloorTemplate t = FloorTemplate.parse(chunk);
            switch (t.role()) {
                case ROOM -> lib.rooms.add(t);
                case CORRIDOR -> lib.corridors.add(t);
                case VILLAGE -> lib.villages.add(t);
                case STAIRWELL_ROOM -> Stream.of(Side.values()).map(t::facing).forEach(lib.stairwellRooms::add);
                case SAFE_ROOM -> throw new FloorTemplateFormatException("A Safe Room template does not belong in a Floor library: " + t.name());
            }
        }
        return lib;
    }

    static List<FloorTemplate> fittingArrival(List<FloorTemplate> templates) {
        List<FloorTemplate> fitting = templates.stream().filter(FloorTemplate::fitsArrival).toList();
        if (fitting.isEmpty()) {
            throw new FloorTemplateFormatException("No template leaves the arrival spot free with ground below it");
        }
        return fitting;
    }

    public List<FloorTemplate> rooms() {
        return List.copyOf(rooms);
    }

    public List<FloorTemplate> corridors() {
        return List.copyOf(corridors);
    }

    public List<FloorTemplate> villages() {
        return List.copyOf(villages);
    }

    public List<FloorTemplate> stairwellRooms() {
        return List.copyOf(stairwellRooms);
    }
}
