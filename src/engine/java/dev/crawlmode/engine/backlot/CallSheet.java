package dev.crawlmode.engine.backlot;

import dev.crawlmode.engine.floorgen.CellPos;

public final class CallSheet {
    private static final long EVERY = 1500;
    private static final long SPREAD = 500;
    private static final int STAGGERED = 7919;

    private CallSheet() {}

    public static boolean isCalledAt(CellPos cell, long now) {
        long key = cell.x() * 31L + cell.z() * 131L;
        long every = EVERY + Math.floorMod(key, SPREAD);
        return Math.floorMod(now - key * STAGGERED, every) == 0;
    }
}
