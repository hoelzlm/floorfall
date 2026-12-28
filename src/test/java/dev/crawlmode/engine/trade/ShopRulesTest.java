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
            coins area-boss least=40 most=60
            """;
    private static final String BREAD = "stock madam_pica item=minecraft:bread count=3 price=5 left=2\n";
    private static final String STOCK = BREAD + """
            stock madam_pica aid=fragment_map price=20 left=1
            stock uncle_gullet item=minecraft:iron_sword price=60 left=1 enchant=minecraft:sharpness:2
            """;

    private static ShopRules load(String pay, String stock) {
        return ShopRules.load(new DataFile("shops.txt", pay),
                spec -> new DataFile("stock.txt", spec.floor() == 1 ? BREAD : stock), NPCS);
    }

    private static ShopRules shops() {
        return load(PAY, STOCK);
    }

    private static void rejects(String fragment, String pay, String stock) {
        DataFormatException e = assertThrows(DataFormatException.class, () -> load(pay, stock));
        assertTrue(e.getMessage().contains(fragment), e.getMessage());
    }

    @Test
    void stockDependsOnTheTraderAndTheFloor() {
        ShopRules rules = shops();
        assertEquals(List.of(new LootItem(LootItem.Kind.GEAR, "minecraft:bread", 3, Map.of())),
                rules.stock("madam_pica", 1).stream().map(Stock::goods).toList());
        assertEquals(List.of("minecraft:bread", "fragment_map"),
                rules.stock("madam_pica", 2).stream().map(s -> s.goods().id()).toList());
        assertEquals(Map.of("minecraft:sharpness", 2), rules.stock("uncle_gullet", 3).getFirst().goods().enchants());
    }

    @Test
    void monstersPayByRankAndFloor() {
        ShopRules rules = shops();
        assertEquals(1, rules.coins(Rank.GRUNT.key(), 1, bound -> 0));
        assertEquals(2, rules.coins(Rank.GRUNT.key(), 1, bound -> bound - 1));
        assertEquals(12, rules.coins(Rank.SHAMAN.key(), 2, bound -> bound - 1));
        assertEquals(60, rules.coins(Bosses.RANK_KEY, 3, bound -> 0));
    }

    @Test
    void theDiscountHasALimitAndNothingIsFree() {
        ShopRules rules = shops();
        assertEquals(20, rules.price(20, 0));
        assertEquals(18, rules.price(20, 0.1));
        assertEquals(12, rules.price(20, 0.9));
        assertEquals(1, rules.price(1, 0.4));
        assertEquals(20, rules.price(20, -0.5));
    }

    @Test
    void aMistakeNamesItsFileAndLine() {
        rejects("stock.txt line 4: unknown trader 'wick'", PAY, STOCK + "stock wick item=minecraft:bread price=1 left=1");
        rejects("stock.txt line 4: ", PAY, STOCK + "stock madam_pica item=bread price=1 left=1");
        rejects("unknown Stairwell Aid", PAY, STOCK + "stock madam_pica aid=compass price=1 left=1");
        rejects("price", PAY, STOCK + "stock madam_pica item=minecraft:bread price=0 left=1");
        rejects("expected 'stock'", PAY, STOCK + "discount most=30");
        rejects("shops.txt line 5: ", PAY.replace("least=20 most=30", "least=30 most=20"), STOCK);
    }

    @Test
    void whatIsMissingIsRefused() {
        rejects("coins boss", PAY.replace("coins boss least=20 most=30\n", ""), STOCK);
        rejects("discount", PAY.replace("discount most=40\n", ""), STOCK);
        rejects("madam_pica has nothing to sell on Floor 2", PAY, "");
    }

    @Test
    void everyRuleIsGivenOnceAndForSomethingThatExists() {
        rejects("'coins ghost'", PAY + "coins ghost least=1 most=2\n", STOCK);
        rejects("'coins grunt' given twice", PAY + "coins grunt least=1 most=3\n", STOCK);
        rejects("'discount' given twice", PAY + "discount most=30\n", STOCK);
    }

    @Test
    void aShopNeverSellsMoreThanItsScreenShows() {
        rejects("at most " + ShopRules.MOST_OFFERS, PAY, BREAD.repeat(ShopRules.MOST_OFFERS + 1));
    }

    @Test
    void theShippedShopsLoad() {
        ShopRules rules = ShopRules.shipped(NPCS);
        for (FloorSpec spec : FloorSpec.ALL) {
            assertTrue(rules.stock(NPCS.safeRoomTrader().id(), spec.floor()).size() >= 4, "Floor " + spec.floor());
            if (!TemplateLibrary.shipped(spec).villages().isEmpty()) {
                NPCS.villageTraders().forEach(trader ->
                        assertFalse(rules.stock(trader.id(), spec.floor()).isEmpty(), trader.id() + " Floor " + spec.floor()));
            }
        }
    }
}
