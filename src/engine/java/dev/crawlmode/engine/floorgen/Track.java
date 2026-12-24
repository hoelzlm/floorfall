package dev.crawlmode.engine.floorgen;

public record Track(Side towards, int from, int to) {
    public Track {
        if (from < 1 || to < from || to > FloorTemplate.SIZE - 2) {
            throw new FloorTemplateFormatException("A track needs 'track FROM TO' with rows from 1 to " + (FloorTemplate.SIZE - 2));
        }
    }

    public double middle() {
        return (from + to + 1) / 2.0;
    }

    public double halfWidth() {
        return (to - from + 1) / 2.0;
    }

    Track turned() {
        return new Track(Side.SOUTH, FloorTemplate.SIZE - 1 - to, FloorTemplate.SIZE - 1 - from);
    }
}
