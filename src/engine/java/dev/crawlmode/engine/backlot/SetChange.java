package dev.crawlmode.engine.backlot;

import dev.crawlmode.engine.floorgen.FloorTemplate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public final class SetChange {
    public static final int NOTICE = 100;
    private static final int TICKS_PER_LAYER = 2;

    private final FloorTemplate from;
    private final FloorTemplate to;
    private final List<FloorTemplate.Marker> places;
    private final int top;
    private final List<FloorTemplate.Marker> toClear = new ArrayList<>();
    private final List<FloorTemplate.Marker> toSet = new ArrayList<>();
    private int elapsed;

    public SetChange(FloorTemplate template, boolean back) {
        FloorTemplate other = template.otherScene().orElseThrow();
        from = back ? other : template;
        to = back ? template : other;
        places = template.changing();
        top = places.stream().mapToInt(FloorTemplate.Marker::y).max().orElse(0);
    }

    public FloorTemplate from() {
        return from;
    }

    public FloorTemplate to() {
        return to;
    }

    public int ticksOfNoticeLeft() {
        return Math.max(0, NOTICE - elapsed);
    }

    public void tick() {
        int moving = elapsed - NOTICE;
        elapsed++;
        if (moving < 0 || moving % TICKS_PER_LAYER != 0) {
            return;
        }
        int layer = moving / TICKS_PER_LAYER;
        collect(from, layer, toClear);
        collect(to, 2 * top + 1 - layer, toSet);
    }

    private void collect(FloorTemplate scene, int height, List<FloorTemplate.Marker> into) {
        places.stream().filter(at -> at.y() == height && scene.blockAt(at.x(), at.y(), at.z(), Set.of()).isPresent()).forEach(into::add);
    }

    public List<FloorTemplate.Marker> toClear() {
        return List.copyOf(toClear);
    }

    public List<FloorTemplate.Marker> toSet() {
        return List.copyOf(toSet);
    }

    public void cleared(FloorTemplate.Marker at) {
        toClear.remove(at);
    }

    public void set(FloorTemplate.Marker at) {
        toSet.remove(at);
    }

    public List<FloorTemplate.Marker> footprint() {
        return places.stream().filter(at -> at.y() == 1 && to.blockAt(at.x(), at.y(), at.z(), Set.of()).isPresent()).toList();
    }

    public boolean isOver() {
        return elapsed > NOTICE + (2 * top + 1) * TICKS_PER_LAYER && toClear.isEmpty() && toSet.isEmpty();
    }
}
