package dev.crawlmode.engine.faction;

import dev.crawlmode.engine.content.DataFormatException;
import java.util.Set;
import java.util.stream.Stream;

public record Creature(String id, double width, double height, double eyeHeight, double speed, double keepDistance,
        double steadiness, String voice, float pitch, Flight flight, Behaviour behaviour, boolean keepsToItsLair,
        boolean wades) {
    public static final double WIDEST = 1.9;
    public static final double TALLEST = 2.9;
    public static final double WIDEST_IN_A_LAIR = 2.95;
    public static final double TALLEST_IN_A_LAIR = 4.8;
    public static final String HURT = "hurt";
    public static final String DEATH = "death";
    private static final Set<String> OPTIONS = Set.of("width", "height", "eye", "speed", "keep", "steady", "voice", "pitch",
            "hover", "grounded", "behaviour", "lair", "wades");

    static Creature parse(OptionLine line) {
        if (line.tokens().size() < 2 || !line.tokens().get(0).equals("creature")) {
            throw new DataFormatException("expected 'creature <id> ...'");
        }
        String id = line.tokens().get(1);
        if (!id.matches("[a-z0-9_]+")) {
            throw new DataFormatException("creature id must be lower case without a namespace, not '" + id + "'");
        }
        OptionLine.Options options = line.optionsFrom(2);
        options.allowOnly(OPTIONS);
        double width = options.positive("width");
        double height = options.positive("height");
        double eye = options.positive("eye");
        boolean lair = options.has("lair") && options.flag("lair");
        if (lair && (width > WIDEST_IN_A_LAIR || height > TALLEST_IN_A_LAIR)) {
            throw new DataFormatException(id + " would not fit a room (at most " + WIDEST_IN_A_LAIR + " wide and " + TALLEST_IN_A_LAIR + " high)");
        }
        if (!lair && (width > WIDEST || height > TALLEST)) {
            throw new DataFormatException(id + " would not fit through a door (at most " + WIDEST + " wide and " + TALLEST + " high)");
        }
        if (eye >= height) {
            throw new DataFormatException("eye must be below height");
        }
        double steadiness = options.has("steady") ? options.count("steady") / 100.0 : 0;
        if (steadiness > 1) {
            throw new DataFormatException("steady must be a percentage from 1 to 100");
        }
        return new Creature(id, width, height, eye, options.positive("speed"),
                options.has("keep") ? options.positive("keep") : 0, steadiness, options.id("voice"),
                options.has("pitch") ? options.count("pitch") / 100f : 1f, Flight.parse(options), Behaviour.parse(options), lair,
                options.has("wades") && options.flag("wades"));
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
