package dev.crawlmode.engine.boss;

public enum BossKind {
    FACTION("boss", "PROGRESS"),
    AREA("area-boss", "NOTCHED_10");

    private final String payKey;
    private final String barOverlay;

    BossKind(String payKey, String barOverlay) {
        this.payKey = payKey;
        this.barOverlay = barOverlay;
    }

    public String payKey() {
        return payKey;
    }

    public String barOverlay() {
        return barOverlay;
    }
}
