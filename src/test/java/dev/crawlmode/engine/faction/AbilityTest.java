package dev.crawlmode.engine.faction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.crawlmode.engine.content.DataFormatException;
import java.util.List;
import org.junit.jupiter.api.Test;

class AbilityTest {
    private static final String BOMB = "ability bomb_toss lob cooldown=120 windup=12 range=4-14 damage=6 radius=2.5 speed=0.6 "
            + "effect=minecraft:slowness:2:60 look=bomb particle=minecraft:smoke sound=minecraft:entity.tnt.primed";

    private static Ability parse(String line) {
        return Ability.parse(OptionLine.parse(line));
    }

    private static void rejects(String line, String fragment) {
        DataFormatException e = assertThrows(DataFormatException.class, () -> parse(line));
        assertTrue(e.getMessage().contains(fragment), e.getMessage());
    }

    @Test
    void readsEveryNumberOfAnAbilityFromItsLine() {
        assertEquals(new Ability("bomb_toss", AbilityKind.LOB, 120, 12, 0, 4, 14, 6, 2.5, 0.6, 1.0,
                List.of(new AppliedEffect("minecraft:slowness", 2, 60)), "bomb", "minecraft:smoke",
                "minecraft:entity.tnt.primed", Specials.NONE), parse(BOMB));
    }

    @Test
    void readsTheHealthShareAnAbilityWaitsFor() {
        assertEquals(0.4, parse(BOMB + " below=40").healthBelow());
    }

    @Test
    void rejectsAnAbilityThatLacksWhatItsKindNeeds() {
        rejects(BOMB.replace("radius=2.5 ", ""), "'radius'");
        rejects(BOMB.replace("look=bomb ", ""), "'look'");
        rejects(BOMB.replace(" lob ", " yodel "), "yodel");
    }

    @Test
    void rejectsBadValues() {
        rejects(BOMB.replace("4-14", "14-4"), "range");
        rejects(BOMB.replace("4-14", "14"), "range");
        rejects(BOMB.replace("slowness:2:60", "slowness"), "effect");
        rejects(BOMB.replace("cooldown=120", "cooldown=0"), "cooldown");
        rejects(BOMB + " below=140", "below");
        rejects(BOMB + " colour=red", "colour");
    }

    @Test
    void rejectsAWindupTooShortToSee() {
        rejects(BOMB.replace("windup=12", "windup=2"), "windup");
    }

    @Test
    void aBlastHurtsHalfAsMuchAtItsEdgeAndNotBeyond() {
        Ability bomb = parse(BOMB);

        assertEquals(6, bomb.damageAt(0));
        assertEquals(3, bomb.damageAt(2.5));
        assertEquals(0, bomb.damageAt(2.6));
    }

    @Test
    void aBlastThatCarriesAnEffectSplashesInsteadOfExploding() {
        assertFalse(parse(BOMB).explodes());
        assertTrue(parse(BOMB.replace("effect=minecraft:slowness:2:60 ", "")).explodes());
    }

    @Test
    void aJetReachesOnlyWhatIsAheadAndNear() {
        Ability steam = parse("ability steam jet cooldown=90 windup=10 active=20 range=0-5 damage=3 "
                + "particle=minecraft:cloud sound=minecraft:block.fire.extinguish");

        assertTrue(steam.jetReaches(4, 1));
        assertFalse(steam.jetReaches(6, 1));
        assertFalse(steam.jetReaches(4, 0.5));
    }
}
