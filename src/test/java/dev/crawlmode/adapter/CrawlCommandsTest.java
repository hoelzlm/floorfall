package dev.crawlmode.adapter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.ArrayList;
import java.util.List;
import java.util.OptionalInt;
import org.junit.jupiter.api.Test;

class CrawlCommandsTest {
    private record Source(boolean operator) {}

    private final List<String> calls = new ArrayList<>();
    private final CommandDispatcher<Source> dispatcher = new CommandDispatcher<>();

    CrawlCommandsTest() {
        CrawlCommands.register(dispatcher, Source::operator, new CrawlCommands.Hooks<>() {
            @Override
            public void apocalypse(Source source, boolean atOnce) {
                calls.add(atOnce ? "apocalypse now" : "apocalypse");
            }

            @Override
            public void end(Source source) {
                calls.add("end");
            }

            @Override
            public void spawn(Source source, String faction, String rank) {
                calls.add("spawn " + faction + " " + rank);
            }

            @Override
            public void calling(Source source, String calling) {
                calls.add("calling " + calling);
            }

            @Override
            public void floor(Source source, int floor) {
                calls.add("floor " + floor);
            }

            @Override
            public void skip(Source source, OptionalInt minutes) {
                calls.add("skip " + minutes);
            }

            @Override
            public void ranks(Source source) {
                calls.add("ranks");
            }

            @Override
            public void stairwell(Source source) {
                calls.add("stairwell");
            }

            @Override
            public void fresh(Source source) {
                calls.add("fresh");
            }

            @Override
            public void leave(Source source) {
                calls.add("leave");
            }
        });
    }

    @Test
    void spawnNamesAFactionAndARankAndIsForOperatorsOnly() throws CommandSyntaxException {
        assertThrows(CommandSyntaxException.class,
                () -> dispatcher.execute("crawl spawn marble_goblins grunt", new Source(false)));
        dispatcher.execute("crawl spawn marble_goblins grunt", new Source(true));

        assertEquals(List.of("spawn marble_goblins grunt"), calls);
    }

    @Test
    void endIsForOperatorsOnly() throws CommandSyntaxException {
        assertThrows(CommandSyntaxException.class, () -> dispatcher.execute("crawl end", new Source(false)));
        dispatcher.execute("crawl end", new Source(true));

        assertEquals(List.of("end"), calls);
    }

    @Test
    void callingNamesACallingAndIsForOperatorsOnly() throws CommandSyntaxException {
        assertThrows(CommandSyntaxException.class, () -> dispatcher.execute("crawl calling party_popper", new Source(false)));
        dispatcher.execute("crawl calling party_popper", new Source(true));

        assertEquals(List.of("calling party_popper"), calls);
    }

    @Test
    void floorTakesANumberAndIsForOperatorsOnly() throws CommandSyntaxException {
        assertThrows(CommandSyntaxException.class, () -> dispatcher.execute("crawl floor 2", new Source(false)));
        assertThrows(CommandSyntaxException.class, () -> dispatcher.execute("crawl floor 0", new Source(true)));
        dispatcher.execute("crawl floor 2", new Source(true));

        assertEquals(List.of("floor 2"), calls);
    }

    @Test
    void skipIsRefusedForANonOperator() {
        assertThrows(CommandSyntaxException.class, () -> dispatcher.execute("crawlgame skip", new Source(false)));
        assertThrows(CommandSyntaxException.class, () -> dispatcher.execute("crawlgame skip 5", new Source(false)));
        assertEquals(List.of(), calls);
    }

    @Test
    void skipRunsForAnOperator() throws CommandSyntaxException {
        dispatcher.execute("crawlgame skip", new Source(true));
        dispatcher.execute("crawlgame skip 5", new Source(true));

        assertEquals(List.of("skip OptionalInt.empty", "skip OptionalInt[5]"), calls);
    }

    @Test
    void stairwellIsRefusedForANonOperator() {
        assertThrows(CommandSyntaxException.class, () -> dispatcher.execute("stairwell", new Source(false)));
        assertEquals(List.of(), calls);
    }

    @Test
    void everybodyMayAskForTheRanking() throws CommandSyntaxException {
        dispatcher.execute("crawl ranks", new Source(false));

        assertEquals(List.of("ranks"), calls);
    }

    @Test
    void apocalypseNowSkipsTheUpheaval() throws CommandSyntaxException {
        dispatcher.execute("crawl apocalypse now", new Source(true));

        assertEquals(List.of("apocalypse now"), calls);
    }

    @Test
    void apocalypseIsRefusedForANonOperator() {
        assertThrows(CommandSyntaxException.class, () -> dispatcher.execute("crawl apocalypse", new Source(false)));
        assertEquals(List.of(), calls);
    }

    @Test
    void freshAndLeaveStayOpenToEveryoneForTheChatButtons() throws CommandSyntaxException {
        dispatcher.execute("crawlgame fresh", new Source(false));
        dispatcher.execute("crawlgame leave", new Source(false));

        assertEquals(List.of("fresh", "leave"), calls);
    }
}
