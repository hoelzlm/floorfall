package dev.crawlmode.engine.magic;

public record Donation(double healthPerMana, double healthToSpare, double stronger, double seconds) {
    public static final Donation NONE = new Donation(0, 0, 0, 0);

    double priceOf(int mana) {
        return healthPerMana * mana;
    }

    boolean covers(int mana) {
        return healthPerMana > 0 && priceOf(mana) <= healthToSpare;
    }
}
