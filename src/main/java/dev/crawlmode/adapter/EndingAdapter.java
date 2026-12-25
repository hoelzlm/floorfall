package dev.crawlmode.adapter;

import dev.crawlmode.CrawlMode;
import dev.crawlmode.client.EndingSettings;
import dev.crawlmode.ending.Hollow;
import dev.crawlmode.engine.ending.RuinPlan;
import dev.crawlmode.engine.ending.Scene;
import dev.crawlmode.engine.ending.Show;
import dev.crawlmode.engine.floorgen.FloorLayout;
import dev.crawlmode.network.EndingPayload;
import java.util.Optional;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

final class EndingAdapter {
    private EndingAdapter() {}

    static void register(IEventBus modBus, ModContainer container) {
        Hollow.register(modBus);
        container.registerConfig(ModConfig.Type.CLIENT, EndingSettings.SPEC, EndingSettings.FILE);
        modBus.addListener((RegisterPayloadHandlersEvent event) -> event.registrar(CrawlMode.PROTOCOL_VERSION)
                .playToClient(EndingPayload.TYPE, EndingPayload.CODEC));
    }

    static void show(ServerPlayer player, Show show, Optional<FloorLayout> layout) {
        boolean isOnTheFloor = show.scene() == Scene.CRUMBLING || show.scene() == Scene.FALL;
        RuinPlan plan = isOnTheFloor ? layout.map(RuinPlan::of).orElse(RuinPlan.NONE) : RuinPlan.NONE;
        PacketDistributor.sendToPlayer(player, new EndingPayload(show, plan.rooms()));
    }
}
