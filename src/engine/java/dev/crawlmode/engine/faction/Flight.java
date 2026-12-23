package dev.crawlmode.engine.faction;

import dev.crawlmode.engine.content.DataFormatException;

public record Flight(double hover, int groundedTicks) {
    public static final Flight NONE = new Flight(0, 0);
    public static final double HEADROOM = 0.25;

    static Flight parse(OptionLine.Options options) {
        if (!options.has("hover")) {
            if (options.has("grounded")) {
                throw new DataFormatException("only a creature with 'hover' can be grounded");
            }
            return NONE;
        }
        return new Flight(options.positive("hover"), options.has("grounded") ? options.count("grounded") : 0);
    }

    public boolean flies() {
        return hover > 0;
    }

    public double altitude(double ground, double ceiling, double bodyHeight) {
        return Math.max(ground, Math.min(ground + hover, ceiling - bodyHeight - HEADROOM));
    }
}
