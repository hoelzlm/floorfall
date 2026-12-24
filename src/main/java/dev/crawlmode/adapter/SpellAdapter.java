package dev.crawlmode.adapter;

import dev.crawlmode.CrawlMode;
import dev.crawlmode.arms.Sips;
import dev.crawlmode.calling.Donations;
import dev.crawlmode.engine.Effect;
import dev.crawlmode.engine.Event;
import dev.crawlmode.engine.magic.SpellDef;
import dev.crawlmode.engine.magic.SpellRules;
import dev.crawlmode.engine.magic.TomeOutcome;
import dev.crawlmode.magic.Magic;
import dev.crawlmode.magic.Spells;
import dev.crawlmode.network.CastSpellPayload;
import dev.crawlmode.network.ChooseSpellPayload;
import dev.crawlmode.network.CycleSpellsPayload;
import dev.crawlmode.network.SpellbookPayload;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

final class SpellAdapter {
    private SpellAdapter() {}

    static void register(IEventBus modBus, Consumer<Event> sink) {
        Magic.register(modBus, (crawler, spell) -> sink.accept(new Event.SpellTomeRead(crawler, spell)));
        modBus.addListener((RegisterPayloadHandlersEvent event) -> event.registrar(CrawlMode.PROTOCOL_VERSION)
                .playToClient(SpellbookPayload.TYPE, SpellbookPayload.CODEC)
                .playToServer(CastSpellPayload.TYPE, CastSpellPayload.CODEC, (payload, context) -> context.enqueueWork(() -> {
                    if (context.player().isAlive() && !context.player().isSpectator() && !Sips.isStatue(context.player())) {
                        sink.accept(new Event.SpellCastAsked(context.player().getUUID(), Donations.spendable(context.player())));
                    }
                }))
                .playToServer(ChooseSpellPayload.TYPE, ChooseSpellPayload.CODEC, (payload, context) -> context.enqueueWork(
                        () -> sink.accept(new Event.SpellChosen(context.player().getUUID(), payload.spell()))))
                .playToServer(CycleSpellsPayload.TYPE, CycleSpellsPayload.CODEC, (payload, context) -> context.enqueueWork(
                        () -> sink.accept(new Event.SpellsCycled(context.player().getUUID(), payload.forwards() ? 1 : -1)))));
    }

    static SpellRules rules() {
        return Magic.rules();
    }

    private static SpellDef spell(String id) {
        return Magic.rules().find(id).orElseThrow();
    }

    static void cast(MinecraftServer server, Effect.CastSpell cast, Consumer<Event> sink) {
        ServerPlayer caster = server.getPlayerList().getPlayer(cast.crawler());
        boolean tookHold = caster != null && Spells.cast(caster, spell(cast.spell()), cast.strength());
        sink.accept(new Event.SpellResolved(cast.crawler(), cast.spell(), tookHold));
    }

    static void refuse(MinecraftServer server, Effect.SpellRefused refused) {
        ServerPlayer caster = server.getPlayerList().getPlayer(refused.crawler());
        if (caster != null) {
            Spells.fizzle(caster);
            caster.sendOverlayMessage(Component.translatable("spell.crawlmode.refused." + refused.reason().key())
                    .withStyle(ChatFormatting.RED));
        }
    }

    static void study(MinecraftServer server, Effect.TomeStudied studied) {
        ServerPlayer reader = server.getPlayerList().getPlayer(studied.crawler());
        if (reader == null) {
            return;
        }
        SpellDef spell = spell(studied.spell());
        TomeOutcome outcome = studied.outcome();
        reader.sendOverlayMessage(Component.translatable("spell.crawlmode.tome." + outcome.key(), spell.name())
                .withColor(spell.colour()));
        if (!outcome.spendsTheTome()) {
            return;
        }
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack held = reader.getItemInHand(hand);
            if (held.is(Magic.tome(studied.spell()))) {
                held.consume(1, reader);
                break;
            }
        }
        Spells.celebrateLearning(reader, spell);
    }

    static void rankUp(MinecraftServer server, Effect.SpellRankedUp up) {
        ServerPlayer caster = server.getPlayerList().getPlayer(up.crawler());
        if (caster != null) {
            Spells.celebrateRankUp(caster, spell(up.spell()));
        }
    }

    static void show(MinecraftServer server, Effect.ShowSpellbook show) {
        send(server, show.crawler(), new SpellbookPayload(Optional.of(show.book())));
    }

    static void clear(MinecraftServer server, Effect.ClearSpellbook clear) {
        send(server, clear.crawler(), new SpellbookPayload(Optional.empty()));
    }

    private static void send(MinecraftServer server, UUID crawler, SpellbookPayload payload) {
        ServerPlayer player = server.getPlayerList().getPlayer(crawler);
        if (player != null && player.connection.hasChannel(SpellbookPayload.TYPE)) {
            PacketDistributor.sendToPlayer(player, payload);
        }
    }
}
