package dev.crawlmode.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.crawlmode.engine.Clock;
import dev.crawlmode.engine.magic.KnownSpell;
import dev.crawlmode.engine.magic.SpellDef;
import dev.crawlmode.network.CastSpellPayload;
import dev.crawlmode.network.ChooseSpellPayload;
import dev.crawlmode.network.CycleSpellsPayload;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Options;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.KeyboardInput;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.Vec2;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

final class SpellWheelScreen extends Screen {
    private static final int INNER = 34;
    private static final int RING_GAP = 27;
    private static final int ONE_RING = 6;
    private static final int TWO_RINGS = 18;
    private static final int LINE = 10;
    private static final int TEXT_LINES = 4;
    private static final int WIDEST_TEXT = 320;
    private static final int A_TAP = 6;
    private static final int SHOWN_AFTER = 2;
    private static final double MOVED = 5;
    private static final int TEXT = 0xFFFFFFFF;
    private static final int QUIET_TEXT = 0xFFC8C8D4;
    private static final int HINT = 0xFFFFD04A;
    private static final int TOO_DEAR = 0xFFFF7070;
    private static final int TEXT_BACKGROUND = 0xC0101018;

    private record Place(KnownSpell spell, int x, int y) {
        private double distanceTo(double mouseX, double mouseY) {
            return Math.hypot(mouseX - x, mouseY - y);
        }
    }

    private static final class WalkingOn extends KeyboardInput {
        private final Options options;

        private WalkingOn(Options options) {
            super(options);
            this.options = options;
        }

        @Override
        public void tick() {
            super.tick();
            keyPresses = new Input(held(options.keyUp), held(options.keyDown), held(options.keyLeft), held(options.keyRight),
                    held(options.keyJump), held(options.keyShift), held(options.keySprint));
            moveVector = new Vec2(impulse(keyPresses.left(), keyPresses.right()), impulse(keyPresses.forward(), keyPresses.backward()))
                    .normalized();
        }

        private static float impulse(boolean one, boolean other) {
            return one == other ? 0 : one ? 1 : -1;
        }
    }

    private final KeyMapping key;
    private ClientInput usual;
    private int openFor;
    private double startX = Double.NaN;
    private double startY;
    private boolean moved;

    SpellWheelScreen(KeyMapping key) {
        super(Component.translatable("screen.crawlmode.spell_wheel"));
        this.key = key;
    }

    private static boolean isAKey(KeyMapping mapping) {
        return mapping.getKey().getType() == InputConstants.Type.KEYBOARD;
    }

    private static boolean held(KeyMapping mapping) {
        return isAKey(mapping) && !mapping.isUnbound() && InputConstants.isKeyDown(mapping.getKey().getValue());
    }

    @Override
    protected void init() {
        if (usual == null && minecraft.player != null) {
            usual = minecraft.player.input;
            minecraft.player.input = new WalkingOn(minecraft.options);
        }
    }

    @Override
    public void removed() {
        if (minecraft.player != null && usual != null) {
            minecraft.player.input = usual;
        }
        super.removed();
    }

    @Override
    public void tick() {
        openFor++;
        if (SpellClient.spells().isEmpty() || minecraft.player == null || !minecraft.player.isAlive()) {
            minecraft.gui.setScreen(null);
        } else if (isAKey(key) && !held(key)) {
            letGo();
        }
    }

