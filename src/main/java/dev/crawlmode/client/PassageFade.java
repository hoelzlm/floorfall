package dev.crawlmode.client;

final class PassageFade {
    private static final int HOLDS = 4;
    private static final int LIFTS = 16;

    private int colour;
    private int comes;
    private int age = Integer.MAX_VALUE;

    void begin(int light, int ticksUntilThere) {
        colour = light;
        comes = ticksUntilThere;
        age = 0;
    }

    void clear() {
        age = Integer.MAX_VALUE;
    }

    boolean isUnderWay() {
        return age != Integer.MAX_VALUE;
    }

    void waitForTheWorld() {
        if (isUnderWay()) {
            age = comes;
        }
    }

    void tick() {
        if (age < comes + HOLDS + LIFTS) {
            age++;
        } else {
            clear();
        }
    }

    int colour() {
        return colour;
    }

    double strength(float partialTick) {
        if (!isUnderWay()) {
            return 0;
        }
        double at = age + partialTick;
        return at < comes ? at / comes : Math.clamp((comes + HOLDS + LIFTS - at) / LIFTS, 0, 1);
    }
}
