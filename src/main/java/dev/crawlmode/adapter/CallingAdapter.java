package dev.crawlmode.adapter;

import dev.crawlmode.CrawlMode;
import dev.crawlmode.calling.CallingHooks;
import dev.crawlmode.calling.Donations;
import dev.crawlmode.calling.Passives;
import dev.crawlmode.engine.Effect;
import dev.crawlmode.engine.Event;
import dev.crawlmode.engine.calling.CallingRules;
import dev.crawlmode.network.CallingPayload;
import dev.crawlmode.network.ChooseCallingPayload;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

final class CallingAdapter {
    private CallingAdapter() {}

    static void register(IEventBus modBus, CallingHooks hooks, Consumer<Event> sink) {
        modBus.addListener((RegisterPayloadHandlersEvent event) -> event.registrar(CrawlMode.PROTOCOL_VERSION)
                .playToClient(CallingPayload.TYPE, CallingPayload.CODEC)
                .playToServer(ChooseCallingPayload.TYPE, ChooseCallingPayload.CODEC, (payload, context) -> context.enqueueWork(
                        () -> sink.accept(new Event.CallingChosen(context.player().getUUID(), payload.calling())))));
        Passives.register(hooks, (crawler, deed) -> sink.accept(new Event.Filmed(crawler, deed)));
    }

    static CallingRules rules() {
        return Passives.rules();
    }

    private static void withCrawler(MinecraftServer server, UUID crawler, Consumer<ServerPlayer> act) {
        ServerPlayer player = server.getPlayerList().getPlayer(crawler);
        if (player != null) {
            act.accept(player);
        }
    }

    static void show(MinecraftServer server, Effect.ShowCalling show) {
        withCrawler(server, show.crawler(), player -> {
            if (player.connection.hasChannel(CallingPayload.TYPE)) {
                PacketDistributor.sendToPlayer(player, new CallingPayload(show.view()));
            }
        });
    }

    static void begin(MinecraftServer server, Effect.CallingBegins begins) {
        withCrawler(server, begins.crawler(), player -> Passives.begin(player, begins.calling()));
    }

    static void grow(MinecraftServer server, Effect.CallingGrows grows) {
        withCrawler(server, grows.crawler(), player -> Passives.begin(player, grows.calling()));
    }

    static void payInBlood(MinecraftServer server, Effect.PayInBlood pay) {
        withCrawler(server, pay.crawler(), player -> Donations.pay(player, pay.health(), pay.seconds()));
    }

    static void strike(MinecraftServer server, Effect.PassiveStrikes strikes) {
        withCrawler(server, strikes.crawler(), player -> Passives.strike(player, strikes.calling(), strikes.passive()));
    }
}
