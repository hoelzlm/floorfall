package dev.crawlmode.engine.floorgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.crawlmode.engine.content.DataFile;
import dev.crawlmode.engine.content.DataFormatException;
import dev.crawlmode.engine.stairwell.Motion;
import org.junit.jupiter.api.Test;

class FloorStyleTest {
    private static final String WHOLE = FloorFile.STYLE.of(FloorSpec.ALL.getFirst()).text();

    private static FloorStyle style(String text) {
        return FloorStyle.load(new DataFile("style.txt", text));
    }

    private static String without(String part) {
        return WHOLE.replaceAll("(?m)^" + part + " \\|.*\\R", "");
    }

    private static void assertRefused(String text, String reason) {
        String message = assertThrows(DataFormatException.class, () -> style(text)).getMessage();
        assertTrue(message.contains(reason), message);
    }

    @Test
    void aShapeTakesItsBlocksFromTheStyleAndKeepsTheStatesItAsksFor() {
        FloorStyle style = style(without("step").concat("step | minecraft:oak_stairs\n"));

        assertEquals("palette S minecraft:oak_stairs[facing=south]", style.dress("palette S @step[facing=south]"));
    }

    @Test
    void severalBlocksAreAMixAndStatesJoinThoseOfTheStyle() {
        FloorStyle style = style(without("lantern").concat("lantern | minecraft:lantern[waterlogged=false] minecraft:soul_lantern\n"));

        assertEquals("minecraft:lantern[waterlogged=false,hanging=true] minecraft:soul_lantern[hanging=true]", style.dress("@lantern[hanging=true]"));
    }

    @Test
    void theGateHasAPictureAWayToOpenALightAndWhatLiesBeyond() {
        assertEquals(new GateLook("oak", Motion.PARTS, 0xB9A6FF, "tunnel"), style(without("gate").concat("gate | oak | parts | B9A6FF | tunnel\n")).gate());
    }

    @Test
    void aStyleThatIsNotWholeOrNotRightIsRefusedByName() {
        assertRefused(without("rail"), "missing 'rail'");
        assertRefused(without("gate"), "missing 'gate'");
        assertRefused(WHOLE + "roof | minecraft:stone\n", "unknown part 'roof'");
        assertRefused(WHOLE + "wall | minecraft:stone\n", "'wall' is already set");
        assertRefused(without("wall") + "wall | Stone\n", "not a block: 'Stone'");
        assertRefused(without("floor") + "floor | minecraft:stone minecraft:gravel\n", "would fall: 'minecraft:gravel'");
        assertRefused(without("gate") + "gate | oak | melts | B9A6FF | tunnel\n", "melts");
        assertRefused(without("gate") + "gate | oak | parts | violet | tunnel\n", "violet");
    }

    @Test
    void aShapeThatAsksForAPartNoStyleHasIsRefused() {
        assertThrows(FloorTemplateFormatException.class, () -> style(WHOLE).dress("@roof"));
    }

    @Test
    void theLastGateOpensOnDaylightAndNoOtherDoes() {
        for (FloorSpec spec : FloorSpec.ALL) {
            assertEquals(spec.equals(FloorSpec.last()), FloorStyle.shipped(spec).gate().beyond().equals("daylight"), "floor " + spec.floor());
        }
    }
}
