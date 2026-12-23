package dev.crawlmode.engine.arms;

public record Draught(String id, Restores restores, int percent) {
    public enum Restores { HEALTH, MANA }

    public double amount(double current, double most) {
        return Math.max(0, Math.min(most * percent / 100.0, most - current));
    }
}
