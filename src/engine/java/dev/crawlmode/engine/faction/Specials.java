package dev.crawlmode.engine.faction;

import java.util.Set;

public record Specials(String into, int count, int uses, int after, int lasts, int rust, int breaks, int stun) {
    public static final Specials NONE = new Specials("", 0, 0, 0, 0, 0, 0, 0);
    public static final double FAN_STEP = 11;
    static final Set<String> OPTIONS = Set.of("into", "count", "uses", "after", "lasts", "rust", "breaks", "stun");

    static Specials parse(OptionLine.Options options) {
        return new Specials(options.has("into") ? options.text("into") : "", optional(options, "count"), optional(options, "uses"),
                optional(options, "after"), optional(options, "lasts"), optional(options, "rust"),
                optional(options, "breaks"), optional(options, "stun"));
    }

    private static int optional(OptionLine.Options options, String key) {
        return options.has(key) ? options.count(key) : 0;
    }

    public boolean bringsOffshoots() {
        return !into.isEmpty();
    }

    public boolean hasUsesLeft(int used) {
        return uses == 0 || used < uses;
    }

    public double[] fan() {
        double[] turns = new double[count];
        for (int i = 0; i < count; i++) {
            turns[i] = (i - (count - 1) / 2.0) * FAN_STEP;
        }
        return turns;
    }
}
