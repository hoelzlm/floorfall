package dev.crawlmode.adapter;

import dev.crawlmode.CrawlMode;
import dev.crawlmode.engine.LootTier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

final class CreativeTab {
    private static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, CrawlMode.MOD_ID);

    private CreativeTab() {}

    static void register(IEventBus modBus) {
        TABS.register("crawl", () -> CreativeModeTab.builder()
                .title(Component.translatable("itemGroup." + CrawlMode.MOD_ID))
                .icon(() -> LootBoxAdapter.stack(LootTier.RADIANT))
                .displayItems((parameters, output) -> BuiltInRegistries.ITEM.stream()
                        .filter(item -> BuiltInRegistries.ITEM.getKey(item).getNamespace().equals(CrawlMode.MOD_ID))
                        .forEach(output::accept))
                .build());
        TABS.register(modBus);
    }
}
