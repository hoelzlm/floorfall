package dev.crawlmode.arms;

enum Outcome {
    MISSED,
    SPENT,
    READY_AGAIN;

    static Outcome of(boolean tookEffect) {
        return tookEffect ? SPENT : MISSED;
    }
}
