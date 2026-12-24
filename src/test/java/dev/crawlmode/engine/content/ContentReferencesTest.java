package dev.crawlmode.engine.content;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.crawlmode.engine.LootTables;
import dev.crawlmode.engine.SafeRoomRules;
import dev.crawlmode.engine.boss.Bosses;
import dev.crawlmode.engine.calling.CallingRules;
import dev.crawlmode.engine.faction.Creatures;
import dev.crawlmode.engine.faction.Factions;
import dev.crawlmode.engine.floorgen.FloorFile;
import dev.crawlmode.engine.floorgen.FloorSpec;
import dev.crawlmode.engine.floorgen.TemplateLibrary;
import java.io.StringReader;
import java.util.List;
import org.junit.jupiter.api.Test;

class ContentReferencesTest {
    private static final String FACTIONS = """
            ability rally rally cooldown=9 windup=9 radius=9 effect=minecraft:speed:1:9 particle=minecraft:flame sound=minecraft:entity.pig.hurt
            faction a floor=1 name="A"
            mob a grunt entity=minecraft:zombie name="G" health=1 damage=1 weight=3 mainhand=minecraft:stone_sword
            mob a elite entity=minecraft:husk name="E" health=1 damage=1 weight=2
            mob a shaman entity=minecraft:witch name="S" health=1 damage=1 weight=1 ability=rally
            faction b floor=1 name="B"
            mob b grunt entity=minecraft:zombie name="G" health=1 damage=1 weight=3
            mob b elite entity=minecraft:husk name="E" health=1 damage=1 weight=2
            mob b shaman entity=minecraft:witch name="S" health=1 damage=1 weight=1 ability=rally
            """;
    private static final String MORE_FACTIONS = """
            # minecraft:wtich in a comment is not a use
            faction c floor=1 name="C"
            mob c grunt entity=minecraft:zombie name="G" health=1 damage=1 weight=3
            mob c elite entity=minecraft:husk name="E" health=1 damage=1 weight=2
            mob c shaman entity=minecraft:wtich name="S" health=1 damage=1 weight=1 ability=rally
            """;

    private static final String SIGNATURES = """
            ability t topple cooldown=9 windup=20 active=4 range=0-9 damage=1 radius=1 particle=minecraft:flame sound=minecraft:entity.pig.hurt
            ability o overload cooldown=9 windup=20 damage=1 radius=1 breaks=1 stun=1 particle=minecraft:flame sound=minecraft:entity.pig.hurt
            ability r rockfall cooldown=9 windup=20 damage=1 radius=1 count=1 look=shot particle=minecraft:flame sound=minecraft:entity.pig.hurt
            """;

    @Test
    void anEntityIsTracedToItsFileAndLine() {
        ContentReferences references = new ContentReferences().factions(
                Factions.load(new StringReader(FACTIONS + MORE_FACTIONS)),
                List.of(new DataFile("factions.txt", FACTIONS), new DataFile("more.txt", MORE_FACTIONS)));

        assertTrue(references.all().contains(
                new ContentReference(ContentReference.Kind.ENTITY, "minecraft:wtich", "more.txt line 5")));
    }

    @Test
    void factionGearIsAnItemReference() {
        ContentReferences references = new ContentReferences().factions(
                Factions.load(new StringReader(FACTIONS + MORE_FACTIONS)), List.of(new DataFile("factions.txt", FACTIONS)));

        assertTrue(references.all().contains(
                new ContentReference(ContentReference.Kind.ITEM, "minecraft:stone_sword", "factions.txt line 3")));
    }

    @Test
    void theEffectParticleAndSoundOfAnAbilityAreReferenced() {
        List<ContentReference> references = new ContentReferences().factions(
                Factions.load(new StringReader(FACTIONS + MORE_FACTIONS)), List.of(new DataFile("factions.txt", FACTIONS))).all();

        assertTrue(references.contains(
                new ContentReference(ContentReference.Kind.PARTICLE, "minecraft:flame", "factions.txt line 1")));
        assertTrue(references.contains(
                new ContentReference(ContentReference.Kind.SOUND, "minecraft:entity.pig.hurt", "factions.txt line 1")));
        assertTrue(references.stream().anyMatch(
                reference -> reference.kind() == ContentReference.Kind.EFFECT && reference.id().equals("minecraft:speed")));
    }

    @Test
    void theVoiceOfACreatureNeedsAHurtAndADeathSound() {
        String line = "creature imp width=1 height=1 eye=0.8 speed=0.3 voice=minecraft:entity.pig";
        List<ContentReference> references = new ContentReferences().creatures(
                Creatures.load(new StringReader(line)), List.of(new DataFile("creatures.txt", line))).all();

        assertEquals(List.of("minecraft:entity.pig.hurt", "minecraft:entity.pig.death"),
                references.stream().map(ContentReference::id).toList());
    }

