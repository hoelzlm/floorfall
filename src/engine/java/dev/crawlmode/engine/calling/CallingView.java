package dev.crawlmode.engine.calling;

import java.util.List;

public sealed interface CallingView {
    record None() implements CallingView {}

    record Choosing(List<CallingOffer> offers, int ticksLeft) implements CallingView {
        public Choosing {
            offers = List.copyOf(offers);
        }
    }

    record Called(String calling) implements CallingView {}

    record Growing(String calling, int ticksLeft) implements CallingView {}

    record Grown(String calling, String improvement) implements CallingView {}
}
