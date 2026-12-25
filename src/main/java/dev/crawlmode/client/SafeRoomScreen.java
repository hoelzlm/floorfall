package dev.crawlmode.client;

import dev.crawlmode.network.SafeRoomChoicePayload;
import dev.crawlmode.network.SafeRoomOfferPayload;
import java.util.List;
import java.util.UUID;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

final class SafeRoomScreen extends Screen {
    private static final int WIDTH = 200;
    private static final int HEIGHT = 20;
    private static final int ROW = 22;
    private static final int TITLE_ROOM = 16;
    private static final int TEXT = 0xFFFFFFFF;

    private final BlockPos door;
    private final List<SafeRoomOfferPayload.Host> hosts;
    private final UUID self;

    SafeRoomScreen(BlockPos door, List<SafeRoomOfferPayload.Host> hosts, UUID self) {
        super(Component.translatable("screen.crawlmode.saferoom"));
        this.door = door;
        this.hosts = hosts;
        this.self = self;
    }

    private int top() {
        return (height - (hosts.size() + 1) * ROW + TITLE_ROOM) / 2;
    }

    @Override
    protected void init() {
        for (int i = 0; i < hosts.size(); i++) {
            SafeRoomOfferPayload.Host host = hosts.get(i);
            choice(Component.translatable("screen.crawlmode.saferoom.visit", host.name()), i, host.crawler());
        }
        choice(Component.translatable("screen.crawlmode.saferoom.own"), hosts.size(), self);
    }

    private void choice(Component label, int row, UUID owner) {
        addRenderableWidget(Button.builder(label, button -> {
            ClientPacketDistributor.sendToServer(new SafeRoomChoicePayload(door, owner));
            onClose();
        }).bounds((width - WIDTH) / 2, top() + row * ROW, WIDTH, HEIGHT).build());
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(graphics, mouseX, mouseY, partialTick);
        graphics.centeredText(font, title, width / 2, top() - TITLE_ROOM, TEXT);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public boolean isInGameUi() {
        return true;
    }
}
