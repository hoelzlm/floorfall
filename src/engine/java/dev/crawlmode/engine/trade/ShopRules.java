package dev.crawlmode.engine.trade;

import dev.crawlmode.engine.LootItem;
import dev.crawlmode.engine.LootTables;
import dev.crawlmode.engine.boss.Bosses;
import dev.crawlmode.engine.content.DataFile;
import dev.crawlmode.engine.content.DataFormatException;
import dev.crawlmode.engine.faction.OptionLine;
import dev.crawlmode.engine.faction.Rank;
import dev.crawlmode.engine.floorgen.FloorSpec;
import dev.crawlmode.engine.npc.Npc;
import dev.crawlmode.engine.npc.Npcs;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.IntUnaryOperator;
import java.util.stream.Stream;

public final class ShopRules {
    public static final String RESOURCE = "/data/crawlmode/trade/shops.txt";
    public static final int MOST_OFFERS = 7;
    private static final String[] STOCK_OPTIONS = {"item", "aid", "count", "price", "left", "floors", "enchant"};

    private record Pay(int least, int most) {}

    private final Map<String, List<Stock>> stock = new LinkedHashMap<>();
    private final Map<String, Pay> pay = new HashMap<>();
    private final Map<Integer, Integer> factors = new HashMap<>();
    private double mostDiscount = -1;

    private ShopRules() {}

    public static ShopRules load(DataFile file, Npcs npcs) {
        ShopRules rules = new ShopRules();
        file.forEachLine(line -> rules.read(OptionLine.parse(line), npcs));
        rules.requireComplete(file.path(), npcs);
        return rules;
    }

    private void read(OptionLine line, Npcs npcs) {
        String kind = line.tokens().getFirst();
        switch (kind) {
            case "discount" -> {
                requireFirst(mostDiscount < 0, kind);
                mostDiscount = options(line, 1, "most").count("most") / 100.0;
                if (mostDiscount >= 1) {
                    throw new DataFormatException("most must be a percentage below 100");
                }
            }
            case "coins" -> {
                OptionLine.Options options = options(line, 2, "least", "most");
                Pay range = new Pay(options.count("least"), options.count("most"));
                if (range.least() > range.most()) {
                    throw new DataFormatException("least must not be above most");
                }
                requireKnown(payers(), kind, second(line));
                requireFirst(pay.putIfAbsent(second(line), range) == null, kind + " " + second(line));
            }
            case "floor" -> {
                requireKnown(FloorSpec.ALL.stream().map(spec -> String.valueOf(spec.floor())).toList(), kind, second(line));
                requireFirst(factors.putIfAbsent(Integer.valueOf(second(line)), options(line, 2, "factor").count("factor")) == null,
                        kind + " " + second(line));
            }
            case "stock" -> {
                String trader = second(line);
                if (npcs.npc(trader).filter(npc -> npc.role() == Npc.Role.TRADER).isEmpty()) {
                    throw new DataFormatException("unknown trader '" + trader + "'");
                }
                stock.computeIfAbsent(trader, id -> new ArrayList<>()).add(stockOf(options(line, 2, STOCK_OPTIONS)));
            }
            default -> throw new DataFormatException("expected 'discount', 'coins', 'floor' or 'stock', not '" + kind + "'");
        }
    }

    private static List<String> payers() {
        return Stream.concat(Stream.of(Rank.values()).map(Rank::key), Stream.of(Bosses.RANK_KEY)).toList();
    }

    private static void requireKnown(List<String> known, String kind, String name) {
        if (!known.contains(name)) {
            throw new DataFormatException("unknown '" + kind + " " + name + "'");
        }
    }

    private static void requireFirst(boolean first, String entry) {
        if (!first) {
            throw new DataFormatException("'" + entry + "' given twice");
        }
    }

    private static OptionLine.Options options(OptionLine line, int from, String... known) {
        OptionLine.Options options = line.optionsFrom(from);
        options.allowOnly(Set.of(known));
        return options;
    }

