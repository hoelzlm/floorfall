package dev.crawlmode.client;

import dev.crawlmode.CrawlMode;
import dev.crawlmode.engine.progression.Bonus;
import dev.crawlmode.engine.progression.CharacterSheet;
import dev.crawlmode.engine.progression.Stat;
import dev.crawlmode.network.SpendStatPointsPayload;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.Duration;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

final class CharacterSheetScreen extends Screen {
    private static final Identifier PANEL = sprite("panel");
    private static final Identifier ROW = sprite("row");
    private static final int PANEL_WIDTH = 236;
    private static final int PANEL_HEIGHT = 200;
    private static final int PADDING = 10;
    private static final int GAP = 8;
    private static final int BAR_WIDTH = (PANEL_WIDTH - 2 * PADDING - GAP) / 2;
    private static final int BAR_HEIGHT = 6;
    private static final int TITLE_TOP = 9;
    private static final int LABEL_TOP = 23;
    private static final int BAR_TOP = 33;
    private static final int POINTS_TOP = 45;
    private static final int ROWS_TOP = 57;
    private static final int ROW_STEP = 27;
    private static final int ROW_HEIGHT = 25;
    private static final int ICON_SIZE = 16;
    private static final int BUTTON_SIZE = 17;
    private static final int MANY_POINTS = 5;
    private static final Duration TOOLTIP_DELAY = Duration.ofMillis(700);
    private static final int TEXT = 0xFFFFFFFF;
    private static final int QUIET_TEXT = 0xFFB4B4C0;
    private static final int POINTS_TEXT = 0xFFFFD04A;
    private static final DecimalFormat NUMBER = new DecimalFormat("0.#", DecimalFormatSymbols.getInstance(Locale.ROOT));

    private final Map<Stat, Button> buttons = new EnumMap<>(Stat.class);

    CharacterSheetScreen() {
        super(Component.translatable("screen.crawlmode.character_sheet"));
    }

    private static Identifier sprite(String name) {
        return Identifier.fromNamespaceAndPath(CrawlMode.MOD_ID, "character_sheet/" + name);
    }

    private int left() {
        return (width - PANEL_WIDTH) / 2;
    }

    private int top() {
        return (height - PANEL_HEIGHT) / 2;
    }

    private int rowTop(Stat stat) {
        return top() + ROWS_TOP + stat.ordinal() * ROW_STEP;
    }

    @Override
    protected void init() {
        for (Stat stat : Stat.values()) {
            Button raise = addRenderableWidget(Button.builder(Component.literal("+"), button -> spend(stat))
                    .bounds(left() + PANEL_WIDTH - PADDING - BUTTON_SIZE - 4, rowTop(stat) + 4, BUTTON_SIZE, BUTTON_SIZE)
                    .tooltip(Tooltip.create(Component.translatable(key(stat, "tooltip"))))
                    .build());
            raise.setTooltipDelay(TOOLTIP_DELAY);
            buttons.put(stat, raise);
        }
        refreshButtons();
    }

    private static String key(Stat stat, String part) {
        return "stat.crawlmode." + stat.key() + "." + part;
    }

    private void spend(Stat stat) {
        CharacterSheetClient.sheet().ifPresent(sheet -> {
            int points = Math.min(sheet.spendableOn(stat), minecraft.hasShiftDown() ? MANY_POINTS : 1);
            ClientPacketDistributor.sendToServer(new SpendStatPointsPayload(stat.key(), points));
        });
    }

    private void refreshButtons() {
        CharacterSheetClient.sheet().ifPresent(sheet ->
                buttons.forEach((stat, button) -> button.active = sheet.spendableOn(stat) > 0));
    }

