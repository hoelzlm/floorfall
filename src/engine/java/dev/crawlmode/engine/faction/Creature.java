package dev.crawlmode.engine.faction;

import java.util.Set;
import java.util.stream.Stream;

public record Creature(String id, double width, double height, double eyeHeight, double speed, double keepDistance,
        double steadiness, String voice, float pitch, Flight flight) {
    public static final double WIDEST = 1.9;
    public static final double TALLEST = 2.9;
    public static final String HURT = "hurt";
    public static final String DEATH = "death";
    private static final Set<String> OPTIONS = Set.of("width", "height", "eye", "speed", "keep", "steady", "voice", "pitch",
            "hover", "grounded");

    static Creature parse(OptionLine line) {
        if (line.tokens().size() < 2 || !line.tokens().get(0).equals("creature")) {
            throw new FactionFormatException("expected 'creature <id> ...'");
        }
        String id = line.tokens().get(1);
        if (!id.matches("[a-z0-9_]+")) {
            throw new FactionFormatException("creature id must be lower case without a namespace, not '" + id + "'");
        }
        OptionLine.Options options = line.optionsFrom(2);
        options.allowOnly(OPTIONS);
        double width = options.positive("width");
        double height = options.positive("height");
        double eye = options.positive("eye");
        if (width > WIDEST || height > TALLEST) {
            throw new FactionFormatException(id + " would not fit through a door (at most " + WIDEST + " wide and " + TALLEST + " high)");
        }
        if (eye >= height) {
            throw new FactionFormatException("eye must be below height");
        }
        double steadiness = options.has("steady") ? options.count("steady") / 100.0 : 0;
        if (steadiness > 1) {
            throw new FactionFormatException("steady must be a percentage from 1 to 100");
        }
        return new Creature(id, width, height, eye, options.positive("speed"),
                options.has("keep") ? options.positive("keep") : 0, steadiness, options.id("voice"),
                options.has("pitch") ? options.count("pitch") / 100f : 1f, Flight.parse(options));
    }

    public String sound(String mood) {
        return voice + "." + mood;
    }

    public Stream<String> requiredSounds() {
        return Stream.of(sound(HURT), sound(DEATH));
    }

    public boolean keepsDistance() {
        return keepDistance > 0;
    }
}
