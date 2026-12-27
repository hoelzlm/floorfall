package dev.crawlmode.engine.marble;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.crawlmode.engine.boss.Lair;
import dev.crawlmode.engine.boss.Lane;
import dev.crawlmode.engine.faction.Ability;
import dev.crawlmode.engine.faction.OptionLine;
import java.util.Random;
import org.junit.jupiter.api.Test;

class PrivateViewTest {
    private static final Lair LAIR = new Lair(0, 0, 16, 16);
    private static final Ability ABILITY = Ability.parse(OptionLine.parse(
            "ability view private_view cooldown=100 windup=50 active=48 count=4 radius=1.8 damage=12 particle=minecraft:end_rod sound=minecraft:entity.illusioner.cast_spell"));

    private static PrivateView view(long seed, double x, double z) {
        return PrivateView.of(ABILITY, LAIR, x, z, new Random(seed)::nextInt);
    }

    @Test
    void theFirstBeamGoesWhereItsTargetStands() {
        for (int seed = 0; seed < 100; seed++) {
            assertTrue(view(seed, 4.5, 11.5).beams().getFirst().covers(4.5, 11.5, 0), "seed " + seed);
        }
    }

    @Test
    void theFramesAreShownAndFireOneAfterTheOtherAndAllAreShownBeforeTheFirstFires() {
        PrivateView view = view(1, 8, 8);
        for (int frame = 1; frame < view.beams().size(); frame++) {
            assertTrue(view.shownAt(frame) > view.shownAt(frame - 1));
            assertTrue(view.firesAt(frame) > view.firesAt(frame - 1));
        }
        assertEquals(view.windup(), view.firesAt(0));
        assertTrue(view.shownAt(view.beams().size() - 1) < view.windup());
    }

    @Test
    void thereIsAlwaysFloorNoBeamReaches() {
        for (int seed = 0; seed < 200; seed++) {
            PrivateView view = view(seed, 8, 8);
            boolean dry = false;
            for (double x = 1.5; x < 15 && !dry; x++) {
                for (double z = 1.5; z < 15 && !dry; z++) {
                    double atX = x;
                    double atZ = z;
                    dry = view.beams().stream().noneMatch(beam -> beam.covers(atX, atZ, 0.2));
                }
            }
            assertTrue(dry, "seed " + seed);
        }
    }

    @Test
    void theBeamsCrossTheLairFromWallToWall() {
        for (Lane beam : view(3, 8, 8).beams()) {
            assertEquals(14, beam.length());
        }
    }
}
