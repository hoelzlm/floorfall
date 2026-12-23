package dev.crawlmode.engine.trade;

import java.util.List;

public record Shop(String trader, List<Offer> offers) {
    public Shop {
        offers = List.copyOf(offers);
    }
}
