package dev.crawlmode.client;

import dev.crawlmode.CrawlMode;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.GuiLayer;

final class HudLayers {
    private HudLayers() {}

    static void above(RegisterGuiLayersEvent event, Identifier below, String name, GuiLayer layer) {
        event.registerAbove(below, id(name), shownWithTheHud(layer));
    }

    static void aboveAll(RegisterGuiLayersEvent event, String name, GuiLayer layer) {
        event.registerAboveAll(id(name), shownWithTheHud(layer));
    }

    private static Identifier id(String name) {
        return Identifier.fromNamespaceAndPath(CrawlMode.MOD_ID, name);
    }

    private static GuiLayer shownWithTheHud(GuiLayer layer) {
        return (graphics, deltaTracker) -> {
            if (!Minecraft.getInstance().gui.hud.isHidden()) {
                layer.render(graphics, deltaTracker);
            }
        };
    }
}
