package dev.crawlmode.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class LootBoxLookTest {
    private static final String ASSETS = "/assets/crawlmode/";

    private static byte[] bytes(String path) throws IOException {
        try (InputStream in = LootBoxLookTest.class.getResourceAsStream(ASSETS + path)) {
            assertTrue(in != null, "missing " + path);
            return in.readAllBytes();
        }
    }

    private static String text(String path) throws IOException {
        return new String(bytes(path), StandardCharsets.UTF_8);
    }

    @ParameterizedTest
    @EnumSource(LootTier.class)
    void everyTierHasItsOwnModelsAndNoVanillaPicture(LootTier tier) throws IOException {
        String name = tier.key() + "_loot_box";
        String item = text("items/" + name + ".json");
        assertTrue(item.contains("crawlmode:item/" + name + "\""), item);
        assertTrue(item.contains("crawlmode:item/" + name + "_box\""), item);
        for (String model : List.of(name, name + "_box")) {
            String json = text("models/item/" + model + ".json");
            assertTrue(json.contains("crawlmode:item/" + model), json);
            assertFalse(json.contains("minecraft:item/") && !json.contains("minecraft:item/generated"), json);
        }
        assertTrue(text("lang/en_us.json").contains("\"item.crawlmode." + name + "\": \"" + tier.boxName() + "\""));
    }

    @Test
    void noTwoTiersShareAPicture() throws IOException {
        Set<String> pictures = new HashSet<>();
        for (LootTier tier : LootTier.values()) {
            for (String kind : List.of("_loot_box", "_loot_box_box")) {
                pictures.add(new String(bytes("textures/item/" + tier.key() + kind + ".png"), StandardCharsets.ISO_8859_1));
            }
        }
        assertEquals(2 * LootTier.values().length, pictures.size());
    }
}
