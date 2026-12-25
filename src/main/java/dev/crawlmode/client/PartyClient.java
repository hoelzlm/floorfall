package dev.crawlmode.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.crawlmode.CrawlMode;
import dev.crawlmode.client.FloorMapSettings.Corner;
import dev.crawlmode.engine.party.PartyBoard;
import dev.crawlmode.engine.party.PartyView;
import dev.crawlmode.engine.ranking.Ranks;
import dev.crawlmode.network.PartyBoardPayload;
import dev.crawlmode.network.PartyHealthPayload;
import dev.crawlmode.network.PartyOrderPayload;
import dev.crawlmode.network.PartyViewPayload;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;

@EventBusSubscriber(modid = CrawlMode.MOD_ID, value = Dist.CLIENT)
public final class PartyClient {
    static final KeyMapping OPEN_KEY =
            new KeyMapping("key.crawlmode.party", InputConstants.KEY_J, FloorMapClient.CATEGORY);
    static final KeyMapping ACCEPT_KEY =
            new KeyMapping("key.crawlmode.party_accept", InputConstants.KEY_Y, FloorMapClient.CATEGORY);
    private static final int ROW = 13;
    private static final int PADDING = 3;
    private static final int LINE = 10;
    private static final int BACKGROUND = 0x90101018;
    private static final int TEXT = 0xFFFFFFFF;
    private static final int QUIET = 0xFF9A9AA6;
    private static final int LEADER = 0xFFFFD04A;
    private static final int FALLEN = 0xFFE05050;
    private static final int BAR_EMPTY = 0xFF34343C;
    private static final int BAR_FULL = 0xFF55C755;
    private static final int BAR_LOW = 0xFFE05050;

    private static PartyView view = PartyView.NONE;
    private static PartyBoard board;
    private static Ranks ranks = Ranks.NONE;
    private static final Map<UUID, PartyHealthPayload.Health> HEALTH = new HashMap<>();

    private PartyClient() {}

    static Optional<PartyBoard> board() {
        return Optional.ofNullable(board);
    }

    static Ranks ranks() {
        return ranks;
    }

    static void order(PartyOrderPayload.Action action, String text) {
        ClientPacketDistributor.sendToServer(new PartyOrderPayload(action, text));
    }

    @SubscribeEvent
    static void onRegisterKeyMappings(RegisterKeyMappingsEvent event) {
        event.register(OPEN_KEY);
        event.register(ACCEPT_KEY);
    }

    @SubscribeEvent
    static void onRegisterPayloadHandlers(RegisterClientPayloadHandlersEvent event) {
        event.register(PartyViewPayload.TYPE, (payload, context) -> context.enqueueWork(() -> view = payload.view()));
        event.register(PartyBoardPayload.TYPE, (payload, context) -> context.enqueueWork(() -> {
            board = payload.board();
            ranks = payload.ranks();
        }));
        event.register(PartyHealthPayload.TYPE, (payload, context) -> context.enqueueWork(() -> {
            HEALTH.clear();
            payload.mates().forEach(mate -> HEALTH.put(mate.crawler(), mate));
        }));
    }

