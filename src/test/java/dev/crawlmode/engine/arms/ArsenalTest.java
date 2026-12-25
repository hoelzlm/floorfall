package dev.crawlmode.engine.arms;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import dev.crawlmode.engine.content.DataFormatException;
import java.io.StringReader;
import java.util.List;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

class ArsenalTest {
    private static final String VALID = """
            # comment
            weapon hammer ability=slam attack=9 speed=0.9 durability=420 cooldown=8 power=10 reach=5
            explosive stick effect=blast power=16 radius=4 fuse=2 self=0.5

            potion red gives=health percent=50
            potions cooldown=45
            armour stunt helmet=2 chestplate=6 leggings=5 boots=2 durability=20 gives=rescue self_blast=0.25 cooldown=300
            """;

    private static Arsenal load(String text) {
        return Arsenal.load(new StringReader(text));
    }

    private static String errorOf(String text) {
        return assertThrows(DataFormatException.class, () -> load(text)).getMessage();
    }

    @Test
    void aWeaponLineGivesItsMeleeNumbersCooldownAndAbility() {
        assertEquals(new SignatureWeapon("hammer", 9, 0.9, 420, 8, new WeaponAbility.Slam(10, 5)),
                load(VALID).weapons().getFirst());
    }

    @Test
    void anExplosiveLineGivesItsBlastAndPayload() {
        assertEquals(new Explosive("stick", 16, 4, 0.5, new Payload.Blast(2)), load(VALID).explosives().getFirst());
    }

    @Test
    void everyPotionSharesTheOneCooldown() {
        Arsenal arsenal = load(VALID);

        assertEquals(List.of(new Draught("red", new Sip.Health(50))), arsenal.draughts());
        assertEquals(45, arsenal.draughtCooldownSeconds());
    }

    @Test
    void theArmourLineGivesTheSetEffect() {
        assertEquals(List.of(new ArmourSet("stunt", 2, 6, 5, 2, 20, new SetPower.Rescue(0.25, 300))), load(VALID).armour());
    }

    @Test
    void aBadLineIsReportedWithItsNumber() {
        assertEquals("arms.txt line 2: unknown ability 'juggle'", errorOf("\nweapon hammer ability=juggle"));
        assertEquals("arms.txt line 1: unknown entry 'spoon'", errorOf("spoon big size=3"));
    }

    @Test
    void aMissingUnknownRepeatedOrNonPositiveNumberIsRejected() {
        String start = "weapon hammer ability=slam attack=9 speed=0.9 durability=420 cooldown=8 ";
        assertEquals("arms.txt line 1: missing 'reach'", errorOf(start + "power=10"));
        assertEquals("arms.txt line 1: unknown option 'jump'", errorOf(start + "power=10 reach=5 jump=2"));
        assertEquals("arms.txt line 1: 'power' given twice", errorOf(start + "power=10 power=11 reach=5"));
        assertEquals("arms.txt line 1: 'power' must be a number above 0", errorOf(start + "power=0 reach=5"));
        assertEquals("arms.txt line 1: 'power' must be a number above 0", errorOf(start + "power=NaN reach=5"));
    }

    @Test
    void onlyTheShareOfTheThrowerMayBeNone() {
        assertEquals(0, load(VALID + "explosive hug effect=heal power=8 radius=4 self=0 each=2 most=10").explosives().getLast().selfShare());
        assertEquals("arms.txt line 1: 'radius' must be a number above 0",
                errorOf("explosive hug effect=heal power=8 radius=0 self=0 each=2 most=10"));
    }

    @Test
    void anIdUsedTwiceIsRejected() {
        String line = "explosive stick effect=blast power=16 radius=4 fuse=2 self=0.5\n";
        assertEquals("arms.txt line 2: 'stick' is defined twice", errorOf(line + line));
    }

    @Test
    void aFileWithoutArmourOrPotionCooldownIsRejected() {
        assertEquals("missing 'armour'", errorOf("potions cooldown=45"));
        assertEquals("missing 'potions'",
                errorOf("armour stunt helmet=2 chestplate=6 leggings=5 boots=2 durability=20 gives=rescue self_blast=0.25 cooldown=300"));
    }

    @Test
    void noTwoShippedWeaponsShareAnAbilityAndFifteenPayloadsAreDistinct() {
        Arsenal arsenal = Arsenal.shipped();

        assertEquals(arsenal.weapons().size(),
                arsenal.weapons().stream().map(w -> w.ability().getClass()).collect(Collectors.toSet()).size());
        assertEquals(37, arsenal.weapons().size());
        assertEquals(15, arsenal.explosives().stream().map(e -> e.payload().getClass()).collect(Collectors.toSet()).size());
        assertEquals(15, arsenal.explosives().size());
        assertEquals(8, arsenal.draughts().stream().map(d -> d.sip().getClass()).collect(Collectors.toSet()).size());
        assertEquals(8, arsenal.draughts().size());
    }

    @Test
    void whatAPotionGivesEndsBeforeTheNextOneCanBeDrunk() {
        assertEquals("'mocha' lasts longer than the cooldown of the potions",
                errorOf(VALID + "potion mocha gives=rush seconds=40 swings=40 steps=30 crash=5"));
    }

    @Test
    void noStatueTakesNoDamageAtAll() {
        assertEquals("arms.txt line 1: 'softer' must be a share below 100 percent",
                errorOf("potion rock gives=statue seconds=6 softer=100"));
    }

    @Test
    void theShippedArsenalHasFiveSetsThatEachGiveSomethingElse() {
        assertEquals(5, Arsenal.shipped().armour().stream().map(set -> set.power().getClass()).collect(Collectors.toSet()).size());
    }
}
