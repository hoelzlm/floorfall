package dev.crawlmode.engine.trade;

import dev.crawlmode.engine.LootItem;

record Stock(LootItem goods, int price, int left) {}