    @Override
    public void tick() {
        if (CharacterSheetClient.sheet().isEmpty()) {
            onClose();
            return;
        }
        refreshButtons();
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(graphics, mouseX, mouseY, partialTick);
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, PANEL, left(), top(), PANEL_WIDTH, PANEL_HEIGHT);
        CharacterSheetClient.sheet().ifPresent(sheet -> drawSheet(graphics, sheet));
    }

    private void drawSheet(GuiGraphicsExtractor graphics, CharacterSheet sheet) {
        int left = left() + PADDING;
        int right = left() + PANEL_WIDTH - PADDING;
        int top = top();
        graphics.text(font, title, left, top + TITLE_TOP, TEXT);
        rightText(graphics, Component.translatable("hud.crawlmode.level", sheet.level()), right, top + TITLE_TOP, TEXT);

        Component experience = sheet.atMaxLevel()
                ? Component.translatable("screen.crawlmode.character_sheet.highest_level")
                : Component.translatable("screen.crawlmode.character_sheet.experience", sheet.experience(),
                        sheet.experienceForNextLevel());
        graphics.text(font, experience, left, top + LABEL_TOP, QUIET_TEXT);
        CharacterSheetClient.drawExperience(graphics, sheet, left, top + BAR_TOP, BAR_WIDTH, BAR_HEIGHT);
        int manaLeft = left + BAR_WIDTH + GAP;
        graphics.text(font, Component.translatable("screen.crawlmode.character_sheet.mana", sheet.mana(), sheet.maxMana()),
                manaLeft, top + LABEL_TOP, QUIET_TEXT);
        CharacterSheetClient.drawMana(graphics, sheet, manaLeft, top + BAR_TOP, BAR_WIDTH, BAR_HEIGHT);

        boolean anyPoints = sheet.unspentPoints() > 0;
        graphics.text(font, anyPoints
                ? Component.translatable("screen.crawlmode.character_sheet.points", sheet.unspentPoints())
                : Component.translatable("screen.crawlmode.character_sheet.no_points"),
                left, top + POINTS_TOP, anyPoints ? POINTS_TEXT : QUIET_TEXT);
        for (Stat stat : Stat.values()) {
            drawStat(graphics, sheet, stat, left, right);
        }
    }

    private void drawStat(GuiGraphicsExtractor graphics, CharacterSheet sheet, Stat stat, int left, int right) {
        int top = rowTop(stat);
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, ROW, left, top, right - left, ROW_HEIGHT);
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, sprite(stat.key()), left + 4, top + 4, ICON_SIZE, ICON_SIZE);
        int textLeft = left + ICON_SIZE + 9;
        graphics.text(font, Component.translatable(key(stat, "name")), textLeft, top + 4, TEXT);
        graphics.text(font, effect(sheet, stat), textLeft, top + 14, QUIET_TEXT);
        rightText(graphics, Component.literal(String.valueOf(sheet.stat(stat))), right - BUTTON_SIZE - 9, top + 4, TEXT);
    }

    private static Component effect(CharacterSheet sheet, Stat stat) {
        String key = key(stat, "effect");
        return switch (stat) {
            case MIGHT -> Component.translatable(key, amount(sheet, Bonus.MELEE_DAMAGE));
            case AGILITY -> Component.translatable(key, percent(sheet, Bonus.MOVEMENT_SPEED), percent(sheet, Bonus.ATTACK_SPEED));
            case VIGOR -> Component.translatable(key, amount(sheet, Bonus.MAX_HEALTH));
            case WITS -> Component.translatable(key, amount(sheet, Bonus.MAX_MANA), percent(sheet, Bonus.SPELL_POWER));
            case PRESENCE -> Component.translatable(key, percent(sheet, Bonus.AUDIENCE_GROWTH), percent(sheet, Bonus.PRICE_DISCOUNT));
        };
    }

    private static String amount(CharacterSheet sheet, Bonus bonus) {
        return NUMBER.format(sheet.bonus(bonus));
    }

    private static String percent(CharacterSheet sheet, Bonus bonus) {
        return NUMBER.format(sheet.bonus(bonus) * 100);
    }

    private void rightText(GuiGraphicsExtractor graphics, Component text, int right, int top, int colour) {
        graphics.text(font, text, right - font.width(text), top, colour);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (CharacterSheetClient.OPEN_KEY.matches(event)) {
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
