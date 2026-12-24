package dev.crawlmode.engine.floorgen;

import java.util.List;

public record GateBox(FloorTemplate.Marker from, FloorTemplate.Marker to, Side front) {
    static GateBox around(List<FloorTemplate.Marker> blocks, Side front) {
        return new GateBox(new FloorTemplate.Marker(blocks.stream().mapToInt(FloorTemplate.Marker::x).min().orElseThrow(),
                blocks.stream().mapToInt(FloorTemplate.Marker::y).min().orElseThrow(), blocks.stream().mapToInt(FloorTemplate.Marker::z).min().orElseThrow()),
                new FloorTemplate.Marker(blocks.stream().mapToInt(FloorTemplate.Marker::x).max().orElseThrow(),
                        blocks.stream().mapToInt(FloorTemplate.Marker::y).max().orElseThrow(),
                        blocks.stream().mapToInt(FloorTemplate.Marker::z).max().orElseThrow()), front);
    }

    public int width() {
        return Math.max(to.x() - from.x(), to.z() - from.z()) + 1;
    }

    public int height() {
        return to.y() - from.y() + 1;
    }

    public int columnOf(FloorTemplate.Marker block) {
        return front.dx == 0 ? block.x() - from.x() : block.z() - from.z();
    }

    public int rowOf(FloorTemplate.Marker block) {
        return block.y() - from.y();
    }

    public double middleX() {
        return (from.x() + to.x() + 1) / 2.0;
    }

    public double middleZ() {
        return (from.z() + to.z() + 1) / 2.0;
    }
}
