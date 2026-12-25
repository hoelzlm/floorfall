package dev.crawlmode.engine;

import java.util.Locale;

public enum LootTier {
    COPPER(0xF08A4B),
    SILVER(0xC3D4F0),
    GOLD(0xFFC629),
    RADIANT(0x6FF0FF),
    MIDNIGHT(0xB765FF),
    JACKPOT(0xFF4F9A);

    private final int colour;

    LootTier(int colour) {
        this.colour = colour;
    }

    public String key() {
        return name().toLowerCase(Locale.ROOT);
    }

    public int colour() {
        return colour;
    }

    public String boxName() {
        return name().charAt(0) + key().substring(1) + " Loot Box";
    }
}
