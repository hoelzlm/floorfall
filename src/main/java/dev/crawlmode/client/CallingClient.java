package dev.crawlmode.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.crawlmode.CrawlMode;
import dev.crawlmode.calling.Passives;
import dev.crawlmode.engine.Clock;
import dev.crawlmode.engine.calling.Calling;
import dev.crawlmode.engine.calling.CallingView;
import dev.crawlmode.engine.calling.Improvement;
import dev.crawlmode.network.CallingPayload;
import java.util.Optional;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;

@EventBusSubscriber(modid = CrawlMode.MOD_ID, value = Dist.CLIENT)
public final class CallingClient {
    static final KeyMapping KEY = new KeyMapping("key.crawlmode.calling", InputConstants.KEY_H, FloorMapClient.CATEGORY);
    private static final int BELOW_TIMER = 25;
    private static final int PADDING = 4;
    private static final int LINE = 9;
    private static final int BACKGROUND = 0xD0101018;
    private static final int ACCENT = 0xFFFFC832;
    private static final int TEXT = 0xFFFFFFFF;

    private static CallingView view = new CallingView.None();
    private static int ticksSinceShown;
    private static boolean putAside;

    private CallingClient() {}

    static CallingView view() {
        return view;
    }

    static boolean isChoosing() {
        return view instanceof CallingView.Choosing || view instanceof CallingView.Growing;
    }

    static Optional<Calling> calling() {
        return switch (view) {
            case CallingView.None ignored -> Optional.empty();
            case CallingView.Choosing ignored -> Optional.empty();
            case CallingView.Called called -> Passives.rules().find(called.calling());
            case CallingView.Growing growing -> Passives.rules().find(growing.calling());
            case CallingView.Grown grown -> Passives.rules().find(grown.calling());
        };
    }

    static Optional<Improvement> improvement() {
        return view instanceof CallingView.Grown grown
                ? calling().flatMap(calling -> calling.improvement(grown.improvement())) : Optional.empty();
    }

    static int secondsLeft() {
        int ticksLeft = switch (view) {
            case CallingView.Choosing choosing -> choosing.ticksLeft();
            case CallingView.Growing growing -> growing.ticksLeft();
            case CallingView.None ignored -> 0;
            case CallingView.Called ignored -> 0;
            case CallingView.Grown ignored -> 0;
        };
        return Math.max(0, Math.ceilDiv(ticksLeft - ticksSinceShown, Clock.TICKS_PER_SECOND));
    }

    private static Component told(Calling calling) {
        return improvement().map(improvement -> Component.translatable("message.crawlmode.calling.shown_grown", calling.name(),
                        improvement.name(), improvement.text()))
                .orElseGet(() -> Component.translatable("message.crawlmode.calling.shown", calling.name(), calling.text()))
                .withColor(calling.colour());
    }

    static Identifier icon(Calling calling) {
        return Identifier.fromNamespaceAndPath(CrawlMode.MOD_ID, "calling/" + calling.id());
    }

    static void putAside() {
        putAside = true;
    }

    private static void show(CallingView received) {
        view = received;
        ticksSinceShown = 0;
        putAside = false;
    }

    @SubscribeEvent
    static void onRegisterKeyMappings(RegisterKeyMappingsEvent event) {
        event.register(KEY);
    }

    @SubscribeEvent
    static void onRegisterPayloadHandlers(RegisterClientPayloadHandlersEvent event) {
        event.register(CallingPayload.TYPE, (payload, context) -> context.enqueueWork(() -> show(payload.view())));
    }

    @SubscribeEvent
    static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        show(new CallingView.None());
    }

    @SubscribeEvent
    static void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            return;
        }
        if (!minecraft.isPaused()) {
            ticksSinceShown++;
        }
        boolean asked = false;
        while (KEY.consumeClick()) {
            asked = true;
        }
        if (minecraft.gui.screen() != null) {
            return;
        }
        if (isChoosing() && (asked || !putAside)) {
            minecraft.gui.setScreen(new CallingScreen());
        } else if (asked) {
            minecraft.player.sendSystemMessage(calling().map(CallingClient::told)
                    .orElseGet(() -> Component.translatable("message.crawlmode.calling.none")));
        }
    }

    @SubscribeEvent
    static void onRegisterGuiLayers(RegisterGuiLayersEvent event) {
        HudLayers.above(event, VanillaGuiLayers.HOTBAR, "calling", CallingClient::drawReminder);
    }

    private static void drawReminder(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!isChoosing() || minecraft.gui.screen() != null) {
            return;
        }
        Component reminder = Component.translatable(view instanceof CallingView.Growing
                ? "hud.crawlmode.calling.grow" : "hud.crawlmode.calling.choose", KEY.getTranslatedKeyMessage(), secondsLeft());
        int half = minecraft.font.width(reminder) / 2 + PADDING;
        int centre = graphics.guiWidth() / 2;
        int top = BELOW_TIMER;
        graphics.fill(centre - half, top - PADDING, centre + half, top + LINE + PADDING - 1, BACKGROUND);
        graphics.fill(centre - half, top - PADDING, centre + half, top - PADDING + 1, ACCENT);
        graphics.centeredText(minecraft.font, reminder, centre, top, TEXT);
    }
}
