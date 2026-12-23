package dev.crawlmode;

import dev.crawlmode.adapter.CrawlAdapter;
import dev.crawlmode.enchanting.Enchanting;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;

@Mod(CrawlMode.MOD_ID)
public final class CrawlMode {
    public static final String MOD_ID = "crawlmode";
    public static final String PROTOCOL_VERSION = "1";

    public CrawlMode(IEventBus modBus, ModContainer container) {
        CrawlAdapter.register(modBus, container);
        Enchanting.register(modBus);
    }
}
