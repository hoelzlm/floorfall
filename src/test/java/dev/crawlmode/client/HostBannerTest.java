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
        banner.say(line);
        return (int) IntStream.range(0, 2000).filter(i -> {
            banner.tick();
            return banner.shown().isPresent();
        }).count();
    }

    @Test
    void linesInARowAreShownOneAfterTheOther() {
        HostBanner banner = new HostBanner();
        banner.say("one");
        banner.say("two");
        banner.say("three");

        assertEquals(List.of("one", "two", "three"), linesShownWithin(banner, 1000));
    }

    @Test
    void aNewLineDoesNotReplaceTheOneOnScreen() {
        HostBanner banner = new HostBanner();
        banner.say("one");
        banner.tick();
        banner.say("two");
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
        banner.say("one");
        linesShownWithin(banner, 1000);

        assertFalse(banner.shown().isPresent());
    }

    @Test
    void aLineAlreadyWaitingIsNotQueuedAgain() {
        HostBanner banner = new HostBanner();
        banner.say("one");
        banner.say("two");
        banner.say("two");

        assertEquals(List.of("one", "two"), linesShownWithin(banner, 1000));
    }

    @Test
    void clearingForgetsWaitingLines() {
        HostBanner banner = new HostBanner();
        banner.say("one");
        banner.say("two");
        banner.tick();
        banner.clear();

        assertEquals(List.of(), linesShownWithin(banner, 1000));
    }
}
