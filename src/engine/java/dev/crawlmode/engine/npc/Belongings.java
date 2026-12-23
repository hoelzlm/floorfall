package dev.crawlmode.engine.npc;

public record Belongings(int coins, int lootBoxes, int petEggs) {
    public static final Belongings NONE = new Belongings(0, 0, 0);
}
