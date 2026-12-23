package dev.crawlmode.creature;

import net.minecraft.world.level.Level;

@FunctionalInterface
public interface Grounds {
    Grounds OPEN = (level, x, z) -> false;

    boolean isVillage(Level level, double x, double z);
}
