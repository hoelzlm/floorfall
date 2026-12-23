package dev.crawlmode.client;

import dev.crawlmode.CrawlMode;
import dev.crawlmode.calling.Passives;
import dev.crawlmode.engine.LootItem;
import dev.crawlmode.engine.calling.Calling;
import dev.crawlmode.engine.calling.CallingOffer;
import dev.crawlmode.engine.calling.CallingView;
import dev.crawlmode.engine.calling.Gift;
import dev.crawlmode.magic.Magic;
import dev.crawlmode.network.ChooseCallingPayload;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

final class CallingScreen extends Screen {
    private static final int GAP = 6;
    private static final int WIDEST_CARD = 170;
    private static final int CARD_HEIGHT = 196;
    private static final int HEADER = 26;
    private static final int PADDING = 8;
    private static final int LINE = 9;
    private static final int PART_GAP = 4;
    private static final int ICON = 32;
    private static final int GIFT_ICON = 16;
    private static final int BUTTON_HEIGHT = 18;
    private static final int TICKS_BEFORE_A_CLICK_COUNTS = 12;
    private static final int HEADER_BACKGROUND = 0xF0181622;
    private static final int TEXT = 0xFFFFFFFF;
    private static final int QUIET_TEXT = 0xFFB4B4C0;
    private static final int REASON_TEXT = 0xFFFFD04A;
    private static final int STAT_TEXT = 0xFF8CE68C;

    private final List<Button> buttons = new ArrayList<>();
    private int openFor;

    CallingScreen() {
        super(Component.translatable("screen.crawlmode.calling"));
    }

    private static List<CallingOffer> offers() {
        return CallingClient.choosing().map(CallingView.Choosing::offers).orElse(List.of());
    }

    private int cardWidth() {
        return Math.min(WIDEST_CARD, (width - GAP) / Math.max(1, offers().size()) - GAP);
    }

    private int cardLeft(int index) {
        int all = offers().size() * (cardWidth() + GAP) - GAP;
        return (width - all) / 2 + index * (cardWidth() + GAP);
    }

    private int cardTop() {
        return (height - HEADER - CARD_HEIGHT) / 2 + HEADER;
    }

    @Override
    protected void init() {
        buttons.clear();
        List<CallingOffer> offers = offers();
        for (int i = 0; i < offers.size(); i++) {
            String calling = offers.get(i).calling();
            buttons.add(addRenderableWidget(Button.builder(Component.translatable("screen.crawlmode.calling.choose"),
                            button -> ClientPacketDistributor.sendToServer(new ChooseCallingPayload(calling)))
                    .bounds(cardLeft(i) + PADDING, cardTop() + CARD_HEIGHT - PADDING - BUTTON_HEIGHT, cardWidth() - 2 * PADDING,
                            BUTTON_HEIGHT)
                    .build()));
        }
        refreshButtons();
    }

    private void refreshButtons() {
        buttons.forEach(button -> button.active = openFor >= TICKS_BEFORE_A_CLICK_COUNTS);
    }

    @Override
    public void tick() {
        openFor++;
        refreshButtons();
        if (CallingClient.choosing().isEmpty()) {
            minecraft.gui.setScreen(null);
        }
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(graphics, mouseX, mouseY, partialTick);
        int all = offers().size() * (cardWidth() + GAP) - GAP;
        graphics.fill(cardLeft(0), cardTop() - HEADER, cardLeft(0) + all, cardTop() - 2, HEADER_BACKGROUND);
        graphics.centeredText(font, title, width / 2, cardTop() - HEADER + 3, TEXT);
        graphics.centeredText(font, Component.translatable("screen.crawlmode.calling.time", CallingClient.secondsLeft()), width / 2,
                cardTop() - HEADER + 14, REASON_TEXT);
        List<CallingOffer> offers = offers();
        for (int i = 0; i < offers.size(); i++) {
            CallingOffer offer = offers.get(i);
            int left = cardLeft(i);
            Passives.rules().find(offer.calling()).ifPresent(calling -> drawCard(graphics, calling, offer.reason(), left));
        }
    }

    private void drawCard(GuiGraphicsExtractor graphics, Calling calling, String reason, int left) {
        int top = cardTop();
        int cardWidth = cardWidth();
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, CharacterSheetScreen.PANEL, left, top, cardWidth, CARD_HEIGHT);
        graphics.fill(left + 4, top + 4, left + cardWidth - 4, top + 6, ARGB.opaque(calling.colour()));
        int middle = left + cardWidth / 2;
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, CallingClient.icon(calling), middle - ICON / 2, top + 9, ICON, ICON);
        int y = top + 9 + ICON + 3;
        graphics.centeredText(font, calling.name(), middle, y, Mesh.mix(calling.colour(), TEXT, 0.4F));
        y += LINE + PART_GAP;
        y = drawWrapped(graphics, Component.translatable("screen.crawlmode.calling.because", reason), left, y, REASON_TEXT);
        y = drawWrapped(graphics, Component.literal(calling.text()), left, y, TEXT);
        List<Component> stats = new ArrayList<>();
        calling.stats().forEach((stat, change) -> stats.add(Component.translatable("screen.crawlmode.calling.stat", change,
                Component.translatable("stat.crawlmode." + stat.key() + ".name"))));
        drawWrapped(graphics, stats.stream().reduce((one, other) -> Component.empty().append(one).append(", ").append(other))
                .orElse(Component.empty()), left, y, STAT_TEXT);
        drawGift(graphics, calling.gift(), left + PADDING, top + CARD_HEIGHT - PADDING - BUTTON_HEIGHT - GIFT_ICON - 3,
                cardWidth - 2 * PADDING);
    }

    private int drawWrapped(GuiGraphicsExtractor graphics, Component text, int left, int top, int colour) {
        int y = top;
        for (FormattedCharSequence line : font.split(text, cardWidth() - 2 * PADDING)) {
            graphics.text(font, line, left + PADDING, y, colour);
            y += LINE;
        }
        return y + PART_GAP;
    }

    private void drawGift(GuiGraphicsExtractor graphics, Gift gift, int left, int top, int width) {
        switch (gift) {
            case Gift.Spell spell -> {
                graphics.blitSprite(RenderPipelines.GUI_TEXTURED, Identifier.fromNamespaceAndPath(CrawlMode.MOD_ID, "spell/" + spell.id()),
                        left, top, GIFT_ICON, GIFT_ICON);
                Magic.rules().find(spell.id()).ifPresent(known -> graphics.text(font,
                        Component.translatable("screen.crawlmode.calling.gift.spell", known.name()), left + GIFT_ICON + 3, top + 4,
                        QUIET_TEXT));
            }
            case Gift.Items items -> {
                int x = left;
                for (LootItem item : items.items()) {
                    ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(item.id())), item.count());
                    graphics.item(stack, x, top);
                    graphics.itemDecorations(font, stack, x, top);
                    x += GIFT_ICON + 3;
                    if (items.items().size() == 1 && font.width(stack.getHoverName()) <= width - GIFT_ICON - 3) {
                        graphics.text(font, stack.getHoverName(), x, top + 4, QUIET_TEXT);
                    }
                }
            }
        }
    }

    @Override
    public void onClose() {
        CallingClient.putAside();
        super.onClose();
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (CallingClient.KEY.matches(event)) {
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
