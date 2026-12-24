package dev.crawlmode.engine.floorgen;

import java.util.ArrayList;
import java.util.List;

public final class TemplateLibrary {
    private final List<FloorTemplate> rooms = new ArrayList<>();
    private final List<FloorTemplate> corridors = new ArrayList<>();
    private final List<FloorTemplate> villages = new ArrayList<>();
    private final List<FloorTemplate> stairwellRooms = new ArrayList<>();

    private TemplateLibrary() {}

    public static TemplateLibrary shipped(FloorSpec spec) {
        return parse(FloorFile.TEMPLATES.of(spec).text());
    }

    public static TemplateLibrary parse(String text) {
        TemplateLibrary lib = new TemplateLibrary();
        for (String chunk : text.split("(?m)^---\\s*$")) {
            FloorTemplate t = FloorTemplate.parse(chunk);
            switch (t.role()) {
                case ROOM -> lib.rooms.add(t);
                case CORRIDOR -> lib.corridors.add(t);
                case VILLAGE -> lib.villages.add(t);
                case STAIRWELL_ROOM -> lib.stairwellRooms.add(t);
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
