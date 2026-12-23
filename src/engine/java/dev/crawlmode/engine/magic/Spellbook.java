package dev.crawlmode.engine.magic;

import java.util.List;
import java.util.Optional;

public record Spellbook(List<KnownSpell> spells, int selectedIndex) {
    public Spellbook {
        spells = List.copyOf(spells);
        if (selectedIndex < 0 || selectedIndex >= Math.max(1, spells.size())) {
            throw new IllegalArgumentException("no Spell at " + selectedIndex);
        }
    }

    public Optional<KnownSpell> selected() {
        return spells.isEmpty() ? Optional.empty() : Optional.of(spells.get(selectedIndex));
    }
}
