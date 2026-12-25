package dev.crawlmode.engine.trade;

import dev.crawlmode.engine.Effect;
import dev.crawlmode.engine.save.Saved;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class Trading implements Saved<Trading.Snapshot> {
    private record Shelf(String trader, int floor, int place) {}

    private record Purchase(Shelf shelf, int count) {}

    public record Snapshot(Map<UUID, List<Purchase>> bought) {
        public Snapshot {
            bought = Map.copyOf(bought);
        }
    }

    private final ShopRules rules;
    private final Map<UUID, String> tradingWith = new HashMap<>();
    private final Map<UUID, Map<Shelf, Integer>> bought = new HashMap<>();

    public Trading(ShopRules rules) {
        this.rules = rules;
    }

    public ShopRules rules() {
        return rules;
    }

    public List<Effect> open(UUID crawler, String trader, int floor, double discount) {
        tradingWith.put(crawler, trader);
        return List.of(show(crawler, trader, floor, discount));
    }

    public List<Effect> buy(UUID crawler, int place, int coins, Set<String> nearby, int floor, double discount) {
        String trader = tradingWith.get(crawler);
        if (trader == null) {
            return List.of();
        }
        if (!nearby.contains(trader)) {
            return leave(crawler);
        }
        List<Stock> stock = rules.stock(trader, floor);
        if (place < 0 || place >= stock.size()) {
            return List.of();
        }
        Stock wanted = stock.get(place);
        int price = rules.price(wanted.price(), discount);
        List<Effect> effects = new ArrayList<>();
        if (left(crawler, trader, floor, place, wanted) > 0 && coins >= price) {
            bought.computeIfAbsent(crawler, id -> new HashMap<>()).merge(new Shelf(trader, floor, place), 1, Integer::sum);
            effects.add(new Effect.TakeCoins(crawler, price));
            effects.add(new Effect.HandGoods(crawler, wanted.goods()));
        }
        effects.add(show(crawler, trader, floor, discount));
        return effects;
    }

    public List<Effect> leave(UUID crawler) {
        return tradingWith.remove(crawler) == null ? List.of() : List.of(new Effect.CloseShop(crawler));
    }

    public List<Effect> end(UUID crawler) {
        bought.remove(crawler);
        return leave(crawler);
    }

    private int left(UUID crawler, String trader, int floor, int place, Stock stock) {
        return stock.left() - bought.getOrDefault(crawler, Map.of()).getOrDefault(new Shelf(trader, floor, place), 0);
    }

    private Effect show(UUID crawler, String trader, int floor, double discount) {
        List<Stock> stock = rules.stock(trader, floor);
        List<Offer> offers = new ArrayList<>();
        for (int place = 0; place < stock.size(); place++) {
            Stock on = stock.get(place);
            offers.add(new Offer(on.goods(), rules.price(on.price(), discount), left(crawler, trader, floor, place, on)));
        }
        return new Effect.ShowShop(crawler, new Shop(trader, offers));
    }

    @Override
    public Snapshot snapshot() {
        Map<UUID, List<Purchase>> purchases = new HashMap<>();
        bought.forEach((crawler, shelves) -> purchases.put(crawler,
                shelves.entrySet().stream().map(shelf -> new Purchase(shelf.getKey(), shelf.getValue())).toList()));
        return new Snapshot(purchases);
    }

    @Override
    public void restore(Snapshot snapshot) {
        bought.clear();
        snapshot.bought().forEach((crawler, purchases) -> {
            Map<Shelf, Integer> shelves = new HashMap<>();
            purchases.forEach(purchase -> shelves.put(purchase.shelf(), purchase.count()));
            bought.put(crawler, shelves);
        });
    }
}
