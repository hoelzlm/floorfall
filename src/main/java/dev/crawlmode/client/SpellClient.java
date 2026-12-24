package dev.crawlmode.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.crawlmode.CrawlMode;
import dev.crawlmode.client.FloorMapSettings.Corner;
import dev.crawlmode.engine.Clock;
import dev.crawlmode.engine.magic.KnownSpell;
import dev.crawlmode.engine.magic.SpellDef;
import dev.crawlmode.engine.magic.Spellbook;
import dev.crawlmode.magic.Magic;
import dev.crawlmode.network.CastSpellPayload;
import dev.crawlmode.network.CycleSpellsPayload;
import dev.crawlmode.network.SpellbookPayload;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.AttackIndicatorStatus;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;

@EventBusSubscriber(modid = CrawlMode.MOD_ID, value = Dist.CLIENT)
public final class SpellClient {
    private static final KeyMapping CAST_KEY = new KeyMapping("key.crawlmode.cast_spell", InputConstants.KEY_R, FloorMapClient.CATEGORY);
    private static final KeyMapping NEXT_KEY = new KeyMapping("key.crawlmode.next_spell", InputConstants.KEY_V, FloorMapClient.CATEGORY);
    private static final KeyMapping PREVIOUS_KEY =
            new KeyMapping("key.crawlmode.previous_spell", InputConstants.KEY_B, FloorMapClient.CATEGORY);

    private static final int REPEATS_WHILE_HELD_UP_TO = 20;
    private static final int REPEAT_GAP = 3;
    private static final int ROW_SHOWN_FOR = 50;

    private static final int HOTBAR_HALF_WIDTH = 91;
    private static final int GAP = 8;
    private static final int ATTACK_INDICATOR = 20;
    private static final int MARGIN = 4;
    private static final int SLOT = 22;
    private static final int ICON = 16;
    private static final int CELL = 20;
    private static final int COLUMNS = 6;
    private static final int MANY = 12;
    private static final int AROUND_THE_CHOSEN = 7;
    private static final int GRID_BOTTOM = 56;
    private static final int LINE = 11;
    private static final int FRAME = 0xFF101014;
    private static final int BACKGROUND = 0xE0262630;
    private static final int SHADE = 0xC0101018;
    private static final int OUT_OF_REACH = 0x70601010;
    private static final int TEXT = 0xFFFFFFFF;
    private static final int HINT = 0xFFB8B8C4;
    private static final int COST = 0xFF8FC4FF;
    private static final int TOO_DEAR = 0xFFFF5555;
    private static final int PIP_EMPTY = 0xFF4A4A56;

    private static Spellbook book;
    private static int ticks;
    private static int receivedAt;
    private static int rowUntil;
    private static int lastAsked;
    private static boolean held;

    private SpellClient() {}

    @SubscribeEvent
    static void onRegisterKeyMappings(RegisterKeyMappingsEvent event) {
        event.register(CAST_KEY);
        event.register(NEXT_KEY);
        event.register(PREVIOUS_KEY);
    }

    @SubscribeEvent
    static void onRegisterPayloadHandlers(RegisterClientPayloadHandlersEvent event) {
        event.register(SpellbookPayload.TYPE, (payload, context) -> context.enqueueWork(() -> receive(payload)));
    }

    private static void receive(SpellbookPayload payload) {
        Optional<String> selectedBefore = selected().map(KnownSpell::id);
        int knownBefore = known();
        book = payload.book().orElse(null);
        boolean otherChoice = book != null && !selected().map(KnownSpell::id).equals(selectedBefore);
        if ((otherChoice || known() > knownBefore) && known() > 1) {
            rowUntil = ticks + ROW_SHOWN_FOR;
        }
        receivedAt = ticks;
    }

    static List<KnownSpell> spells() {
        return book == null ? List.of() : book.spells();
    }

    static Optional<KnownSpell> selected() {
        return Optional.ofNullable(book).flatMap(Spellbook::selected);
    }

    private static int known() {
        return book == null ? 0 : book.spells().size();
    }

