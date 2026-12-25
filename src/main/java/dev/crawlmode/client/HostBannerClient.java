package dev.crawlmode.client;

import dev.crawlmode.CrawlMode;
import dev.crawlmode.network.HostLinePayload;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;

@EventBusSubscriber(modid = CrawlMode.MOD_ID, value = Dist.CLIENT)
public final class HostBannerClient {
    private static final HostBanner BANNER = new HostBanner();
    private static final Component SPEAKER = Component.translatable("crawlmode.host.name");
    private static final int MARGIN = 6;
    private static final int PADDING = 5;
    private static final int LINE_HEIGHT = 10;
    private static final int MAX_TEXT_WIDTH = 300;
    private static final int BELOW_BOSS_BARS = 42;
    private static final int CROSSHAIR_CLEARANCE = 10;
    private static final int BACKGROUND = 0x101018;
    private static final int BACKGROUND_ALPHA = 0xD0;
    private static final int ACCENT = 0xFFC832;
    private static final int TEXT = 0xFFFFFF;
    private static final int OPAQUE = 0xFF;

    private HostBannerClient() {}

    @SubscribeEvent
    static void onClientPayloads(RegisterClientPayloadHandlersEvent event) {
        event.register(HostLinePayload.TYPE, (payload, context) -> BANNER.say(payload.text(), payload.aside()));
    }

    static Optional<String> line() {
        return BANNER.shown().map(HostBanner.Shown::text);
    }

    static void hush() {
        BANNER.clear();
    }

    @SubscribeEvent
    static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        BANNER.clear();
    }

    @SubscribeEvent
    static void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null && !minecraft.isPaused() && BANNER.tick()) {
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_BELL, 1f));
        }
    }

    @SubscribeEvent
    static void onRegisterGuiLayers(RegisterGuiLayersEvent event) {
        HudLayers.above(event, VanillaGuiLayers.BOSS_OVERLAY, "host_banner", HostBannerClient::draw);
    }

    private static void draw(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
        BANNER.shown().ifPresent(shown -> draw(graphics, Minecraft.getInstance().font, shown));
    }

    private static void draw(GuiGraphicsExtractor graphics, Font font, HostBanner.Shown shown) {
        FloorMapClient.TopSpace space = FloorMapClient.freeTopSpace(graphics.guiWidth(), graphics.guiHeight());
        Optional<PartyHudPlacement> party = PartyClient.taken(graphics.guiWidth(), graphics.guiHeight());
        int free = party.filter(taken -> taken.left() < graphics.guiWidth() / 2)
                .map(taken -> Math.max(space.left(), taken.right())).orElse(space.left());
        int until = party.filter(taken -> taken.left() >= graphics.guiWidth() / 2)
                .map(taken -> Math.min(space.right(), taken.left())).orElse(space.right());
        int textWidth = Math.min(MAX_TEXT_WIDTH, until - free - 2 * (MARGIN + PADDING));
        List<FormattedCharSequence> lines = font.split(Component.literal(shown.text()), textWidth);
        int boxWidth = lines.stream().mapToInt(font::width).max().orElse(0) + 2 * PADDING;
        int boxHeight = (lines.size() + 1) * LINE_HEIGHT + 2 * PADDING;
        int centre = Math.clamp(graphics.guiWidth() / 2, free + MARGIN + boxWidth / 2,
                until - MARGIN - boxWidth / 2);
        int left = centre - boxWidth / 2;
        int top = Math.max(MARGIN, Math.min(BELOW_BOSS_BARS, graphics.guiHeight() / 2 - CROSSHAIR_CLEARANCE - boxHeight));

        graphics.fill(left, top, left + boxWidth, top + boxHeight, colour(BACKGROUND, BACKGROUND_ALPHA, shown));
        graphics.fill(left, top, left + boxWidth, top + 1, colour(ACCENT, OPAQUE, shown));
        graphics.centeredText(font, SPEAKER, centre, top + PADDING, colour(ACCENT, OPAQUE, shown));
        int y = top + PADDING + LINE_HEIGHT;
        for (FormattedCharSequence line : lines) {
            graphics.centeredText(font, line, centre, y, colour(TEXT, OPAQUE, shown));
            y += LINE_HEIGHT;
        }
    }

    private static int colour(int rgb, int alpha, HostBanner.Shown shown) {
        return Math.round(alpha * shown.opacity()) << 24 | rgb;
    }
}
