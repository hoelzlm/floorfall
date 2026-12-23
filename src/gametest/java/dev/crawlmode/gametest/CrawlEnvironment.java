package dev.crawlmode.gametest;

import com.mojang.serialization.MapCodec;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Unit;

record CrawlEnvironment() implements TestEnvironmentDefinition<Unit> {
    private static final MapCodec<CrawlEnvironment> CODEC = MapCodec.unit(new CrawlEnvironment());

    @Override
    public Unit setup(ServerLevel level) {
        return Unit.INSTANCE;
    }

    @Override
    public void teardown(ServerLevel level, Unit saved) {
        MockCrawlers.leaveAll(level.getServer());
        Crawls.end(level.getServer());
    }

    @Override
    public MapCodec<CrawlEnvironment> codec() {
        return CODEC;
    }
}