    @Override
    public boolean keyReleased(KeyEvent event) {
        if (key.matches(event)) {
            letGo();
            return true;
        }
        return super.keyReleased(event);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (key.matchesMouse(event)) {
            letGo();
            return true;
        }
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() != InputConstants.MOUSE_BUTTON_LEFT) {
            return super.mouseClicked(event, doubleClick);
        }
        watch(event.x(), event.y());
        chosen(event.x(), event.y()).ifPresent(place -> {
            choose(place.spell());
            ClientPacketDistributor.sendToServer(new CastSpellPayload());
            minecraft.gui.setScreen(null);
        });
        return true;
    }

    private void letGo() {
        if (minecraft.gui.screen() != this) {
            return;
        }
        double mouseX = minecraft.mouseHandler.getScaledXPos(minecraft.getWindow());
        double mouseY = minecraft.mouseHandler.getScaledYPos(minecraft.getWindow());
        watch(mouseX, mouseY);
        if (moved) {
            chosen(mouseX, mouseY).ifPresent(place -> choose(place.spell()));
        } else if (openFor <= A_TAP) {
            ClientPacketDistributor.sendToServer(new CycleSpellsPayload(true));
        }
        minecraft.gui.setScreen(null);
    }

    private static void choose(KnownSpell spell) {
        ClientPacketDistributor.sendToServer(new ChooseSpellPayload(spell.id()));
    }

    private void watch(double mouseX, double mouseY) {
        if (Double.isNaN(startX)) {
            startX = mouseX;
            startY = mouseY;
        }
        moved |= Math.hypot(mouseX - startX, mouseY - startY) > MOVED;
    }

    private Optional<Place> chosen(double mouseX, double mouseY) {
        return moved ? places().stream().min(Comparator.comparingDouble(place -> place.distanceTo(mouseX, mouseY))) : Optional.empty();
    }

    private List<Place> places() {
        List<KnownSpell> spells = SpellClient.spells();
        List<Integer> rings = rings(spells.size());
        List<Place> places = new ArrayList<>();
        for (int ring = 0; ring < rings.size(); ring++) {
            int count = rings.get(ring);
            int radius = INNER + ring * RING_GAP;
            for (int i = 0; i < count; i++) {
                double angle = 2 * Math.PI * i / count - Math.PI / 2;
                places.add(new Place(spells.get(places.size()), width / 2 + (int) Math.round(radius * Math.cos(angle)),
                        middle() + (int) Math.round(radius * Math.sin(angle))));
            }
        }
        return places;
    }

    static List<Integer> rings(int spells) {
        if (spells <= ONE_RING) {
            return List.of(spells);
        }
        if (spells <= TWO_RINGS) {
            return List.of(spells / 3, spells - spells / 3);
        }
        return List.of(spells / 6, spells / 3, spells - spells / 6 - spells / 3);
    }

    private int middle() {
        return (height - TEXT_LINES * LINE) / 2;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        watch(mouseX, mouseY);
        if (openFor < SHOWN_AFTER) {
            return;
        }
        super.extractBackground(graphics, mouseX, mouseY, partialTick);
        Optional<Place> chosen = chosen(mouseX, mouseY);
        String current = SpellClient.selected().map(KnownSpell::id).orElse("");
        for (Place place : places()) {
            SpellClient.drawCell(graphics, place.spell(), place.x(), place.y(), place.spell().id().equals(current),
                    chosen.filter(place::equals).isPresent());
        }
        chosen.map(Place::spell).or(SpellClient::selected).ifPresent(spell -> describe(graphics, spell));
    }

    private void describe(GuiGraphicsExtractor graphics, KnownSpell spell) {
        SpellDef definition = SpellClient.definition(spell);
        int waiting = SpellClient.cooldownLeft(spell);
        Component name = Component.literal(definition.name()).withColor(SpellClient.textColour(spell)).append(Component.literal("  "))
                .append(Component.translatable("screen.crawlmode.spell_wheel.price", spell.rank(), spell.cost(),
                        (waiting > 0 ? waiting : spell.cooldown()) / Clock.TICKS_PER_SECOND)
                        .withColor(SpellClient.affordable(spell) ? QUIET_TEXT : TOO_DEAR));
        List<FormattedCharSequence> lines = new ArrayList<>();
        lines.add(name.getVisualOrderText());
        lines.addAll(font.split(Component.literal(definition.text()), Math.min(WIDEST_TEXT, width - 2 * LINE)));
        lines.add(Component.translatable("screen.crawlmode.spell_wheel.choose", key.getTranslatedKeyMessage()).withColor(HINT)
                .getVisualOrderText());
        int top = height - lines.size() * LINE - 1;
        int half = lines.stream().mapToInt(font::width).max().orElse(0) / 2 + 4;
        graphics.fill(width / 2 - half, top - 2, width / 2 + half, height, TEXT_BACKGROUND);
        for (FormattedCharSequence line : lines) {
            graphics.centeredText(font, line, width / 2, top, TEXT);
            top += LINE;
        }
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
