package dev.crawlmode;

import dev.crawlmode.adapter.CrawlAdapter;
import dev.crawlmode.enchanting.Enchanting;
import dev.crawlmode.engine.ModId;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;

@Mod(CrawlMode.MOD_ID)
public final class CrawlMode {
    public static final String MOD_ID = ModId.VALUE;
    public static final String PROTOCOL_VERSION = "2";

    public CrawlMode(IEventBus modBus, ModContainer container) {
        CrawlAdapter.register(modBus, container);
        Enchanting.register(modBus);
    }
}
