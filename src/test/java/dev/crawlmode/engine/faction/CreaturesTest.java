package dev.crawlmode.engine.faction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.crawlmode.engine.content.DataFormatException;
import dev.crawlmode.engine.floorgen.FloorSpec;
import java.io.IOException;
import java.io.StringReader;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

class CreaturesTest {
    private static final String IMP = "creature imp width=0.7 height=1.3 eye=1.0 speed=0.3 keep=9 steady=40 voice=minecraft:entity.piglin pitch=150";

    private static Creatures load(String text) {
        return Creatures.load(new StringReader(text));
    }

    private static Creatures shipped() {
        return Creatures.shipped();
    }

    private static List<MobDef> shippedMobs() {
        return Factions.shipped().all().stream()
                .flatMap(f -> f.mobs().values().stream()).toList();
    }

    private static void rejects(String text, String fragment) {
        DataFormatException e = assertThrows(DataFormatException.class, () -> load(text));
        assertTrue(e.getMessage().contains(fragment), e.getMessage());
    }

    @Test
    void readsACreatureFromItsLine() {
        assertEquals(new Creature("imp", 0.7, 1.3, 1.0, 0.3, 9, 0.4, "minecraft:entity.piglin", 1.5f, Flight.NONE, Behaviour.WALKER, false, false),
                load("# a comment\n\n" + IMP).creature("imp").orElseThrow());
    }

    @Test
    void aCreatureWithoutADistanceToKeepFightsUpClose() {
        assertFalse(load(IMP.replace("keep=9 ", "")).creature("imp").orElseThrow().keepsDistance());
    }

    @Test
    void rejectsACreatureThatDoesNotFitThroughADoor() {
        rejects(IMP.replace("width=0.7", "width=2.4"), "door");
        rejects(IMP.replace("height=1.3", "height=3.1"), "door");
    }

    @Test
    void aCreatureThatNeverLeavesItsLairMayBeLargerThanADoorButNotThanItsRoom() {
        assertTrue(load(IMP.replace("width=0.7 height=1.3", "width=2.9 height=4.5 lair=true")).creature("imp").orElseThrow().keepsToItsLair());
        rejects(IMP.replace("width=0.7", "width=3.2 lair=true"), "room");
        rejects(IMP.replace("height=1.3", "height=5.1 lair=true"), "room");
        rejects(IMP + " lair=yes", "lair must be true or false");
    }

    @Test
    void aCreatureSaysHowItBehaves() {
        assertEquals(Behaviour.GHOST, load(IMP + " behaviour=ghost").creature("imp").orElseThrow().behaviour());
        assertEquals(Behaviour.FLYER, load(IMP + " behaviour=flyer hover=2").creature("imp").orElseThrow().behaviour());
        rejects(IMP + " behaviour=teapot", "teapot");
        rejects(IMP + " hover=2", "flyer");
        rejects(IMP + " behaviour=flyer", "hover");
    }

    @Test
    void rejectsBadLinesWithTheirNumber() {
        rejects(IMP + "\n" + IMP, "line 2: duplicate");
        rejects(IMP.replace("speed=0.3", "speed=fast"), "line 1: speed");
        rejects(IMP.replace("eye=1.0", "eye=1.4"), "eye");
        rejects(IMP.replace(" voice=minecraft:entity.piglin", ""), "voice");
        rejects(IMP + " hat=red", "hat");
    }

    @Test
    void everyRankOfEveryFloorIsACreatureOfItsOwn() {
        for (FloorSpec spec : FloorSpec.ALL) {
            List<MobDef> mobs = Factions.shipped().forFloor(spec.floor()).stream()
                    .flatMap(f -> f.mobs().values().stream()).toList();

            assertTrue(mobs.stream().allMatch(m -> m.entity().startsWith(Bodies.OWN)), mobs.toString());
            assertEquals(mobs.size(), mobs.stream().map(MobDef::entity).distinct().count(), "Floor " + spec.floor());
        }
    }

    @Test
    void everyOwnCreatureAFactionNamesExists() {
        Creatures creatures = shipped();
        for (MobDef mob : shippedMobs()) {
            if (mob.entity().startsWith(Bodies.OWN)) {
                assertTrue(creatures.creature(mob.entity().substring(Bodies.OWN.length())).isPresent(), mob.entity());
            }
        }
    }

    @Test
    void everyCreatureHasAShapeATextureAndAName() throws IOException {
        String names = LanguageFiles.text();
        for (Creature creature : shipped().all()) {
            assertNotNull(CreaturesTest.class.getResource("/assets/crawlmode/creature/" + creature.id() + ".json"), creature.id());
            assertNotNull(CreaturesTest.class.getResource("/assets/crawlmode/textures/entity/" + creature.id() + ".png"), creature.id());
            assertTrue(names.contains("\"entity.crawlmode." + creature.id() + "\""), creature.id());
        }
    }

    @Test
    void everyMissileAndPuddleLookHasATexture() {
        Set<AbilityKind> lying = Set.of(AbilityKind.RAIL_TRAP, AbilityKind.RAIL_SINKHOLE, AbilityKind.FINALE_BLAZE_TRAIL);
        Set<String> textures = Factions.shipped().abilities().stream().filter(ability -> !ability.look().isEmpty())
                .map(ability -> (lying.contains(ability.kind()) ? "puddle/" : "missile/") + ability.look()).collect(Collectors.toSet());
        assertFalse(textures.isEmpty());
        for (String texture : textures) {
            assertNotNull(CreaturesTest.class.getResource("/assets/crawlmode/textures/entity/" + texture + ".png"), texture);
        }
    }

    @Test
    void everyPuddleHasATexture() {
        List<Ability> puddles = Factions.shipped().abilities().stream()
                .filter(ability -> ability.kind() == AbilityKind.PUDDLE || ability.kind() == AbilityKind.HOTHOUSE_NECTAR).toList();
        assertFalse(puddles.isEmpty());
        for (Ability puddle : puddles) {
            assertNotNull(CreaturesTest.class.getResource("/assets/crawlmode/textures/entity/puddle/" + puddle.look() + ".png"), puddle.id());
        }
    }
}
