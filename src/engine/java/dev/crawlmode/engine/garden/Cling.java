package dev.crawlmode.engine.garden;

public final class Cling {
    public static final int JUMPS_TO_SHAKE_OFF = 2;
    private static final int BITES_EVERY = 18;

    private final int lasts;
    private int held;
    private int jumps;

    public Cling(int lasts) {
        this.lasts = lasts;
    }

    public void jump() {
        jumps++;
    }

    public void tick() {
        held++;
    }

    public boolean bites() {
        return held > 0 && held % BITES_EVERY == 0;
    }

    public boolean isShakenOff() {
        return jumps >= JUMPS_TO_SHAKE_OFF;
    }

    public boolean holds() {
        return !isShakenOff() && held < lasts;
    }
}
