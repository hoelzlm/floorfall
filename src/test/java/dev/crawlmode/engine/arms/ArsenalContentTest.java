package dev.crawlmode.engine.arms;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.crawlmode.engine.LootItem;
import dev.crawlmode.engine.LootTables;
import dev.crawlmode.engine.LootTier;
import dev.crawlmode.engine.boss.Bosses;
import dev.crawlmode.engine.faction.Factions;
import java.io.IOException;
import java.io.InputStream;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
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
                ARSENAL.draughts().stream().map(Draught::id), ARSENAL.trinkets().stream().map(Trinket::id)).flatMap(ids -> ids).toList();
    }

    private static List<String> allItems() {
        return Stream.concat(usableItems().stream(), ARSENAL.armour().stream().flatMap(set ->
                Stream.of("helmet", "chestplate", "leggings", "boots").map(piece -> set.id() + "_" + piece))).toList();
    }

    @Test
    void everyItemHasAModelAndATexture() {
        assertEquals(List.of(), allItems().stream().filter(id ->
                Stream.of("items/" + id + ".json", "models/item/" + id + ".json", "textures/item/" + id + ".png")
                        .anyMatch(file -> resource("/assets/crawlmode/" + file).isEmpty())).toList());
    }

    @Test
    void everyModelStaysWithinTheSpaceTheClientCanLoad() {
        Pattern corner = Pattern.compile("\"(?:from|to)\":\\s*\\[([^\\]]*)\\]");
        assertEquals(List.of(), allItems().stream().filter(id -> corner.matcher(resource("/assets/crawlmode/models/item/" + id + ".json")).results()
                .flatMap(found -> Stream.of(found.group(1).split(","))).mapToDouble(Double::parseDouble).anyMatch(at -> at < -16 || at > 32)).toList());
    }

    @Test
    void everySetIsSeenWhenWornAndSaysWhatItGives() {
        String lang = resource("/assets/crawlmode/lang/en_us.json");

        assertEquals(List.of(), ARSENAL.armour().stream().map(ArmourSet::id).filter(id ->
                Stream.of("equipment/" + id + ".json", "textures/entity/equipment/humanoid/" + id + ".png",
                        "textures/entity/equipment/humanoid_leggings/" + id + ".png")
                        .anyMatch(file -> resource("/assets/crawlmode/" + file).isEmpty())
                        || !lang.contains("\"tooltip.crawlmode.set." + id + "\"")).toList());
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
    void everyItemIsInALootBoxOrTheTrophyOfABoss() {
        Bosses bosses = Bosses.shipped(Factions.shipped());
        LootTables loot = LootTables.shipped();
        Set<String> found = Stream.concat(bosses.all().stream().flatMap(boss -> boss.trophies().stream()),
                Stream.of(LootTier.values()).flatMap(tier -> loot.entries(tier).stream()).map(LootItem::id)).collect(Collectors.toSet());

        assertEquals(List.of(), allItems().stream().filter(id -> !found.contains("crawlmode:" + id)).toList());
    }

    private static List<String> enchantments() throws IOException, URISyntaxException {
        Path folder = Path.of(ArsenalContentTest.class.getResource("/data/crawlmode/enchantment").toURI());
        try (Stream<Path> files = Files.list(folder)) {
            return files.map(file -> file.getFileName().toString().replace(".json", "")).sorted().toList();
        }
    }

    @Test
    void thirtyEnchantmentsAreExplainedAndCanBeFoundInALootBox() throws IOException, URISyntaxException {
        String lang = resource("/assets/crawlmode/lang/en_us.json");
        LootTables loot = LootTables.shipped();
        Set<String> found = Stream.of(LootTier.values()).flatMap(tier -> loot.entries(tier).stream())
                .flatMap(item -> item.enchants().keySet().stream()).collect(Collectors.toSet());

        assertEquals(30, enchantments().size());
        assertEquals(List.of(), enchantments().stream().filter(id -> !found.contains("crawlmode:" + id)
                || !lang.contains("\"enchantment.crawlmode." + id + "\"")
                || !lang.contains("\"enchantment.crawlmode." + id + ".desc\"")).toList());
    }
}
