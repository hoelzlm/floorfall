package dev.crawlmode.engine.content;

import java.util.Locale;

public record ContentReference(Kind kind, String id, String place) {
    public enum Kind {
        ITEM,
        ENTITY,
        ENCHANTMENT,
        EFFECT,
        PARTICLE,
        SOUND;

        public String label() {
            return name().toLowerCase(Locale.ROOT);
        }
    }
}
