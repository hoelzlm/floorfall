package dev.crawlmode.engine.faction;

import dev.crawlmode.engine.floorgen.CellPos;
import dev.crawlmode.engine.save.Saved;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Optional;
import java.util.Set;

public final class Fallen implements Saved<Fallen.Snapshot> {
    private static final String TAG = "crawlmode_place:";
    private static final String SEPARATOR = "/";

    private record Place(CellPos cell, int number) {}

    public record Snapshot(Set<Place> places) {
        public Snapshot {
            places = Set.copyOf(places);
        }
    }

    private final Set<Place> places = new LinkedHashSet<>();

    public static String tag(CellPos cell, int number) {
        return TAG + cell.x() + SEPARATOR + cell.z() + SEPARATOR + number;
    }

    public void died(Collection<String> tags) {
        tags.stream().map(Fallen::placeOf).flatMap(Optional::stream).forEach(places::add);
    }

    public boolean isEmptied(CellPos cell, int number) {
        return places.contains(new Place(cell, number));
    }

    private static Optional<Place> placeOf(String tag) {
        if (!tag.startsWith(TAG)) {
            return Optional.empty();
        }
        String[] parts = tag.substring(TAG.length()).split(SEPARATOR);
        return Optional.of(new Place(new CellPos(Integer.parseInt(parts[0]), Integer.parseInt(parts[1])), Integer.parseInt(parts[2])));
    }

    @Override
    public Snapshot snapshot() {
        return new Snapshot(places);
    }

    @Override
    public void restore(Snapshot snapshot) {
        places.clear();
        places.addAll(snapshot.places());
    }
}
