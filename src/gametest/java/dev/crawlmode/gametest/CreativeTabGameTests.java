package dev.crawlmode.gametest;

import dev.crawlmode.CrawlMode;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;

final class CreativeTabGameTests {
    private CreativeTabGameTests() {}

    @CrawlGameTest
    static void theTabHoldsEveryItemOfTheMod(GameTestHelper helper) {
        CreativeModeTab tab = BuiltInRegistries.CREATIVE_MODE_TAB.getValue(
                Identifier.fromNamespaceAndPath(CrawlMode.MOD_ID, "crawl"));
        helper.assertTrue(tab != null, "no creative tab");
        tab.buildContents(new CreativeModeTab.ItemDisplayParameters(
                helper.getLevel().enabledFeatures(), false, helper.getLevel().registryAccess()));
        Set<Identifier> shown = tab.getDisplayItems().stream().map(ItemStack::getItem)
                .map(BuiltInRegistries.ITEM::getKey).collect(Collectors.toSet());
        Set<Identifier> registered = BuiltInRegistries.ITEM.keySet().stream()
                .filter(id -> id.getNamespace().equals(CrawlMode.MOD_ID)).collect(Collectors.toSet());
        helper.assertTrue(registered.size() >= 8, "the mod's items are not registered");
        helper.assertValueEqual(shown, registered, "items in the tab");
        helper.succeed();
    }
}
