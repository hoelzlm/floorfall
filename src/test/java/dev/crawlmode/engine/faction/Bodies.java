package dev.crawlmode.engine.faction;

import dev.crawlmode.engine.space.Body;

public final class Bodies {
    static final String OWN = "crawlmode:";
    private static final Body LARGEST_VANILLA_ONE = new Body(1.95, 2.9);
    private static final Creatures CREATURES = Creatures.shipped();

    private Bodies() {}

    public static Body of(String entity) {
        return entity.startsWith(OWN)
                ? CREATURES.creature(entity.substring(OWN.length())).map(c -> new Body(c.width(), c.height())).orElseThrow()
                : LARGEST_VANILLA_ONE;
    }
}
