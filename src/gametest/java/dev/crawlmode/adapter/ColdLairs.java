package dev.crawlmode.adapter;

import dev.crawlmode.engine.floorgen.CellPos;
import java.util.Set;

public final class ColdLairs {
    private ColdLairs() {}

    public static Set<CellPos> cells() {
        return BossAdapter.bossCells(7);
    }
}
