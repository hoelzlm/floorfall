package dev.crawlmode.engine.floorgen;

public record TemplateBlock(String blockId, boolean secret) {
    static final String WATER = "minecraft:water";

    public boolean isWater() {
        return blockId.equals(WATER) || blockId.contains("waterlogged=true");
    }
}
