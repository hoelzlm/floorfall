package dev.crawlmode.engine.floorgen;

import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.crawlmode.engine.ModId;
import dev.crawlmode.engine.content.DataFile;
import java.util.List;
import java.util.function.Predicate;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class FloorSoundsTest {
    private static void assertSoundsWherever(Predicate<FloorTemplate> needed, String... sounds) {
        List<FloorSpec> floors = FloorSpec.ALL.stream().filter(spec -> {
            TemplateLibrary templates = TemplateLibrary.shipped(spec);
            return Stream.of(templates.rooms(), templates.corridors()).flatMap(List::stream).anyMatch(needed);
        }).toList();
        assertTrue(!floors.isEmpty());
        floors.forEach(spec -> {
            String path = "/assets/" + ModId.assetsOf("floor_" + spec.floor()) + "/sounds.json";
            String text = DataFile.read(path).text();
            Stream.of(sounds).forEach(sound -> assertTrue(text.contains("\"" + sound + "\""), path + " lacks " + sound));
        });
    }

    @Test
    void everyFloorWithHeatersSoundsItsOwnFreeze() {
        assertSoundsWherever(template -> !template.heaters().isEmpty(), "freeze_alarm", "freeze_blast");
    }

    @Test
    void everyFloorWithTracksSoundsItsOwnTrain() {
        assertSoundsWherever(template -> template.track().isPresent(), "train_bell", "train_rumble", "train_horn");
    }
}
