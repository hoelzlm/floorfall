package dev.crawlmode.engine.pet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.crawlmode.engine.content.DataFile;
import dev.crawlmode.engine.content.DataFormatException;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class PetRulesTest {
    private static final String CUB = "pet cub width=0.8 height=0.8 eye=0.5 speed=0.3 voice=minecraft:entity.wolf health=10"
            + " health-per-level=2 damage=3 damage-per-level=0.5 size=60-110 grown=11 rest=60";

    private static PetRules load(String text) {
        return PetRules.load(new DataFile("pet.txt", text));
    }

    @Test
    void healthAndDamageKeepGrowingButSizeStopsWhenGrown() {
        PetForm half = load(CUB).formAt(6);
        assertEquals(20, half.health());
        assertEquals(5.5, half.damage());
        assertEquals(0.85, half.size(), 1e-9);
        assertEquals(1.1, load(CUB).formAt(30).size(), 1e-9);
        assertEquals(68, load(CUB).formAt(30).health());
    }

    @Test
    void badLinesAreRefused() {
        for (String bad : List.of(CUB.replace("60-110", "110-60"), CUB.replace("60-110", "60-400"), CUB.replace("eye=0.5", "eye=0.9"),
                CUB.replace("grown=11", "grown=1"), CUB + " mood=good", CUB.replace(" rest=60", ""))) {
            DataFormatException e = assertThrows(DataFormatException.class, () -> load(bad));
            assertTrue(e.getMessage().startsWith("pet.txt line 1: "), e.getMessage());
        }
        assertThrows(DataFormatException.class, () -> load(CUB + "\n" + CUB));
        assertThrows(DataFormatException.class, () -> load("# nothing"));
    }

    @Test
    void theShippedPetAndItsEggHaveALookANameAndAWayToBeFound() {
        String id = PetRules.shipped().id();
        String lang = DataFile.read("/assets/crawlmode/lang/en_us.json").text();
        assertTrue(lang.contains("\"entity.crawlmode." + id + "\"") && lang.contains("\"item.crawlmode.pet_egg\""));
        assertEquals(List.of(), Stream.of("creature/" + id + ".json", "textures/entity/" + id + ".png", "items/pet_egg.json",
                "models/item/pet_egg.json", "textures/item/pet_egg.png")
                .filter(file -> PetRulesTest.class.getResource("/assets/crawlmode/" + file) == null).toList());
        String loot = DataFile.read("/data/crawlmode/loot/tables.txt").text();
        assertTrue(loot.contains("gold gear crawlmode:pet_egg ") && loot.contains("radiant gear crawlmode:pet_egg "));
    }
}
