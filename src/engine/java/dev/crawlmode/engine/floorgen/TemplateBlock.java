package dev.crawlmode.engine.floorgen;

import java.util.List;

public record TemplateBlock(String blockId, boolean secret) {
    static final String WATER = "minecraft:water";

    private static final List<String> HARMFUL = List.of("minecraft:lava", "minecraft:magma_block", "minecraft:cactus",
            "minecraft:campfire", "minecraft:soul_campfire", "minecraft:fire", "minecraft:powder_snow");

    public boolean isHarmful() {
        return HARMFUL.contains(blockId.split("\\[")[0]);
    }

    public boolean isWater() {
        return blockId.equals(WATER) || blockId.contains("waterlogged=true");
    }
}
