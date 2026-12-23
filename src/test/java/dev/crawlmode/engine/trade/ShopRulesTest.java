package dev.crawlmode.engine.trade;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.crawlmode.engine.LootItem;
import dev.crawlmode.engine.boss.Bosses;
import dev.crawlmode.engine.content.DataFile;
import dev.crawlmode.engine.content.DataFormatException;
import dev.crawlmode.engine.faction.Rank;
import dev.crawlmode.engine.floorgen.FloorSpec;
import dev.crawlmode.engine.floorgen.TemplateLibrary;
import dev.crawlmode.engine.npc.Npcs;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ShopRulesTest {
    private static final Npcs NPCS = Npcs.shipped();
    private static final String PAY = """
            discount most=40
            coins grunt least=1 most=2
            coins elite least=3 most=5
            coins shaman least=4 most=6
            coins boss least=20 most=30
            floor 1 factor=1
            floor 2 factor=2
            floor 3 factor=3
            """;
    private static final String STOCK = """
            stock madam_pica item=minecraft:bread count=3 price=5 left=2 floors=1-3
            stock madam_pica aid=fragment_map price=20 left=1 floors=2-3
            stock uncle_gullet item=minecraft:iron_sword price=60 left=1 floors=3-3 enchant=minecraft:sharpness:2
            """;

    private static ShopRules load(String text) {
        return ShopRules.load(new DataFile("shops.txt", text), NPCS);
    }

    private static void rejects(String fragment, String text) {
        DataFormatException e = assertThrows(DataFormatException.class, () -> load(text));
        assertTrue(e.getMessage().contains(fragment), e.getMessage());
    }

    @Test
    void stockDependsOnTheTraderAndTheFloor() {
        ShopRules rules = load(PAY + STOCK);
        assertEquals(List.of(new LootItem(LootItem.Kind.GEAR, "minecraft:bread", 3, Map.of())),
                rules.stock("madam_pica", 1).stream().map(Stock::goods).toList());
        assertEquals(List.of("minecraft:bread", "fragment_map"),
                rules.stock("madam_pica", 2).stream().map(s -> s.goods().id()).toList());
        assertEquals(Map.of("minecraft:sharpness", 2), rules.stock("uncle_gullet", 3).getFirst().goods().enchants());
    }

    @Test
    void monstersPayByRankAndFloor() {
        ShopRules rules = load(PAY + STOCK);
        assertEquals(1, rules.coins(Rank.GRUNT.key(), 1, bound -> 0));
        assertEquals(2, rules.coins(Rank.GRUNT.key(), 1, bound -> bound - 1));
        assertEquals(12, rules.coins(Rank.SHAMAN.key(), 2, bound -> bound - 1));
        assertEquals(60, rules.coins(Bosses.RANK_KEY, 3, bound -> 0));
    }

    @Test
    void theDiscountHasALimitAndNothingIsFree() {
        ShopRules rules = load(PAY + STOCK);
        assertEquals(20, rules.price(20, 0));
        assertEquals(18, rules.price(20, 0.1));
        assertEquals(12, rules.price(20, 0.9));
        assertEquals(1, rules.price(1, 0.4));
        assertEquals(20, rules.price(20, -0.5));
    }

    @Test
    void aMistakeNamesItsLine() {
        rejects("shops.txt line 12: unknown trader 'wick'", PAY + STOCK + "stock wick item=minecraft:bread price=1 left=1 floors=1-3");
        rejects("line 12: ", PAY + STOCK + "stock madam_pica item=bread price=1 left=1 floors=1-3");
        rejects("unknown Stairwell Aid", PAY + STOCK + "stock madam_pica aid=compass price=1 left=1 floors=1-3");
        rejects("floors", PAY + STOCK + "stock madam_pica item=minecraft:bread price=1 left=1 floors=3-1");
        rejects("price", PAY + STOCK + "stock madam_pica item=minecraft:bread price=0 left=1 floors=1-3");
        rejects("least", PAY.replace("least=20 most=30", "least=30 most=20") + STOCK);
    }

    @Test
    void whatIsMissingIsRefused() {
        rejects("coins boss", PAY.replace("coins boss least=20 most=30\n", "") + STOCK);
        rejects("floor 2", PAY.replace("floor 2 factor=2\n", "") + STOCK);
        rejects("discount", PAY.replace("discount most=40\n", "") + STOCK);
        rejects("madam_pica has nothing to sell on Floor 1", PAY + STOCK.replace("floors=1-3", "floors=2-3"));
        rejects("uncle_gullet has nothing to sell", PAY + STOCK.lines().limit(2).reduce("", (a, b) -> a + b + "\n"));
    }

    @Test
    void everyRuleIsGivenOnceAndForSomethingThatExists() {
        rejects("'coins ghost'", PAY + "coins ghost least=1 most=2\n" + STOCK);
        rejects("'floor 9'", PAY + "floor 9 factor=2\n" + STOCK);
        rejects("'coins grunt' given twice", PAY + "coins grunt least=1 most=3\n" + STOCK);
        rejects("'floor 2' given twice", PAY + "floor 2 factor=4\n" + STOCK);
        rejects("'discount' given twice", PAY + "discount most=30\n" + STOCK);
    }

    @Test
    void aShopNeverSellsMoreThanItsScreenShows() {
        rejects("at most " + ShopRules.MOST_OFFERS,
                PAY + STOCK + "stock madam_pica item=minecraft:bread price=1 left=1 floors=2-2\n".repeat(ShopRules.MOST_OFFERS));
    }

    @Test
    void theShippedShopsLoad() {
        ShopRules rules = ShopRules.load(DataFile.read(ShopRules.RESOURCE), NPCS);
        for (int floor = 1; floor <= 3; floor++) {
            assertTrue(rules.stock(NPCS.safeRoomTrader().id(), floor).size() >= 4, "Floor " + floor);
        }
        for (FloorSpec spec : FloorSpec.ALL) {
            if (!TemplateLibrary.parse(DataFile.read(spec.templatesResource()).text()).villages().isEmpty()) {
                NPCS.villageTraders().forEach(trader ->
                        assertFalse(rules.stock(trader.id(), spec.floor()).isEmpty(), trader.id() + " Floor " + spec.floor()));
            }
        }
    }
}
