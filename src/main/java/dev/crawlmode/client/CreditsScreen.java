package dev.crawlmode.client;

import dev.crawlmode.CrawlMode;
import dev.crawlmode.engine.audience.AudienceView;
import dev.crawlmode.engine.feat.Credits;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;

final class CreditsScreen extends Screen {
    private static final Identifier CURTAIN = Identifier.fromNamespaceAndPath(CrawlMode.MOD_ID, "textures/gui/curtain.png");
    private static final int BREADTH = 16;
    private static final int LENGTH = 64;
    private static final int OPENS_FOR = 30;
    private static final int LINE_EVERY = 14;
    private static final int LINE = 13;
    private static final int TITLE_SCALE = 2;
    private static final int HEAD = 46;
    private static final int GAP = 6;
    private static final int BUTTON_WIDTH = 110;
    private static final int BUTTON_HEIGHT = 20;
    private static final float SIDE = 0.16F;
    private static final int STAGE = 0xE0100A18;
    private static final int LIGHT = 0x14FFF0C0;
    private static final int GOLD = 0xFFFFD76A;
    private static final int TEXT = 0xFFFFFFFF;
    private static final int QUIET_TEXT = 0xFFCFC4D8;

    private record Row(Component label, String value) {}

    private final Credits credits;
    private final List<Row> rows;
    private int openFor;
    private Button bow;

    CreditsScreen(Credits credits) {
        super(Component.translatable("screen.crawlmode.credits.title"));
        this.credits = credits;
        this.rows = rows(credits);
    }

    private static List<Row> rows(Credits credits) {
        List<Row> rows = new ArrayList<>();
        credits.calling().ifPresent(calling -> rows.add(row("calling", calling)));
        rows.add(row("level", Integer.toString(credits.level())));
        rows.add(row("kills", AudienceView.count(credits.kills())));
        rows.add(row("bosses", Long.toString(credits.bosses())));
        rows.add(row("weapons", Long.toString(credits.weapons())));
        rows.add(row("viewers", AudienceView.count(credits.mostViewers())));
        rows.add(row("crates", Long.toString(credits.crates())));
        rows.add(row("coins", AudienceView.count(credits.coinsSpent())));
        return List.copyOf(rows);
    }

    private static Row row(String key, String value) {
        return new Row(Component.translatable("screen.crawlmode.credits." + key), value);
    }

    private Component standing() {
        if (credits.endsTheSeason()) {
            return Component.translatable(credits.place() == 1 ? "screen.crawlmode.credits.only" : "screen.crawlmode.credits.last", credits.place());
        }
        return Component.translatable("screen.crawlmode.credits.place", credits.place(), credits.stillInside());
    }

    private int top() {
        return Math.max(8, (height - HEAD - rows.size() * LINE - 3 * GAP - LINE - BUTTON_HEIGHT) / 2);
    }

    private int shown() {
        return Mth.clamp((openFor - OPENS_FOR) / LINE_EVERY, 0, rows.size() + 1);
    }

    private int below() {
        return top() + HEAD + rows.size() * LINE + GAP;
    }

    @Override
    protected void init() {
        bow = addRenderableWidget(Button.builder(Component.translatable("screen.crawlmode.credits.bow"), button -> onClose())
                .bounds((width - BUTTON_WIDTH) / 2, below() + LINE + GAP, BUTTON_WIDTH, BUTTON_HEIGHT).build());
        bow.visible = shown() > rows.size();
    }

    @Override
    public void tick() {
        int before = shown();
        openFor++;
        if (openFor == 1) {
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1));
        }
        if (shown() > before && shown() <= rows.size()) {
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_BELL.value(), 0.8F + 0.08F * shown()));
        }
        bow.visible = shown() > rows.size();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(0, 0, width, height, STAGE);
        int middle = width / 2;
        for (int row = 0; row < height; row += 2) {
            int half = 24 + row * width / (3 * height);
            graphics.fill(middle - half, row, middle + half, row + 2, LIGHT);
        }
        drawCurtains(graphics, partialTick);
        drawTitle(graphics, middle);
        for (int i = 0; i < Math.min(shown(), rows.size()); i++) {
            int y = top() + HEAD + i * LINE;
            Component label = rows.get(i).label();
            graphics.text(font, label, middle - GAP - font.width(label), y, QUIET_TEXT);
            graphics.text(font, rows.get(i).value(), middle + GAP, y, GOLD);
        }
        if (shown() > rows.size()) {
            graphics.centeredText(font, Component.translatable("screen.crawlmode.credits.thanks"), middle, below(), TEXT);
        }
    }

    private void drawTitle(GuiGraphicsExtractor graphics, int middle) {
        graphics.pose().pushMatrix();
        graphics.pose().scale(TITLE_SCALE, TITLE_SCALE);
        graphics.centeredText(font, title, middle / TITLE_SCALE, top() / TITLE_SCALE, GOLD);
        graphics.pose().popMatrix();
        graphics.centeredText(font, standing(), middle, top() + 24, TEXT);
    }

    private void drawCurtains(GuiGraphicsExtractor graphics, float partialTick) {
        float open = Mth.clamp((openFor + partialTick) / OPENS_FOR, 0, 1);
        float eased = 1 - (1 - open) * (1 - open);
        int covers = Math.round(Mth.lerp(eased, 0.5F, SIDE) * width);
        for (int x = 0; x < covers; x += BREADTH) {
            int breadth = Math.min(BREADTH, covers - x);
            hang(graphics, x, breadth);
            hang(graphics, width - x - breadth, breadth);
        }
    }

    private void hang(GuiGraphicsExtractor graphics, int left, int breadth) {
        graphics.blit(RenderPipelines.GUI_TEXTURED, CURTAIN, left, 0, 0, 0, breadth, height, BREADTH, LENGTH, BREADTH, LENGTH);
    }
}