    private static String second(OptionLine line) {
        if (line.tokens().size() < 2) {
            throw new DataFormatException("line is too short");
        }
        return line.tokens().get(1);
    }

    private static Stock stockOf(OptionLine.Options options) {
        String[] floors = options.text("floors").split("-", 2);
        int first = OptionLine.wholeNumber(floors[0], "floors");
        int last = floors.length == 2 ? OptionLine.wholeNumber(floors[1], "floors") : first;
        if (first > last) {
            throw new DataFormatException("floors must run from the first to the last, like 1-3");
        }
        return new Stock(goodsOf(options), options.count("price"), options.count("left"), first, last);
    }

    private static LootItem goodsOf(OptionLine.Options options) {
        int count = options.has("count") ? options.count("count") : 1;
        if (options.has("aid")) {
            String aid = options.text("aid");
            if (!LootTables.STAIRWELL_AIDS.contains(aid)) {
                throw new DataFormatException("unknown Stairwell Aid '" + aid + "'");
            }
            return new LootItem(LootItem.Kind.AID, aid, count, Map.of());
        }
        Map<String, Integer> enchants = new LinkedHashMap<>();
        for (String enchant : options.all("enchant")) {
            int colon = enchant.lastIndexOf(':');
            if (colon <= 0 || !OptionLine.isId(enchant.substring(0, colon))) {
                throw new DataFormatException("enchant must be 'id:level', not '" + enchant + "'");
            }
            enchants.put(enchant.substring(0, colon), OptionLine.wholeNumber(enchant.substring(colon + 1), "enchant level"));
        }
        return new LootItem(LootItem.Kind.GEAR, options.id("item"), count, Map.copyOf(enchants));
    }

    private void requireComplete(String path, Npcs npcs) {
        if (mostDiscount < 0) {
            throw new DataFormatException(path + ": missing 'discount'");
        }
        for (String payer : payers()) {
            if (!pay.containsKey(payer)) {
                throw new DataFormatException(path + ": missing 'coins " + payer + "'");
            }
        }
        for (FloorSpec spec : FloorSpec.ALL) {
            if (!factors.containsKey(spec.floor())) {
                throw new DataFormatException(path + ": missing 'floor " + spec.floor() + "'");
            }
            requireStock(path, npcs.safeRoomTrader(), spec.floor());
        }
        for (Npc trader : npcs.villageTraders()) {
            if (!stock.containsKey(trader.id())) {
                throw new DataFormatException(path + ": " + trader.id() + " has nothing to sell");
            }
            FloorSpec.ALL.stream().filter(spec -> !stock(trader.id(), spec.floor()).isEmpty())
                    .forEach(spec -> requireStock(path, trader, spec.floor()));
        }
    }

    private void requireStock(String path, Npc trader, int floor) {
        int offers = stock(trader.id(), floor).size();
        if (offers == 0) {
            throw new DataFormatException(path + ": " + trader.id() + " has nothing to sell on Floor " + floor);
        }
        if (offers > MOST_OFFERS) {
            throw new DataFormatException(path + ": " + trader.id() + " may sell at most " + MOST_OFFERS + " things on Floor " + floor);
        }
    }

    List<Stock> stock(String trader, int floor) {
        return stock.getOrDefault(trader, List.of()).stream().filter(s -> s.onFloor(floor)).toList();
    }

    int price(int fullPrice, double discount) {
        return Math.max(1, (int) Math.round(fullPrice * (1 - Math.clamp(discount, 0, mostDiscount))));
    }

    public int coins(String rank, int floor, IntUnaryOperator pick) {
        Pay range = pay.get(rank);
        return (range.least() + pick.applyAsInt(range.most() - range.least() + 1)) * factors.getOrDefault(floor, 1);
    }

    public List<LootItem> goods() {
        return stock.values().stream().flatMap(List::stream).map(Stock::goods).toList();
    }
}
