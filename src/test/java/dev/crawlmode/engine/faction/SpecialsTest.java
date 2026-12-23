package dev.crawlmode.engine.faction;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.crawlmode.engine.content.DataFormatException;
import org.junit.jupiter.api.Test;

class SpecialsTest {
    private static final String SIGHTS = " cooldown=60 windup=10 particle=minecraft:smoke sound=minecraft:entity.tnt.primed";
    private static final String BROOD = "ability lay brood into=grubling count=2 uses=3" + SIGHTS;
    private static final String VOLLEY = "ability needles volley count=3 range=2-9 damage=2 speed=1 look=needle" + SIGHTS;

    private static Ability parse(String line) {
        return Ability.parse(OptionLine.parse(line));
    }

    private static void rejects(String line, String fragment) {
        DataFormatException e = assertThrows(DataFormatException.class, () -> parse(line));
        assertTrue(e.getMessage().contains(fragment), e.getMessage());
    }

    @Test
    void readsWhatABroodBringsAndHowOften() {
        assertEquals(new Specials("grubling", 2, 3, 0, 0, 0, 0, 0), parse(BROOD).specials());
    }

    @Test
    void aBroodWithoutACapIsRefused() {
        rejects(BROOD.replace(" uses=3", ""), "'uses'");
        rejects(BROOD.replace(" count=2", ""), "'count'");
    }

    @Test
    void aHatchingNeedsToSayWhenAndIntoWhat() {
        rejects("ability cocoon hatch into=reaver" + SIGHTS, "'after'");
        rejects("ability cocoon hatch after=600" + SIGHTS, "'into'");
    }

    @Test
    void aVolleyFansOutEvenlyAroundItsAim() {
        assertArrayEquals(new double[] {-Specials.FAN_STEP, 0, Specials.FAN_STEP}, parse(VOLLEY).specials().fan());
    }
}
