package dev.crawlmode.engine.arms;

public record SignatureWeapon(
        String id, double attack, double speed, int durability, int cooldownSeconds, WeaponAbility ability) {
    public int cooldownTicks() {
        return cooldownSeconds * Arsenal.TICKS_PER_SECOND;
    }
}
