package dev.crawlmode.engine.ending;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class CurtainTest {
    private static Show show(Scene scene, long left) {
        return new Show(scene, 1, left, 200);
    }

    @Test
    void theStageIsClearedOnceTheFloorHasFallen() {
        assertEquals(Curtain.Act.GOES_ON, Curtain.act(show(Scene.FALL, 1), true, true));
        assertEquals(Curtain.Act.COMES_DOWN, Curtain.act(show(Scene.FALL, 0), true, true));
    }

    @Test
    void nothingOfAShowIsTakenIntoAnotherLevel() {
        for (Scene scene : Scene.values()) {
            assertEquals(Curtain.Act.COMES_DOWN, Curtain.act(show(scene, 50), false, true), scene.name());
            assertEquals(Curtain.Act.COMES_DOWN, Curtain.act(show(scene, 50), false, false), scene.name());
        }
    }

    @Test
    void aCrawlerWhoRespawnsInTheMiddleSeesItWhereTheyStandNow() {
        assertEquals(Curtain.Act.STARTS_OVER, Curtain.act(show(Scene.UPHEAVAL, 50), true, false));
        assertEquals(Curtain.Act.STARTS_OVER, Curtain.act(show(Scene.CRUMBLING, 50), true, false));
        assertFalse(Curtain.goesOn(show(Scene.UPHEAVAL, 50), show(Scene.UPHEAVAL, 48), true, false));
    }

    @Test
    void theSameShowGoesOnAndTheFallFollowsTheCrumbling() {
        assertTrue(Curtain.goesOn(show(Scene.CRUMBLING, 50), show(Scene.CRUMBLING, 48), true, true));
        assertTrue(Curtain.goesOn(show(Scene.CRUMBLING, 0), show(Scene.FALL, 45), true, true));
        assertFalse(Curtain.goesOn(show(Scene.CRUMBLING, 50), show(Scene.QUIET, 0), true, true));
    }
}
