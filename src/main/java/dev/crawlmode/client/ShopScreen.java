package dev.crawlmode.client;

import dev.crawlmode.network.ChooseOfferPayload;
import dev.crawlmode.network.CloseShopPayload;
import dev.crawlmode.network.ShopPayload;
import dev.crawlmode.npc.NpcTypes;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

final class ShopScreen extends Screen {
    private static final int PANEL_WIDTH = 250;
    private static final int PADDING = 10;
    private static final int TITLE_TOP = 10;
    private static final int ROWS_TOP = 26;
    private static final int ROW_STEP = 24;
    private static final int ROW_HEIGHT = 22;
    private static final int HINT_HEIGHT = 18;
    private static final int BUTTON_WIDTH = 34;
    private static final int BUTTON_HEIGHT = 16;
    private static final int ITEM_SIZE = 16;
    private static final int PRICE_WIDTH = 40;
    private static final int TEXT = 0xFFFFFFFF;
    private static final int QUIET_TEXT = 0xFFB4B4C0;
    private static final int PRICE_TEXT = 0xFFFFD04A;
    private static final int TOO_DEAR_TEXT = 0xFFF0706A;

    private final List<Button> buttons = new ArrayList<>();
    private ShopPayload shop;

    ShopScreen(ShopPayload shop) {
        super(Component.translatable("entity.crawlmode." + shop.trader()));
        this.shop = shop;
    }

    void update(ShopPayload next) {
        shop = next;
        rebuildWidgets();
    }

    private int panelHeight() {
        return ROWS_TOP + shop.lines().size() * ROW_STEP + HINT_HEIGHT;
    }

    private int left() {
        return (width - PANEL_WIDTH) / 2;
    }

    private int top() {
        return (height - panelHeight()) / 2;
    }

    private int right() {
        return left() + PANEL_WIDTH - PADDING;
    }

    private int rowTop(int row) {
        return top() + ROWS_TOP + row * ROW_STEP;
    }

    private int coins() {
        return minecraft.player == null ? 0 : minecraft.player.getInventory().countItem(NpcTypes.COIN.get());
    }

    @Override
    protected void init() {
        buttons.clear();
        for (int row = 0; row < shop.lines().size(); row++) {
            int offer = row;
            buttons.add(addRenderableWidget(Button.builder(Component.translatable("screen.crawlmode.shop.buy"),
                    button -> ClientPacketDistributor.sendToServer(new ChooseOfferPayload(offer)))
                    .bounds(right() - BUTTON_WIDTH - 3, rowTop(row) + 3, BUTTON_WIDTH, BUTTON_HEIGHT).build()));
        }
        refreshButtons();
    }

    private void refreshButtons() {
        int coins = coins();
        for (int row = 0; row < buttons.size(); row++) {
            ShopPayload.Line line = shop.lines().get(row);
            buttons.get(row).active = line.left() > 0 && coins >= line.price();
        }
    }

    @Override
    public void tick() {
        refreshButtons();
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(graphics, mouseX, mouseY, partialTick);
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, CharacterSheetScreen.PANEL, left(), top(), PANEL_WIDTH, panelHeight());
        int left = left() + PADDING;
        graphics.text(font, title, left, top() + TITLE_TOP, TEXT);
        int coins = coins();
        Component purse = Component.translatable("screen.crawlmode.shop." + (coins == 1 ? "coin" : "coins"), coins);
        int purseLeft = right() - font.width(purse);
        graphics.text(font, purse, purseLeft, top() + TITLE_TOP, PRICE_TEXT);
        graphics.item(NpcTypes.COIN.toStack(), purseLeft - ITEM_SIZE - 3, top() + TITLE_TOP - 4);
        for (int row = 0; row < shop.lines().size(); row++) {
            drawLine(graphics, shop.lines().get(row), left, rowTop(row));
        }
        graphics.text(font, Component.translatable("screen.crawlmode.shop.hint"), left, rowTop(shop.lines().size()) + 3, QUIET_TEXT);
    }

    private void drawLine(GuiGraphicsExtractor graphics, ShopPayload.Line line, int left, int top) {
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, CharacterSheetScreen.ROW, left, top, right() - left, ROW_HEIGHT);
        graphics.item(line.goods(), left + 4, top + 3);
        graphics.itemDecorations(font, line.goods(), left + 4, top + 3);
        int priceRight = right() - BUTTON_WIDTH - 8;
        int textLeft = left + ITEM_SIZE + 9;
        boolean soldOut = line.left() == 0;
        FormattedCharSequence name = font.split(line.goods().getHoverName(), priceRight - PRICE_WIDTH - textLeft).getFirst();
        graphics.text(font, name, textLeft, top + 3, soldOut ? QUIET_TEXT : TEXT);
        graphics.text(font, soldOut ? Component.translatable("screen.crawlmode.shop.sold_out")
                : Component.translatable("screen.crawlmode.shop.left", line.left()), textLeft, top + 12, QUIET_TEXT);
        String price = String.valueOf(line.price());
        int priceLeft = priceRight - font.width(price);
        graphics.text(font, price, priceLeft, top + 7, soldOut ? QUIET_TEXT : coins() >= line.price() ? PRICE_TEXT : TOO_DEAR_TEXT);
        graphics.item(NpcTypes.COIN.toStack(), priceLeft - ITEM_SIZE - 1, top + 3);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        int left = left() + PADDING;
        for (int row = 0; row < shop.lines().size(); row++) {
            ItemStack goods = shop.lines().get(row).goods();
            boolean over = mouseX >= left && mouseX < right() - BUTTON_WIDTH - PRICE_WIDTH - 8
                    && mouseY >= rowTop(row) && mouseY < rowTop(row) + ROW_HEIGHT;
            if (over && !goods.isEmpty()) {
                graphics.setTooltipForNextFrame(font, goods, mouseX, mouseY);
            }
        }
    }

    @Override
    public void removed() {
        if (minecraft.getConnection() != null) {
            ClientPacketDistributor.sendToServer(new CloseShopPayload());
        }
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (minecraft.options.keyInventory.matches(event)) {
            onClose();
            return true;
        }
        return super.keyPressed(event);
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
