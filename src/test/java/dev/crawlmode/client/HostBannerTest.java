package dev.crawlmode.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class HostBannerTest {
    private static List<String> linesShownWithin(HostBanner banner, int ticks) {
        List<String> shown = new ArrayList<>();
        for (int i = 0; i < ticks; i++) {
            if (banner.tick()) {
                shown.add(banner.shown().orElseThrow().text());
            }
        }
        return shown;
    }

    private static int ticksOnScreen(String line) {
        HostBanner banner = new HostBanner();
        banner.say(line, false);
        return (int) IntStream.range(0, 2000).filter(i -> {
            banner.tick();
            return banner.shown().isPresent();
        }).count();
    }

    @Test
    void linesInARowAreShownOneAfterTheOther() {
        HostBanner banner = new HostBanner();
        banner.say("one", false);
        banner.say("two", false);
        banner.say("three", false);

        assertEquals(List.of("one", "two", "three"), linesShownWithin(banner, 1000));
    }

    @Test
    void aNewLineDoesNotReplaceTheOneOnScreen() {
        HostBanner banner = new HostBanner();
        banner.say("one", false);
        banner.tick();
        banner.say("two", false);
        banner.tick();

        assertEquals("one", banner.shown().orElseThrow().text());
    }

    @Test
    void theLongestHostLineStaysAtLeastTenSeconds() {
        assertTrue(ticksOnScreen("x".repeat(199)) >= 200);
    }

    @Test
    void aShortLineLeavesWithinFiveSeconds() {
        assertTrue(ticksOnScreen("Ten seconds!") <= 100);
    }

    @Test
    void theBannerIsEmptyAfterItsLastLine() {
        HostBanner banner = new HostBanner();
        banner.say("one", false);
        linesShownWithin(banner, 1000);

        assertFalse(banner.shown().isPresent());
    }

    @Test
    void aLineAlreadyWaitingIsNotQueuedAgain() {
        HostBanner banner = new HostBanner();
        banner.say("one", false);
        banner.say("two", false);
        banner.say("two", false);

        assertEquals(List.of("one", "two"), linesShownWithin(banner, 1000));
    }

    @Test
    void clearingForgetsWaitingLines() {
        HostBanner banner = new HostBanner();
        banner.say("one", false);
        banner.say("two", false);
        banner.tick();
        banner.clear();

        assertEquals(List.of(), linesShownWithin(banner, 1000));
    }

    @Test
    void anAsideWaitsBehindEveryOtherLine() {
        HostBanner banner = new HostBanner();
        banner.say("one", false);
        banner.say("aside", true);
        banner.say("warning", false);

        assertEquals(List.of("one", "warning", "aside"), linesShownWithin(banner, 1000));
    }

    @Test
    void aWarningCutsAnAsideShort() {
        HostBanner banner = new HostBanner();
        banner.say("aside", true);
        banner.tick();
        banner.say("warning", false);
        banner.tick();

        assertEquals("warning", banner.shown().orElseThrow().text());
    }

    @Test
    void onlyTheNewestAsideWaits() {
        HostBanner banner = new HostBanner();
        banner.say("one", false);
        banner.say("old aside", true);
        banner.say("new aside", true);

        assertEquals(List.of("one", "new aside"), linesShownWithin(banner, 1000));
    }

    @Test
    void aLineThatWaitedTooLongIsLeftToTheChat() {
        HostBanner banner = new HostBanner();
        for (int i = 0; i < 9; i++) {
            banner.say("news number " + i, false);
        }

        List<String> shown = linesShownWithin(banner, 2000);

        assertEquals("news number 0", shown.getFirst());
        assertTrue(shown.size() >= 5 && shown.size() < 9, shown.toString());
    }
}
