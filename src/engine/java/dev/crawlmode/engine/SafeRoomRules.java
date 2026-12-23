package dev.crawlmode.engine;

import dev.crawlmode.engine.content.DataFile;
import dev.crawlmode.engine.content.DataFormatException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public record SafeRoomRules(int regenerationAmplifier, long buffetCooldownTicks, List<LootItem> food,
        List<LootItem> pantry) {
    private static final String REGENERATION = "regeneration";
    private static final String BUFFET_COOLDOWN = "buffet-cooldown-ticks";
    private static final String FOOD = "food";
    private static final String PANTRY = "pantry";

    public static final int NO_REGENERATION = -1;
    public static final SafeRoomRules NONE = new SafeRoomRules(NO_REGENERATION, 0, List.of(), List.of());

    public SafeRoomRules {
        if (regenerationAmplifier < NO_REGENERATION || buffetCooldownTicks < 0) {
            throw new DataFormatException("invalid Safe Room rules");
        }
        food = List.copyOf(food);
        pantry = List.copyOf(pantry);
    }

    public boolean regenerates() {
        return regenerationAmplifier != NO_REGENERATION;
    }

    public static SafeRoomRules load(Reader reader) {
        Map<String, Long> numbers = new HashMap<>();
        List<LootItem> food = new ArrayList<>();
        List<LootItem> pantry = new ArrayList<>();
        DataFile.of("rules.txt", reader).forEachLine(line -> {
            String[] parts = line.split("\\|");
            String key = parts[0].strip();
            switch (key) {
                case REGENERATION, BUFFET_COOLDOWN -> numbers.put(key, number(parts, 2));
                case FOOD -> food.add(foodItem(FOOD, parts));
                case PANTRY -> pantry.add(foodItem(PANTRY, parts));
                default -> throw new DataFormatException("unknown key '" + key + "'");
            }
        });
        if (!numbers.keySet().containsAll(Set.of(REGENERATION, BUFFET_COOLDOWN))) {
            throw new DataFormatException("missing 'regeneration' or 'buffet-cooldown-ticks'");
        }
        if (food.isEmpty()) {
            throw new DataFormatException("no food entries");
        }
        return new SafeRoomRules(numbers.get(REGENERATION).intValue(), numbers.get(BUFFET_COOLDOWN), food, pantry);
    }

    private static long number(String[] parts, int expected) {
        if (parts.length != expected) {
            throw new DataFormatException("expected " + expected + " fields");
        }
        try {
            long value = Long.parseLong(parts[expected - 1].strip());
            if (value < 0) {
                throw new DataFormatException("must not be negative");
            }
            return value;
        } catch (NumberFormatException e) {
            throw new DataFormatException("not a number '" + parts[expected - 1].strip() + "'");
        }
    }

    private static LootItem foodItem(String key, String[] parts) {
        if (parts.length != 3) {
            throw new DataFormatException("expected '" + key + " | id | count'");
        }
        int count = (int) number(new String[] {parts[0], parts[2]}, 2);
        String id = parts[1].strip();
        if (count < 1 || id.isEmpty()) {
            throw new DataFormatException("expected '" + key + " | id | count' with count of at least 1");
        }
        return new LootItem(LootItem.Kind.FOOD, id, count, Map.of());
    }
}
