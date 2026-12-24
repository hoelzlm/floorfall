package dev.crawlmode.client;

import dev.crawlmode.CrawlMode;
import dev.crawlmode.calling.Passives;
import dev.crawlmode.engine.LootItem;
import dev.crawlmode.engine.calling.Calling;
import dev.crawlmode.engine.calling.CallingView;
import dev.crawlmode.engine.calling.Gift;
import dev.crawlmode.engine.calling.Improvement;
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

    private final List<Card> cards;

    private sealed interface Card {
        String id();

        Calling calling();

        record Offer(Calling calling, String reason) implements Card {
            @Override
            public String id() {
                return calling.id();
            }
        }

        record Growth(Calling calling, Improvement improvement) implements Card {
            @Override
            public String id() {
                return improvement.id();
            }
        }
    }

    CallingScreen() {
        super(Component.translatable(CallingClient.view() instanceof CallingView.Growing
                ? "screen.crawlmode.calling.grow" : "screen.crawlmode.calling"));
        cards = cards(CallingClient.view());
    }

    private static List<Card> cards(CallingView view) {
        return switch (view) {
            case CallingView.Choosing choosing -> choosing.offers().stream().flatMap(offer -> Passives.rules().find(offer.calling())
                    .<Card>map(calling -> new Card.Offer(calling, offer.reason())).stream()).toList();
            case CallingView.Growing ignored -> CallingClient.calling().stream().flatMap(calling -> calling.improvements().stream()
                    .<Card>map(improvement -> new Card.Growth(calling, improvement))).toList();
            case CallingView.None ignored -> List.of();
            case CallingView.Called ignored -> List.of();
            case CallingView.Grown ignored -> List.of();
        };
    }

    private int cardWidth() {
        return Math.min(WIDEST_CARD, (width - GAP) / Math.max(1, cards.size()) - GAP);
    }

    private int cardLeft(int index) {
        int all = cards.size() * (cardWidth() + GAP) - GAP;
        return (width - all) / 2 + index * (cardWidth() + GAP);
    }

    private int cardTop() {
        return (height - HEADER - CARD_HEIGHT) / 2 + HEADER;
    }

    @Override
    protected void init() {
        buttons.clear();
        for (int i = 0; i < cards.size(); i++) {
            String id = cards.get(i).id();
            buttons.add(addRenderableWidget(Button.builder(Component.translatable("screen.crawlmode.calling.choose"),
                            button -> ClientPacketDistributor.sendToServer(new ChooseCallingPayload(id)))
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
        if (!cards.equals(cards(CallingClient.view()))) {
            minecraft.gui.setScreen(null);
        }
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(graphics, mouseX, mouseY, partialTick);
        int all = cards.size() * (cardWidth() + GAP) - GAP;
        graphics.fill(cardLeft(0), cardTop() - HEADER, cardLeft(0) + all, cardTop() - 2, HEADER_BACKGROUND);
        graphics.centeredText(font, title, width / 2, cardTop() - HEADER + 3, TEXT);
        graphics.centeredText(font, Component.translatable("screen.crawlmode.calling.time", CallingClient.secondsLeft()), width / 2,
                cardTop() - HEADER + 14, REASON_TEXT);
        for (int i = 0; i < cards.size(); i++) {
            int y = drawHead(graphics, cards.get(i), cardLeft(i));
            switch (cards.get(i)) {
                case Card.Offer offer -> drawOffer(graphics, offer.calling(), offer.reason(), cardLeft(i), y);
                case Card.Growth growth -> {
                    int below = drawWrapped(graphics, Component.literal(growth.improvement().text()), cardLeft(i), y, TEXT);
                    drawWrapped(graphics, Component.translatable("screen.crawlmode.calling.until_now", growth.calling().text()),
                            cardLeft(i), below, QUIET_TEXT);
                }
            }
        }
    }

    private int drawHead(GuiGraphicsExtractor graphics, Card card, int left) {
        Calling calling = card.calling();
        int top = cardTop();
        int cardWidth = cardWidth();
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, CharacterSheetScreen.PANEL, left, top, cardWidth, CARD_HEIGHT);
        graphics.fill(left + 4, top + 4, left + cardWidth - 4, top + 6, ARGB.opaque(calling.colour()));
        int middle = left + cardWidth / 2;
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, CallingClient.icon(calling), middle - ICON / 2, top + 9, ICON, ICON);
        int y = top + 9 + ICON + 3;
        String name = switch (card) {
            case Card.Offer ignored -> calling.name();
            case Card.Growth growth -> growth.improvement().name();
        };
        for (FormattedCharSequence line : font.split(Component.literal(name), cardWidth - 2 * PADDING)) {
            graphics.centeredText(font, line, middle, y, Mesh.mix(calling.colour(), TEXT, 0.4F));
            y += LINE;
        }
        return y + PART_GAP;
    }

    private void drawOffer(GuiGraphicsExtractor graphics, Calling calling, String reason, int left, int from) {
        int top = cardTop();
        int cardWidth = cardWidth();
        int y = drawWrapped(graphics, Component.translatable("screen.crawlmode.calling.because", reason), left, from, REASON_TEXT);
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