    @SubscribeEvent
    static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        view = PartyView.NONE;
        board = null;
        ranks = Ranks.NONE;
        HEALTH.clear();
    }

    @SubscribeEvent
    static void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        while (OPEN_KEY.consumeClick()) {
            if (minecraft.player != null && minecraft.gui.screen() == null) {
                minecraft.gui.setScreen(new PartyScreen());
            }
        }
        while (ACCEPT_KEY.consumeClick()) {
            if (minecraft.player != null && minecraft.gui.screen() == null && !view.invitations().isEmpty()) {
                order(PartyOrderPayload.Action.ACCEPT, view.invitations().getLast().party());
            }
        }
    }

    @SubscribeEvent
    static void onRegisterGuiLayers(RegisterGuiLayersEvent event) {
        HudLayers.above(event, VanillaGuiLayers.HOTBAR, "party", PartyClient::drawHud);
    }

    static Optional<PartyHudPlacement> taken(int guiWidth, int guiHeight) {
        boolean nothing = view.invitations().isEmpty()
                && (view.members().size() < 2 || !PartySettings.LIST_ON_HUD.get());
        return nothing ? Optional.empty() : Optional.of(placement(guiWidth, guiHeight));
    }

    private static PartyHudPlacement placement(int guiWidth, int guiHeight) {
        return PartyHudPlacement.of(guiWidth, guiHeight, Arrays.stream(Corner.values())
                .filter(corner -> FloorMapClient.mapIn(corner, guiWidth, guiHeight).isPresent()).findFirst());
    }

    private static void drawHud(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.gui.screen() != null) {
            return;
        }
        PartyHudPlacement place = placement(graphics.guiWidth(), graphics.guiHeight());
        int top = place.top();
        if (PartySettings.LIST_ON_HUD.get()) {
            top = drawList(graphics, minecraft.font, place, minecraft.player.getUUID());
        }
        if (!view.invitations().isEmpty()) {
            drawInvitation(graphics, minecraft.font, place, top, view.invitations().getLast());
        }
    }

    private static int drawList(GuiGraphicsExtractor graphics, Font font, PartyHudPlacement place, UUID self) {
        int myFloor = view.members().stream().filter(member -> member.crawler().equals(self))
                .mapToInt(PartyView.Member::floor).findFirst().orElse(0);
        List<PartyView.Member> mates = view.members().stream().filter(member -> !member.crawler().equals(self)).toList();
        int shown = Math.min(mates.size(), Math.max(0, (place.bottom() - place.top()) / ROW));
        int top = place.top();
        for (PartyView.Member mate : mates.subList(0, shown)) {
            drawMate(graphics, font, place, top, mate, myFloor);
            top += ROW;
        }
        return top;
    }

    private static void drawMate(GuiGraphicsExtractor graphics, Font font, PartyHudPlacement place, int top,
            PartyView.Member mate, int myFloor) {
        graphics.fill(place.left(), top, place.right(), top + ROW - 1, BACKGROUND);
        boolean gone = !mate.online() || mate.fallen();
        PartyHealthPayload.Health health = gone ? null : HEALTH.get(mate.crawler());
        Component state = mate.fallen() ? Component.translatable("hud.crawlmode.party.fallen")
                : !mate.online() ? Component.translatable("hud.crawlmode.party.offline")
                : health == null ? Component.empty() : Component.literal(String.valueOf(health.health()));
        if (!gone && mate.floor() != myFloor) {
            Component floor = mate.floor() == 0 ? Component.translatable("hud.crawlmode.party.surface")
                    : Component.translatable("hud.crawlmode.party.floor", mate.floor());
            state = floor.copy().withStyle(ChatFormatting.AQUA).append(" ").append(state.copy().withStyle(ChatFormatting.WHITE));
        }
        int right = place.right() - PADDING;
        graphics.text(font, state, right - font.width(state), top + 1, mate.fallen() ? FALLEN : gone ? QUIET : TEXT);
        String name = (mate.leader() ? "★" : "") + mate.name();
        int room = right - font.width(state) - place.left() - 2 * PADDING;
        graphics.text(font, font.plainSubstrByWidth(name, room), place.left() + PADDING, top + 1,
                gone ? QUIET : mate.leader() ? LEADER : TEXT);
        if (health != null) {
            int width = place.width() - 2 * PADDING;
            double share = Math.clamp((double) health.health() / Math.max(1, health.most()), 0, 1);
            int left = place.left() + PADDING;
            graphics.fill(left, top + 10, left + width, top + 11, BAR_EMPTY);
            graphics.fill(left, top + 10, left + (int) Math.ceil(width * share), top + 11, share > 0.35 ? BAR_FULL : BAR_LOW);
        }
    }

    private static void drawInvitation(GuiGraphicsExtractor graphics, Font font, PartyHudPlacement place, int top,
            PartyView.Offer offer) {
        int room = place.width() - 2 * PADDING;
        List<FormattedCharSequence> lines = new ArrayList<>(font.split(Component.translatable(
                "hud.crawlmode.party.invitation", offer.from(), offer.party()), room));
        lines.addAll(font.split(Component.translatable("hud.crawlmode.party.join_key",
                ACCEPT_KEY.getTranslatedKeyMessage().copy().withStyle(ChatFormatting.YELLOW)), room));
        lines.addAll(font.split(Component.translatable("hud.crawlmode.party.answer_key",
                OPEN_KEY.getTranslatedKeyMessage().copy().withStyle(ChatFormatting.YELLOW)), room));
        graphics.fill(place.left(), top, place.right(), top + lines.size() * LINE + 2 * PADDING, BACKGROUND);
        graphics.fill(place.left(), top, place.right(), top + 1, LEADER);
        int y = top + PADDING;
        for (FormattedCharSequence line : lines) {
            graphics.text(font, line, place.left() + PADDING, y, TEXT);
            y += LINE;
        }
    }
}
