package dev.crawlmode.adapter;

import dev.crawlmode.CrawlMode;
import dev.crawlmode.engine.LootItem;
import dev.crawlmode.engine.LootTables;
import dev.crawlmode.engine.LootTier;
import dev.crawlmode.gametest.CrawlGameTest;
import java.io.StringReader;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;

final class LootEnchantmentGameTests {
    private LootEnchantmentGameTests() {}

    @CrawlGameTest
    static void lootWithEnchantmentsThatDoNotFitIsRefused(GameTestHelper helper) {
        LootTables tables = LootTables.load(new StringReader("""
                copper rolls 1
                copper gear minecraft:bread weight=1 enchant=crawlmode:blazing:1
                silver rolls 1
                silver gear minecraft:bow weight=1 enchant=crawlmode:seeking:9
                gold rolls 1
                gold gear minecraft:diamond_sword weight=1 enchant=crawlmode:blazing:1 enchant=crawlmode:weeping:1
                radiant rolls 1
                radiant gear minecraft:diamond_sword weight=1 enchant=crawlmode:blazing:2 enchant=minecraft:sharpness:5
                midnight rolls 1
                midnight food minecraft:bread weight=1
                jackpot rolls 1
                jackpot food minecraft:bread weight=1
                """));
        try {
            ContentCheck.requireFittingEnchantments(helper.getLevel().registryAccess(), tables);
        } catch (IllegalStateException refused) {
            helper.assertValueEqual(refused.getMessage(), """
                    Enchantments that do not fit in the loot tables:
                    copper minecraft:bread cannot carry crawlmode:blazing
                    silver minecraft:bow has crawlmode:seeking 9, the most is 2
                    gold minecraft:diamond_sword has crawlmode:blazing and crawlmode:weeping, which exclude each other""", "message");
            helper.succeed();
            return;
        }
        helper.fail("the loot was accepted");
    }

    @CrawlGameTest
    static void everyCrawlEnchantmentCanBeFoundInALootBox(GameTestHelper helper) {
        Set<String> inLoot = Stream.of(LootTier.values()).flatMap(tier -> LootBoxAdapter.loadTables().entries(tier).stream())
                .map(LootItem::enchants).flatMap(enchants -> enchants.keySet().stream())
                .filter(id -> Identifier.parse(id).getNamespace().equals(CrawlMode.MOD_ID)).collect(Collectors.toSet());
        Set<String> existing = helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).listElementIds()
                .map(key -> key.identifier()).filter(id -> id.getNamespace().equals(CrawlMode.MOD_ID))
                .map(Identifier::toString).collect(Collectors.toSet());
        helper.assertTrue(existing.size() >= 10, "fewer than ten Crawl enchantments");
        helper.assertValueEqual(inLoot, existing, "enchantments in the loot tables");
        helper.succeed();
    }
}
