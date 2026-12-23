package dev.crawlmode.engine.arms;

import dev.crawlmode.engine.Clock;

public record SignatureWeapon(
        String id, double attack, double speed, int durability, int cooldownSeconds, WeaponAbility ability) {
    public int cooldownTicks() {
        return cooldownSeconds * Clock.TICKS_PER_SECOND;
    }
}
