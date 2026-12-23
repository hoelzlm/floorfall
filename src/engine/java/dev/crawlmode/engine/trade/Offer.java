package dev.crawlmode.engine.trade;

import dev.crawlmode.engine.LootItem;

public record Offer(LootItem goods, int price, int left) {}
