package dev.crawlmode.engine.trade;

import dev.crawlmode.engine.LootItem;
import dev.crawlmode.engine.LootTables;
import dev.crawlmode.engine.boss.BossKind;
import dev.crawlmode.engine.content.DataFile;
import dev.crawlmode.engine.content.DataFormatException;
import dev.crawlmode.engine.faction.OptionLine;
import dev.crawlmode.engine.faction.Rank;
import dev.crawlmode.engine.floorgen.FloorFile;
import dev.crawlmode.engine.floorgen.FloorSpec;
import dev.crawlmode.engine.npc.Npc;
import dev.crawlmode.engine.npc.Npcs;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.function.IntUnaryOperator;
import java.util.stream.Stream;

public final class ShopRules {
    public static final String RESOURCE = "/data/crawlmode/trade/shops.txt";
    public static final int MOST_OFFERS = 7;
    private static final String[] STOCK_OPTIONS = {"item", "aid", "count", "price", "left", "enchant"};

    private record Pay(int least, int most) {}

    private final Map<Integer, Map<String, List<Stock>>> stock = new HashMap<>();
    private final Map<String, Pay> pay = new HashMap<>();
    private double mostDiscount = -1;

    private ShopRules() {}

    public static ShopRules shipped(Npcs npcs) {
        return load(DataFile.read(RESOURCE), FloorFile.SHOPS::of, npcs);
    }

    public static ShopRules load(DataFile file, Function<FloorSpec, DataFile> stockOf, Npcs npcs) {
        ShopRules rules = new ShopRules();
        file.forEachLine(line -> rules.read(OptionLine.parse(line)));
        rules.requireComplete(file.path());
        for (FloorSpec spec : FloorSpec.ALL) {
            DataFile stocked = stockOf.apply(spec);
            Map<String, List<Stock>> onFloor = new LinkedHashMap<>();
            stocked.forEachLine(line -> readStock(OptionLine.parse(line), npcs, onFloor));
            requireStock(stocked.path(), npcs, spec.floor(), onFloor);
            rules.stock.put(spec.floor(), onFloor);
        }
        return rules;
    }

    private static void readStock(OptionLine line, Npcs npcs, Map<String, List<Stock>> onFloor) {
        if (!line.tokens().getFirst().equals("stock")) {
            throw new DataFormatException("expected 'stock', not '" + line.tokens().getFirst() + "'");
        }
        String trader = second(line);
        if (npcs.npc(trader).filter(npc -> npc.role() == Npc.Role.TRADER).isEmpty()) {
            throw new DataFormatException("unknown trader '" + trader + "'");
        }
        OptionLine.Options options = options(line, 2, STOCK_OPTIONS);
        onFloor.computeIfAbsent(trader, id -> new ArrayList<>())
                .add(new Stock(goodsOf(options), options.count("price"), options.count("left")));
    }

    private void read(OptionLine line) {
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
            default -> throw new DataFormatException("expected 'discount' or 'coins', not '" + kind + "'");
        }
    }

    private static List<String> payers() {
        return Stream.concat(Stream.of(Rank.values()).map(Rank::key), Stream.of(BossKind.values()).map(BossKind::payKey)).toList();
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

    private void requireComplete(String path) {
        if (mostDiscount < 0) {
            throw new DataFormatException(path + ": missing 'discount'");
        }
        for (String payer : payers()) {
            if (!pay.containsKey(payer)) {
                throw new DataFormatException(path + ": missing 'coins " + payer + "'");
            }
        }
    }

    private static void requireStock(String path, Npcs npcs, int floor, Map<String, List<Stock>> onFloor) {
        if (!onFloor.containsKey(npcs.safeRoomTrader().id())) {
            throw new DataFormatException(path + ": " + npcs.safeRoomTrader().id() + " has nothing to sell on Floor " + floor);
        }
        onFloor.forEach((trader, offers) -> {
            if (offers.size() > MOST_OFFERS) {
                throw new DataFormatException(path + ": " + trader + " may sell at most " + MOST_OFFERS + " things on Floor " + floor);
            }
        });
    }

    List<Stock> stock(String trader, int floor) {
        return stock.getOrDefault(floor, Map.of()).getOrDefault(trader, List.of());
    }

    int price(int fullPrice, double discount) {
        return Math.max(1, (int) Math.round(fullPrice * (1 - Math.clamp(discount, 0, mostDiscount))));
    }

    public int coins(String rank, int floor, IntUnaryOperator pick) {
        Pay range = pay.get(rank);
        return (range.least() + pick.applyAsInt(range.most() - range.least() + 1)) * FloorSpec.nearest(floor).coinsFactor();
    }

    public List<LootItem> goods() {
        return stock.values().stream().flatMap(onFloor -> onFloor.values().stream()).flatMap(List::stream).map(Stock::goods).toList();
    }
}
