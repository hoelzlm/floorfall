package dev.crawlmode.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.crawlmode.CrawlMode;
import dev.crawlmode.client.FloorMapSettings.Corner;
import dev.crawlmode.engine.progression.CharacterSheet;
import dev.crawlmode.network.CharacterSheetPayload;
import java.util.Optional;
import net.minecraft.ChatFormatting;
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
public final class CharacterSheetClient {
    static final KeyMapping OPEN_KEY =
            new KeyMapping("key.crawlmode.character_sheet", InputConstants.KEY_K, FloorMapClient.CATEGORY);
    private static final int MARGIN = 4;
    private static final int WIDTH = 84;
    private static final int HEIGHT = 34;
    static final int TAKEN_WIDTH = WIDTH + 2 * MARGIN;
    private static final int EXPERIENCE_TOP = 10;
    private static final int EXPERIENCE_HEIGHT = 5;
    private static final int MANA_TOP = 17;
    private static final int MANA_HEIGHT = 12;
    private static final int TEXT = 0xFFFFFFFF;
    private static final int POINTS_TEXT = 0xFFFFD04A;
    private static final int BAR_FRAME = 0xFF101014;
    private static final int BAR_EMPTY = 0xFF34343C;
    private static final int EXPERIENCE_LIGHT = 0xFFF2B84B;
    private static final int EXPERIENCE_DARK = 0xFFB9761F;
    private static final int MANA_LIGHT = 0xFF4F8DF5;
    private static final int MANA_DARK = 0xFF2A53B8;

    private static CharacterSheet sheet;

    private CharacterSheetClient() {}

    static Optional<CharacterSheet> sheet() {
        return Optional.ofNullable(sheet);
    }

    @SubscribeEvent
    static void onRegisterKeyMappings(RegisterKeyMappingsEvent event) {
        event.register(OPEN_KEY);
    }

    @SubscribeEvent
    static void onRegisterPayloadHandlers(RegisterClientPayloadHandlersEvent event) {
        event.register(CharacterSheetPayload.TYPE,
                (payload, context) -> context.enqueueWork(() -> sheet = payload.sheet().orElse(null)));
    }

    @SubscribeEvent
    static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        sheet = null;
    }

    @SubscribeEvent
    static void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        while (OPEN_KEY.consumeClick()) {
            if (minecraft.player == null || minecraft.gui.screen() != null) {
                continue;
            }
            if (sheet != null) {
                minecraft.gui.setScreen(new CharacterSheetScreen());
            } else {
                minecraft.player.sendOverlayMessage(Component.translatable("screen.crawlmode.character_sheet.closed"));
            }
        }
    }

    @SubscribeEvent
    static void onRegisterGuiLayers(RegisterGuiLayersEvent event) {
        event.registerAbove(VanillaGuiLayers.HOTBAR, Identifier.fromNamespaceAndPath(CrawlMode.MOD_ID, "progression"),
                CharacterSheetClient::drawHud);
    }

    private static void drawHud(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
        Minecraft minecraft = Minecraft.getInstance();
        if (sheet == null || minecraft.player == null || minecraft.gui.screen() != null) {
            return;
        }
        CharacterSheet shown = sheet;
        boolean mapInTheWay = FloorMapClient.mapIn(Corner.BOTTOM_LEFT, graphics.guiWidth(), graphics.guiHeight()).isPresent();
        int left = mapInTheWay ? graphics.guiWidth() - WIDTH - MARGIN : MARGIN;
        int top = graphics.guiHeight() - HEIGHT;
        Component level = Component.translatable("hud.crawlmode.level", shown.level());
        graphics.text(minecraft.font, level, left, top, TEXT);
        if (shown.unspentPoints() > 0) {
            Component points = Component.translatable("hud.crawlmode.points", shown.unspentPoints(),
                    OPEN_KEY.getTranslatedKeyMessage().copy().withStyle(ChatFormatting.WHITE));
            if (minecraft.font.width(level) + minecraft.font.width(points) >= WIDTH) {
                points = Component.literal("+" + shown.unspentPoints());
            }
            graphics.text(minecraft.font, points, left + WIDTH - minecraft.font.width(points), top, POINTS_TEXT);
        }
        drawExperience(graphics, shown, left, top + EXPERIENCE_TOP, WIDTH, EXPERIENCE_HEIGHT);
        drawMana(graphics, shown, left, top + MANA_TOP, WIDTH, MANA_HEIGHT);
        graphics.centeredText(minecraft.font, shown.mana() + "/" + shown.maxMana(), left + WIDTH / 2,
                top + MANA_TOP + 2, TEXT);
    }

    static void drawExperience(GuiGraphicsExtractor graphics, CharacterSheet shown, int left, int top, int width,
            int height) {
        double share = shown.atMaxLevel() ? 1 : (double) shown.experience() / shown.experienceForNextLevel();
        drawBar(graphics, left, top, width, height, share, EXPERIENCE_LIGHT, EXPERIENCE_DARK);
    }

    static void drawMana(GuiGraphicsExtractor graphics, CharacterSheet shown, int left, int top, int width, int height) {
        double share = shown.maxMana() == 0 ? 0 : (double) shown.mana() / shown.maxMana();
        drawBar(graphics, left, top, width, height, share, MANA_LIGHT, MANA_DARK);
    }

    private static void drawBar(GuiGraphicsExtractor graphics, int left, int top, int width, int height, double share,
            int light, int dark) {
        graphics.fill(left, top, left + width, top + height, BAR_FRAME);
        graphics.fill(left + 1, top + 1, left + width - 1, top + height - 1, BAR_EMPTY);
        int filled = (int) Math.round((width - 2) * share);
        if (filled > 0) {
            graphics.fillGradient(left + 1, top + 1, left + 1 + filled, top + height - 1, light, dark);
        }
    }
}
