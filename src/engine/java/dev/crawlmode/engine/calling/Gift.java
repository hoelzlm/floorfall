package dev.crawlmode.engine.calling;

import dev.crawlmode.engine.LootItem;
import java.util.List;

public sealed interface Gift {
    record Spell(String id) implements Gift {}

    record Items(List<LootItem> items) implements Gift {
        public Items {
            items = List.copyOf(items);
        }
    }
}
