package dev.crawlmode.engine.floorgen;

import dev.crawlmode.engine.stairwell.Motion;

public record GateLook(String picture, Motion motion, int glow, String beyond) {}
