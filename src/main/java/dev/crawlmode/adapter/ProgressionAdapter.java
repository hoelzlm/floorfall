package dev.crawlmode.adapter;

import dev.crawlmode.CrawlMode;
import dev.crawlmode.engine.Effect;
import dev.crawlmode.engine.Event;
import dev.crawlmode.engine.progression.Bonus;
import dev.crawlmode.engine.progression.CharacterSheet;
import dev.crawlmode.engine.progression.ProgressionRules;
import dev.crawlmode.network.CharacterSheetPayload;
import dev.crawlmode.network.CrawlPayloads;
import dev.crawlmode.network.SpendStatPointsPayload;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

final class ProgressionAdapter {
    private static final String RULES_RESOURCE = "/data/crawlmode/progression/progression.txt";

    private record AttributeBonus(Bonus bonus, Holder<Attribute> attribute, AttributeModifier.Operation operation) {
        private Identifier id() {
            return Identifier.fromNamespaceAndPath(CrawlMode.MOD_ID, "stat/" + bonus.key());
        }

        private void set(ServerPlayer player, double amount) {
            AttributeInstance instance = player.getAttribute(attribute);
            Identifier id = id();
            AttributeModifier current = instance.getModifier(id);
            if ((current == null ? 0 : current.amount()) == amount) {
                return;
            }
            if (amount == 0) {
                instance.removeModifier(id);
            } else {
                instance.addOrReplacePermanentModifier(new AttributeModifier(id, amount, operation));
            }
        }
    }

    private ProgressionAdapter() {}

    private static List<AttributeBonus> attributeBonuses() {
        return List.of(
                new AttributeBonus(Bonus.MELEE_DAMAGE, Attributes.ATTACK_DAMAGE, AttributeModifier.Operation.ADD_VALUE),
                new AttributeBonus(Bonus.MOVEMENT_SPEED, Attributes.MOVEMENT_SPEED,
                        AttributeModifier.Operation.ADD_MULTIPLIED_BASE),
                new AttributeBonus(Bonus.ATTACK_SPEED, Attributes.ATTACK_SPEED,
                        AttributeModifier.Operation.ADD_MULTIPLIED_BASE),
                new AttributeBonus(Bonus.MAX_HEALTH, Attributes.MAX_HEALTH, AttributeModifier.Operation.ADD_VALUE));
    }

    static void register(IEventBus modBus, Consumer<Event> sink) {
        modBus.addListener((RegisterPayloadHandlersEvent event) -> CrawlPayloads.registrar(event)
                .playToClient(CharacterSheetPayload.TYPE, CharacterSheetPayload.CODEC)
                .playToServer(SpendStatPointsPayload.TYPE, SpendStatPointsPayload.CODEC,
                        (payload, context) -> context.enqueueWork(() -> sink.accept(new Event.StatPointsSpent(
                                context.player().getUUID(), payload.stat(), payload.points())))));
    }

    static ProgressionRules loadRules() {
        try (InputStream in = ProgressionAdapter.class.getResourceAsStream(RULES_RESOURCE)) {
            if (in == null) {
                throw new IllegalStateException("Missing " + RULES_RESOURCE);
            }
            return ProgressionRules.load(new InputStreamReader(in, StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    static void show(MinecraftServer server, Effect.ShowCharacterSheet show) {
        update(server, show.crawler(), Optional.of(show.sheet()));
    }

    static void clear(MinecraftServer server, Effect.ClearCharacterSheet clear) {
        update(server, clear.crawler(), Optional.empty());
    }

    private static void update(MinecraftServer server, UUID crawler, Optional<CharacterSheet> sheet) {
        ServerPlayer player = server.getPlayerList().getPlayer(crawler);
        if (player == null) {
            return;
        }
        for (AttributeBonus applied : attributeBonuses()) {
            applied.set(player, sheet.map(s -> s.bonus(applied.bonus())).orElse(0.0));
        }
        if (player.connection.hasChannel(CharacterSheetPayload.TYPE)) {
            PacketDistributor.sendToPlayer(player, new CharacterSheetPayload(sheet));
        }
    }
}
