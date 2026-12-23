package dev.crawlmode.engine.arms;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class ArsenalContentTest {
    private static final Arsenal ARSENAL = Arsenal.shipped();

    private static String resource(String path) {
        try (InputStream in = ArsenalContentTest.class.getResourceAsStream(path)) {
            return in == null ? "" : new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private static List<String> usableItems() {
        return Stream.of(ARSENAL.weapons().stream().map(SignatureWeapon::id), ARSENAL.explosives().stream().map(Explosive::id),
                ARSENAL.draughts().stream().map(Draught::id)).flatMap(ids -> ids).toList();
    }

    private static List<String> allItems() {
        return Stream.concat(usableItems().stream(), Stream.of("helmet", "chestplate", "leggings", "boots")
                .map(piece -> ARSENAL.armour().id() + "_" + piece)).toList();
    }

    @Test
    void everyItemHasAModelAndATexture() {
        assertEquals(List.of(), allItems().stream().filter(id ->
                Stream.of("items/" + id + ".json", "models/item/" + id + ".json", "textures/item/" + id + ".png")
                        .anyMatch(file -> resource("/assets/crawlmode/" + file).isEmpty())).toList());
    }

    @Test
    void everyItemHasANameAndSaysWhatItDoes() {
        String lang = resource("/assets/crawlmode/lang/en_us.json");

        assertEquals(List.of(), allItems().stream()
                .filter(id -> !lang.contains("\"item.crawlmode." + id + "\"") || !lang.contains("\"item.crawlmode." + id + ".flavour\"")).toList());
        assertEquals(List.of(), usableItems().stream()
                .filter(id -> !lang.contains("\"item.crawlmode." + id + ".effect\"")).toList());
    }

    @Test
    void everyItemCanBeFoundInALootBox() {
        String loot = resource("/data/crawlmode/loot/tables.txt");

        assertEquals(List.of(), allItems().stream().filter(id -> !loot.contains(" gear crawlmode:" + id + " ")).toList());
    }
}
