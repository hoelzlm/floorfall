package dev.crawlmode.client;

import dev.crawlmode.CrawlMode;
import dev.crawlmode.arms.TrinketSlot;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

@EventBusSubscriber(modid = CrawlMode.MOD_ID, value = Dist.CLIENT)
final class TrinketClient {
    static final int SLOT = 22;
    private static final int HOTBAR_HALF_WIDTH = 91;
    private static final int GAP = 7;
    private static final int OFF_HAND_HEIGHT = 24;
    private static final int FRAME = 0xFF101014;
    private static final int GOLD = 0xFFC8963C;
    private static final int BACKGROUND = 0xE0262630;

    private TrinketClient() {}

    @SubscribeEvent
    static void onRegisterGuiLayers(RegisterGuiLayersEvent event) {
        HudLayers.above(event, VanillaGuiLayers.HOTBAR, "trinket", TrinketClient::draw);
    }

    private static void draw(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
        LocalPlayer crawler = Minecraft.getInstance().player;
        if (crawler == null || crawler.isSpectator() || TrinketSlot.worn(crawler).isEmpty()) {
            return;
        }
        boolean aboveOffHand = !crawler.getOffhandItem().isEmpty() && crawler.getMainArm() == HumanoidArm.RIGHT;
        drawSlot(graphics, Minecraft.getInstance().font, TrinketSlot.worn(crawler), graphics.guiWidth() / 2 - HOTBAR_HALF_WIDTH - GAP - SLOT,
                graphics.guiHeight() - SLOT - (aboveOffHand ? OFF_HAND_HEIGHT : 0));
    }

    static void drawSlot(GuiGraphicsExtractor graphics, Font font, ItemStack trinket, int left, int top) {
        graphics.fill(left, top, left + SLOT, top + SLOT, FRAME);
        graphics.fill(left + 1, top + 1, left + SLOT - 1, top + SLOT - 1, GOLD);
        graphics.fill(left + 2, top + 2, left + SLOT - 2, top + SLOT - 2, BACKGROUND);
        if (!trinket.isEmpty()) {
            graphics.item(trinket, left + 3, top + 3);
            graphics.itemDecorations(font, trinket, left + 3, top + 3);
        }
    }
}
