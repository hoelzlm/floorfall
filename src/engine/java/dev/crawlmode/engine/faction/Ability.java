package dev.crawlmode.engine.faction;

import dev.crawlmode.engine.content.DataFormatException;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public record Ability(String id, AbilityKind kind, int cooldown, int windup, int active, double minRange, double maxRange,
        double damage, double radius, double speed, double healthBelow, List<AppliedEffect> effects, String look,
        String particle, String sound, Specials specials) {
    public static final int SHORTEST_WINDUP = 5;
    private static final double EDGE_SHARE = 0.5;
    private static final double JET_CONE = 0.8;
    private static final Set<String> OPTIONS = Set.of("cooldown", "windup", "active", "range", "damage", "radius", "speed",
            "below", "effect", "look", "particle", "sound");

    public static Ability parse(OptionLine line) {
        if (line.tokens().size() < 3) {
            throw new DataFormatException("expected 'ability <id> <kind> ...'");
        }
        String id = line.tokens().get(1);
        String kindKey = line.tokens().get(2);
        AbilityKind kind = AbilityKind.fromKey(kindKey)
                .orElseThrow(() -> new DataFormatException("unknown ability kind '" + kindKey + "'"));
        OptionLine.Options options = line.optionsFrom(3);
        options.allowOnly(Stream.concat(OPTIONS.stream(), Specials.OPTIONS.stream()).collect(Collectors.toSet()));
        for (String key : kind.required()) {
            if (!options.has(key)) {
                throw new DataFormatException("a " + kind.key() + " ability needs '" + key + "'");
            }
        }
        int windup = options.count("windup");
        if (windup < SHORTEST_WINDUP) {
            throw new DataFormatException("windup must be at least " + SHORTEST_WINDUP + " ticks, so a Crawler can see it coming");
        }
        double[] range = options.has("range") ? range(options.text("range")) : new double[] {0, 0};
        double below = options.has("below") ? options.count("below") / 100.0 : 1.0;
        if (below > 1.0) {
            throw new DataFormatException("below must be a percentage from 1 to 100");
        }
        return new Ability(id, kind, options.count("cooldown"), windup, options.has("active") ? options.count("active") : 0,
                range[0], range[1], optional(options, "damage"), optional(options, "radius"), optional(options, "speed"), below,
                options.all("effect").stream().map(AppliedEffect::parse).toList(),
                options.has("look") ? options.text("look") : "", options.id("particle"), options.id("sound"),
                Specials.parse(options));
    }

    private static double optional(OptionLine.Options options, String key) {
        return options.has(key) ? options.positive(key) : 0;
    }

    private static double[] range(String text) {
        String[] ends = text.split("-", 2);
        try {
            double min = Double.parseDouble(ends[0]);
            double max = Double.parseDouble(ends[1]);
            if (min >= 0 && max > min) {
                return new double[] {min, max};
            }
        } catch (NumberFormatException | ArrayIndexOutOfBoundsException ignored) {
        }
        throw new DataFormatException("range must look like MIN-MAX with MIN below MAX, not '" + text + "'");
    }

    public double damageAt(double distance) {
        if (distance > radius) {
            return 0;
        }
        return damage * (1 - (1 - EDGE_SHARE) * distance / radius);
    }

    public boolean explodes() {
        return effects.isEmpty();
    }

    public boolean jetReaches(double distance, double cosineToAim) {
        return distance <= maxRange && cosineToAim >= JET_CONE;
    }
}
