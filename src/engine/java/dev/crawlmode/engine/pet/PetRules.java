package dev.crawlmode.engine.pet;

import dev.crawlmode.engine.Clock;
import dev.crawlmode.engine.content.DataFile;
import dev.crawlmode.engine.content.DataFormatException;
import dev.crawlmode.engine.faction.Creature;
import dev.crawlmode.engine.faction.OptionLine;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public record PetRules(String id, double width, double height, double eyeHeight, double speed, String voice, float pitch,
        double health, double healthPerLevel, double damage, double damagePerLevel, double smallest, double largest,
        int grownAt, long restTicks) {
    public static final String RESOURCE = "/data/crawlmode/pet/pet.txt";
    private static final Set<String> OPTIONS = Set.of("width", "height", "eye", "speed", "voice", "pitch", "health",
            "health-per-level", "damage", "damage-per-level", "size", "grown", "rest");

    public static PetRules shipped() {
        return load(DataFile.read(RESOURCE));
    }

    public static PetRules load(DataFile file) {
        List<PetRules> pets = new ArrayList<>();
        file.forEachLine(line -> pets.add(parse(OptionLine.parse(line))));
        if (pets.size() != 1) {
            throw new DataFormatException(file.path() + ": expected exactly one pet, found " + pets.size());
        }
        return pets.getFirst();
    }

    private static PetRules parse(OptionLine line) {
        if (line.tokens().size() < 2 || !line.tokens().get(0).equals("pet")) {
            throw new DataFormatException("expected 'pet <id> ...'");
        }
        OptionLine.Options options = line.optionsFrom(2);
        options.allowOnly(OPTIONS);
        String[] size = options.text("size").split("-", 2);
        if (size.length != 2) {
            throw new DataFormatException("size must be two percentages, like 60-100");
        }
        double smallest = OptionLine.wholeNumber(size[0], "size") / 100.0;
        double largest = OptionLine.wholeNumber(size[1], "size") / 100.0;
        double width = options.positive("width");
        double height = options.positive("height");
        double eye = options.positive("eye");
        int grownAt = options.count("grown");
        if (smallest > largest || width * largest > Creature.WIDEST || height * largest > Creature.TALLEST) {
            throw new DataFormatException("size must grow and still fit through a door");
        }
        if (eye >= height) {
            throw new DataFormatException("eye must be below height");
        }
        if (grownAt < 2) {
            throw new DataFormatException("grown must be a Level above 1");
        }
        return new PetRules(line.tokens().get(1), width, height, eye, options.positive("speed"), options.id("voice"),
                options.has("pitch") ? options.count("pitch") / 100f : 1f, options.positive("health"),
                options.positive("health-per-level"), options.positive("damage"), options.positive("damage-per-level"),
                smallest, largest, grownAt, (long) options.count("rest") * Clock.TICKS_PER_SECOND);
    }

    PetForm formAt(int level) {
        double grown = Math.min(1, (level - 1.0) / (grownAt - 1));
        return new PetForm(health + healthPerLevel * (level - 1), damage + damagePerLevel * (level - 1),
                smallest + (largest - smallest) * grown);
    }

    public List<String> requiredSounds() {
        return List.of(voice + "." + Creature.HURT);
    }
}
