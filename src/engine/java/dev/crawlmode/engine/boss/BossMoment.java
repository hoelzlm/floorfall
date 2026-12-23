package dev.crawlmode.engine.boss;

public enum BossMoment {
    ENTRANCE("entrance"), PHASE("phase"), RESET("reset"), SEND_OFF("sendoff");

    private final String key;

    BossMoment(String key) {
        this.key = key;
    }

    public String topic(String factionId) {
        return "boss." + key + "." + factionId;
    }
}