    @SubscribeEvent
    static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        book = null;
        rowUntil = 0;
    }

    @SubscribeEvent
    static void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        ticks++;
        while (NEXT_KEY.consumeClick()) {
            if (canAct(minecraft) && known() > 1 && NEXT_KEY.isDown()) {
                minecraft.gui.setScreen(new SpellWheelScreen(NEXT_KEY));
            } else {
                cycle(minecraft, true);
            }
        }
        while (PREVIOUS_KEY.consumeClick()) {
            cycle(minecraft, false);
        }
        boolean clicked = false;
        while (CAST_KEY.consumeClick()) {
            clicked = !held;
        }
        held = CAST_KEY.isDown();
        if (canAct(minecraft) && (clicked || held && repeats())) {
            lastAsked = ticks;
            ClientPacketDistributor.sendToServer(new CastSpellPayload());
        }
    }

    private static boolean canAct(Minecraft minecraft) {
        return book != null && minecraft.player != null && !minecraft.player.isSpectator()
                && minecraft.gui.screen() == null;
    }

    private static void cycle(Minecraft minecraft, boolean forwards) {
        if (canAct(minecraft)) {
            ClientPacketDistributor.sendToServer(new CycleSpellsPayload(forwards));
        }
    }

    private static boolean repeats() {
        return ticks - lastAsked >= REPEAT_GAP && selected()
                .filter(spell -> spell.cooldown() <= REPEATS_WHILE_HELD_UP_TO && cooldownLeft(spell) == 0 && affordable(spell))
                .isPresent();
    }

    static int cooldownLeft(KnownSpell spell) {
        return Math.max(0, spell.cooldownLeft() - (ticks - receivedAt));
    }

    static boolean affordable(KnownSpell spell) {
        return CharacterSheetClient.sheet().map(sheet -> sheet.mana() >= spell.cost()).orElse(false);
    }

    @SubscribeEvent
    static void onRegisterGuiLayers(RegisterGuiLayersEvent event) {
        HudLayers.above(event, VanillaGuiLayers.HOTBAR, "spells", SpellClient::draw);
    }

    private static void draw(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!canAct(minecraft)) {
            return;
        }
        Spellbook shown = book;
        int aboveMap = FloorMapClient.mapIn(Corner.BOTTOM_RIGHT, graphics.guiWidth(), graphics.guiHeight())
                .map(map -> graphics.guiHeight() - map.top()).orElse(0);
        boolean sheetOnTheRight = FloorMapClient.mapIn(Corner.BOTTOM_LEFT, graphics.guiWidth(), graphics.guiHeight()).isPresent();
        shown.selected().ifPresent(spell -> {
            int indicator = minecraft.options.attackIndicator().get() == AttackIndicatorStatus.HOTBAR ? ATTACK_INDICATOR : 0;
            int besideHotbar = graphics.guiWidth() / 2 + HOTBAR_HALF_WIDTH + GAP + indicator;
            int left = aboveMap > 0 ? graphics.guiWidth() - MARGIN - SLOT : besideHotbar;
            int bottom = graphics.guiHeight() - (aboveMap > 0 ? aboveMap + MARGIN : 0);
            drawSelected(graphics, minecraft.font, spell, left, bottom - SLOT);
            if (aboveMap == 0) {
                int right = sheetOnTheRight ? graphics.guiWidth() - CharacterSheetClient.TAKEN_WIDTH
                        : AudienceClient.leftEdgeAtTheBottom(minecraft.font, graphics.guiWidth(), graphics.guiHeight()) - MARGIN;
                drawLabel(graphics, minecraft.font, spell, left + SLOT + 3, right, bottom - SLOT);
            }
        });
        if (ticks < rowUntil) {
            drawAll(graphics, minecraft.font, shown, graphics.guiHeight() - Math.max(GRID_BOTTOM, aboveMap + SLOT + 4 * MARGIN));
        }
    }

    static SpellDef definition(KnownSpell spell) {
        return Magic.rules().find(spell.id()).orElseThrow();
    }

    static int textColour(KnownSpell spell) {
        return Mesh.mix(definition(spell).colour(), TEXT, 0.4F);
    }

    private static int colourOf(KnownSpell spell) {
        return ARGB.opaque(definition(spell).colour());
    }

    private static void drawIcon(GuiGraphicsExtractor graphics, KnownSpell spell, int left, int top) {
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED,
                Identifier.fromNamespaceAndPath(CrawlMode.MOD_ID, "spell/" + spell.id()), left, top, ICON, ICON);
        int waiting = cooldownLeft(spell);
        if (waiting > 0) {
            int shaded = Math.clamp((int) Math.ceil((double) ICON * waiting / Math.max(1, spell.cooldown())), 1, ICON);
            graphics.fill(left, top + ICON - shaded, left + ICON, top + ICON, SHADE);
        }
    }

    static void drawCell(GuiGraphicsExtractor graphics, KnownSpell spell, int middleX, int middleY, boolean current, boolean pointedAt) {
        int half = pointedAt ? SLOT / 2 + 1 : CELL / 2;
        int left = middleX - half;
        int top = middleY - half;
        graphics.fill(left, top, left + 2 * half, top + 2 * half, pointedAt ? TEXT : current ? colourOf(spell) : FRAME);
        graphics.fill(left + 1, top + 1, left + 2 * half - 1, top + 2 * half - 1, pointedAt ? Mesh.mix(definition(spell).colour(), FRAME, 0.6F) : BACKGROUND);
        drawIcon(graphics, spell, middleX - ICON / 2, middleY - ICON / 2);
        if (!affordable(spell)) {
            graphics.fill(left + 1, top + 1, left + 2 * half - 1, top + 2 * half - 1, OUT_OF_REACH);
        }
    }

    private static void drawSelected(GuiGraphicsExtractor graphics, Font font, KnownSpell spell, int left, int top) {
        graphics.fill(left, top, left + SLOT, top + SLOT, FRAME);
        graphics.fill(left + 1, top + 1, left + SLOT - 1, top + SLOT - 1, colourOf(spell));
        graphics.fill(left + 2, top + 2, left + SLOT - 2, top + SLOT - 2, BACKGROUND);
        drawIcon(graphics, spell, left + 3, top + 3);
        int waiting = cooldownLeft(spell);
        if (waiting >= Clock.TICKS_PER_SECOND) {
            graphics.centeredText(font, String.valueOf(waiting / Clock.TICKS_PER_SECOND + 1), left + SLOT / 2, top + 7, TEXT);
        } else {
            String cost = String.valueOf(spell.cost());
            graphics.text(font, cost, left + SLOT - 1 - font.width(cost), top + SLOT - 9, affordable(spell) ? COST : TOO_DEAR);
        }
        int maxRank = Magic.rules().maxRank();
        int pip = SLOT / maxRank;
        int pipsLeft = left + (SLOT - pip * maxRank + 1) / 2;
        for (int rank = 1; rank <= maxRank; rank++) {
            int pipLeft = pipsLeft + (rank - 1) * pip;
            graphics.fill(pipLeft, top - 5, pipLeft + pip, top - 1, FRAME);
            graphics.fill(pipLeft + 1, top - 4, pipLeft + pip - 1, top - 2, rank <= spell.rank() ? colourOf(spell) : PIP_EMPTY);
        }
    }

    private static void drawLabel(GuiGraphicsExtractor graphics, Font font, KnownSpell spell, int left, int right, int top) {
        List<Component> lines = List.of(Component.literal(definition(spell).name()).withColor(textColour(spell)),
                Component.translatable("hud.crawlmode.cast", CAST_KEY.getTranslatedKeyMessage()));
        int y = top + 1;
        for (Component line : lines) {
            if (left + font.width(line) <= right) {
                graphics.text(font, line, left, y, HINT);
            }
            y += LINE;
        }
    }

    private static void drawAll(GuiGraphicsExtractor graphics, Font font, Spellbook shown, int bottom) {
        int known = shown.spells().size();
        boolean many = known > MANY;
        int columns = many ? AROUND_THE_CHOSEN : Math.min(COLUMNS, known);
        int cells = many ? AROUND_THE_CHOSEN : known;
        int first = many ? shown.selectedIndex() - AROUND_THE_CHOSEN / 2 : 0;
        int left = graphics.guiWidth() - MARGIN - columns * CELL;
        int top = bottom - (cells + columns - 1) / columns * CELL;
        for (int cell = 0; cell < cells; cell++) {
            int i = Math.floorMod(first + cell, known);
            KnownSpell spell = shown.spells().get(i);
            int x = left + cell % columns * CELL;
            int y = top + cell / columns * CELL;
            graphics.fill(x, y, x + CELL - 1, y + CELL - 1, i == shown.selectedIndex() ? colourOf(spell) : FRAME);
            graphics.fill(x + 1, y + 1, x + CELL - 2, y + CELL - 2, BACKGROUND);
            drawIcon(graphics, spell, x + 1, y + 1);
        }
        KnownSpell selected = shown.spells().get(shown.selectedIndex());
        Component name = Component.literal(definition(selected).name());
        graphics.text(font, name, graphics.guiWidth() - MARGIN - font.width(name), top - LINE, textColour(selected));
    }
}
