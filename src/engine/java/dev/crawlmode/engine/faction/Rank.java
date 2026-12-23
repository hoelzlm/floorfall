package dev.crawlmode.engine.faction;

public enum Rank {
    GRUNT("grunt"),
    ELITE("elite"),
    SHAMAN("shaman");

    public static final String MOB_TAG = "crawlmode_rank:";

    private final String key;

    Rank(String key) {
        this.key = key;
    }

    public String key() {
        return key;
    }

    public String tag() {
        return MOB_TAG + key;
    }

    static Rank fromKey(String key) {
        for (Rank r : values()) {
            if (r.key.equals(key)) {
                return r;
            }
        }
        return null;
    }
}