    @Test
    void bossEntityAndGearAreReferenced() {
        String bosses = """
                boss a entity=minecraft:ravager name="X" health=9 damage=1 tier=gold reveals=true bar=red signature=t head=minecraft:iron_helmet
                boss b entity=minecraft:zombie name="Y" health=9 damage=1 tier=gold bar=red signature=o
                boss c entity=minecraft:zombie name="Z" health=9 damage=1 tier=gold bar=red signature=r
                phase a from=100 ability=t
                phase a from=50 ability=t
                phase b from=100 ability=o
                phase b from=50 ability=o
                phase c from=100 ability=r
                phase c from=50 ability=r
                """;
        Factions factions = Factions.load(new StringReader(FACTIONS + MORE_FACTIONS + SIGNATURES));
        ContentReferences references = new ContentReferences().bosses(
                Bosses.load(new StringReader(bosses), factions), List.of(new DataFile("bosses.txt", bosses)));

        assertEquals(List.of(
                new ContentReference(ContentReference.Kind.ENTITY, "minecraft:ravager", "bosses.txt line 1"),
                new ContentReference(ContentReference.Kind.ENTITY, "minecraft:zombie", "bosses.txt line 2"),
                new ContentReference(ContentReference.Kind.ITEM, "minecraft:iron_helmet", "bosses.txt line 1")), references.all());
    }

    @Test
    void lootItemsAndEnchantmentsAreReferencedButAidsAreNot() {
        String loot = """
                copper rolls 1
                copper aid echo_chime weight=1
                silver rolls 1
                silver gear minecraft:bow weight=1
                gold rolls 1
                gold gear minecraft:bow weight=1 enchant=crawlmode:seeking:2
                radiant rolls 1
                radiant food minecraft:bread weight=1
                midnight rolls 1
                midnight food minecraft:bread weight=1
                jackpot rolls 1
                jackpot food minecraft:bread weight=1
                """;
        ContentReferences references = new ContentReferences().loot(
                LootTables.load(new StringReader(loot)), List.of(new DataFile("loot.txt", loot)));

        assertEquals(List.of(
                new ContentReference(ContentReference.Kind.ITEM, "minecraft:bow", "loot.txt line 4"),
                new ContentReference(ContentReference.Kind.ITEM, "minecraft:bread", "loot.txt line 8"),
                new ContentReference(ContentReference.Kind.ENCHANTMENT, "crawlmode:seeking", "loot.txt line 6")), references.all());
    }

    @Test
    void safeRoomFoodAndPantryAreReferenced() {
        String rules = """
                regeneration | 0
                buffet-cooldown-ticks | 1
                food | minecraft:bread | 1
                pantry | minecraft:apple | 1
                """;
        ContentReferences references = new ContentReferences().safeRoom(
                SafeRoomRules.load(new StringReader(rules)), new DataFile("rules.txt", rules));

        assertEquals(List.of(
                new ContentReference(ContentReference.Kind.ITEM, "minecraft:bread", "rules.txt line 3"),
                new ContentReference(ContentReference.Kind.ITEM, "minecraft:apple", "rules.txt line 4")), references.all());
    }

    @Test
    void theGiftsOfCallingsAreReferenced() {
        assertTrue(new ContentReferences().callings(CallingRules.shipped(), DataFile.read(CallingRules.RESOURCE)).all().stream()
                .anyMatch(reference -> reference.kind() == ContentReference.Kind.ITEM && reference.id().equals("crawlmode:short_fuse")
                        && reference.place().contains("callings.txt line")));
    }

    @Test
    void theAnimalsInAnAquariumAreReferenced() {
        FloorSpec arcade = FloorSpec.forFloor(5).orElseThrow();
        assertTrue(new ContentReferences().dwellers(List.of(TemplateLibrary.shipped(arcade)), List.of(FloorFile.TEMPLATES.of(arcade))).all().stream()
                .anyMatch(reference -> reference.kind() == ContentReference.Kind.ENTITY && reference.id().equals("minecraft:tropical_fish")
                        && reference.place().contains("floors/5/templates.txt line")));
    }

    @Test
    void anIdIsNotFoundInsideALongerId() {
        DataFile file = new DataFile("f.txt", "x minecraft:bow_stand\ny minecraft:bow weight=1");

        assertEquals(2, file.lineOf("minecraft:bow").orElseThrow());
    }
}
