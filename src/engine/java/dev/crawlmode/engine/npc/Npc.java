package dev.crawlmode.engine.npc;

import dev.crawlmode.engine.content.DataFormatException;
import dev.crawlmode.engine.faction.Creature;
import dev.crawlmode.engine.faction.OptionLine;
import java.util.Locale;
import java.util.Set;

public record Npc(String id, Role role, Place place, double width, double height, double eyeHeight, String voice, float pitch) {
    private static final Set<String> OPTIONS = Set.of("at", "width", "height", "eye", "voice", "pitch");

    public enum Role { GUIDE, TRADER }

    public enum Place { SAFE_ROOM, VILLAGE }

    static Npc parse(OptionLine line) {
        if (line.tokens().size() < 3 || !line.tokens().get(0).equals("npc")) {
            throw new DataFormatException("expected 'npc <id> <guide|trader> ...'");
        }
        String id = line.tokens().get(1);
        if (!id.matches("[a-z0-9_]+")) {
            throw new DataFormatException("npc id must be lower case without a namespace, not '" + id + "'");
        }
        OptionLine.Options options = line.optionsFrom(3);
        options.allowOnly(OPTIONS);
        double width = options.positive("width");
        double height = options.positive("height");
        double eye = options.positive("eye");
        if (width > Creature.WIDEST || height > Creature.TALLEST) {
            throw new DataFormatException(id + " would not fit through a door");
        }
        if (eye >= height) {
            throw new DataFormatException("eye must be below height");
        }
        return new Npc(id, choice(Role.class, line.tokens().get(2), "role"), choice(Place.class, options.text("at"), "place"),
                width, height, eye, options.id("voice"), options.has("pitch") ? options.count("pitch") / 100f : 1f);
    }

    private static <E extends Enum<E>> E choice(Class<E> type, String text, String what) {
        try {
            return Enum.valueOf(type, text.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new DataFormatException("unknown " + what + " '" + text + "'");
        }
    }
}
