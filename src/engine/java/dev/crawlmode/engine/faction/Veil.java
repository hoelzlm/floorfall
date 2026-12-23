package dev.crawlmode.engine.faction;

public final class Veil {
    public static final int OPENING = 15;

    private int faded;
    private int opening;

    public void fade(int ticks) {
        faded = ticks;
        opening = OPENING;
    }

    public void tick() {
        if (faded > 0) {
            faded--;
        } else if (opening > 0) {
            opening--;
        }
    }

    public boolean isFaded() {
        return faded > 0;
    }

    public boolean mayHit() {
        return faded == 0 && opening == 0;
    }
}
