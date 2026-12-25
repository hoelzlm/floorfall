package dev.crawlmode.client;

import dev.crawlmode.engine.audience.AudienceView;
import dev.crawlmode.engine.party.PartyBoard;
import dev.crawlmode.engine.party.PartyView;
import dev.crawlmode.engine.ranking.Rank;
import dev.crawlmode.engine.ranking.Ranks;
import dev.crawlmode.network.PartyBoardWantedPayload;
import dev.crawlmode.network.PartyOrderPayload;
import dev.crawlmode.network.PartyOrderPayload.Action;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

final class PartyScreen extends Screen {
    private static final int PANEL_WIDTH = 300;
    private static final int PANEL_HEIGHT = 232;
    private static final int PADDING = 10;
    private static final int TITLE_TOP = 9;
    private static final int LIST_TOP = 22;
    private static final int ROW = 14;
    private static final int ROWS = 9;
    private static final int INPUT_TOP = 153;
    private static final int BUTTONS_TOP = 172;
    private static final int HOST_TOP = 194;
    private static final int HOST_LINES = 3;
    private static final int BUTTON = 16;
    private static final int ASK_EVERY_TICKS = 10;
    private static final int TEXT = 0xFFFFFFFF;
    private static final int QUIET = 0xFFB4B4C0;
    private static final int GOLD = 0xFFFFD04A;
    private static final int FALLEN = 0xFFE05050;
    private static final int READY = 0xFF77DD77;

    private record Choice(Component label, Action action, String name, int width) {}

    private record Line(Component text, Component state, int colour, int indent, boolean banded, List<Choice> choices) {}

    private PartyBoard built;
    private List<Line> lines = List.of();
    private EditBox input;
    private int scrolled;
    private int age;
    private boolean typing;
    private boolean ranking;
    private Ranks ranked = Ranks.NONE;

    PartyScreen() {
        super(Component.translatable("screen.crawlmode.party"));
    }

    private int left() {
        return (width - PANEL_WIDTH) / 2;
    }

    private int top() {
        return (height - PANEL_HEIGHT) / 2;
    }

    @Override
    protected void rebuildWidgets() {
        typing = input != null && getFocused() == input;
        super.rebuildWidgets();
    }

    @Override
    protected void init() {
        String typed = input == null ? "" : input.getValue();
        built = PartyClient.board().orElse(null);
        ranked = PartyClient.ranks();
        lines = built == null ? List.of() : ranking ? lines(ranked) : lines(built);
        scrolled = Math.clamp(scrolled, 0, Math.max(0, lines.size() - ROWS));
        if (built == null) {
            ClientPacketDistributor.sendToServer(new PartyBoardWantedPayload());
        }
        input = new EditBox(font, left() + PADDING, top() + INPUT_TOP, 164, BUTTON,
                Component.translatable("screen.crawlmode.party.input"));
        input.setMaxLength(PartyOrderPayload.MAX_TEXT);
        input.setHint(Component.translatable("screen.crawlmode.party.input"));
        input.setValue(typed);
        addRenderableWidget(input);
        if (typing) {
            setFocused(input);
        }
        if (built == null) {
            return;
        }
        for (int i = 0; i < ROWS && scrolled + i < lines.size(); i++) {
            int x = left() + PANEL_WIDTH - PADDING - 2;
            for (Choice choice : lines.get(scrolled + i).choices().reversed()) {
                x -= choice.width();
                addRenderableWidget(Button.builder(choice.label(), button -> PartyClient.order(choice.action(), choice.name()))
                        .bounds(x, top() + LIST_TOP + i * ROW, choice.width(), ROW - 1).build());
                x -= 2;
            }
        }
        addControls(built);
        control(ranking ? "parties" : "ranking", left() + PADDING + 64, TITLE_TOP - 4, 64, () -> {
            ranking = !ranking;
            scrolled = 0;
            rebuildWidgets();
        });
    }

    private static List<Line> lines(Ranks ranks) {
        List<Line> lines = new ArrayList<>();
        addRanks(lines, "rank_parties", ranks.parties());
        addRanks(lines, "rank_crawlers", ranks.crawlers());
        return lines;
    }

    private static void addRanks(List<Line> lines, String heading, List<Rank> ranks) {
        lines.add(new Line(Component.translatable("screen.crawlmode.party." + heading), Component.empty(), QUIET, 0, true,
                List.of()));
        for (Rank rank : ranks) {
            lines.add(new Line(Component.literal(rank.place() + ". " + rank.name()),
                    Component.translatable("screen.crawlmode.party.rank", rank.floor(), rank.level(), rank.bosses(),
                            AudienceView.count(rank.viewers())),
                    rank.out() ? FALLEN : rank.own() ? GOLD : TEXT, 8, false, List.of()));
        }
    }

    private void addControls(PartyBoard board) {
        boolean inParty = board.parties().stream().anyMatch(PartyBoard.Listing::mine);
        int x = left() + PADDING + 168;
        if (inParty) {
            Button rename = control("rename", x, INPUT_TOP, 62, () -> submit(Action.RENAME));
            rename.active = board.leads();
            control("say", x + 66, INPUT_TOP, 46, () -> submit(Action.SAY));
        } else {
            control("create", x, INPUT_TOP, 112, () -> submit(Action.FOUND));
        }
        Button ready = control(board.ready() ? "unready" : "ready", left() + PADDING, BUTTONS_TOP, 90,
                () -> PartyClient.order(board.ready() ? Action.UNREADY : Action.READY, ""));
        ready.active = !board.begun();
        Button leave = control("leave", left() + PADDING + 94, BUTTONS_TOP, 70,
                () -> PartyClient.order(Action.LEAVE, ""));
        leave.active = inParty;
        control(PartySettings.LIST_ON_HUD.get() ? "hud_on" : "hud_off", x, BUTTONS_TOP, 112, () -> {
            PartySettings.LIST_ON_HUD.set(!PartySettings.LIST_ON_HUD.get());
            PartySettings.SPEC.save();
            rebuildWidgets();
        });
    }

    private Button control(String key, int x, int y, int width, Runnable action) {
        return addRenderableWidget(Button.builder(Component.translatable("screen.crawlmode.party." + key),
                button -> action.run()).bounds(x, top() + y, width, BUTTON).build());
    }

    private void submit(Action action) {
        String typed = input.getValue().strip();
        if (typed.isEmpty() && action != Action.FOUND) {
            setFocused(input);
            return;
        }
        PartyClient.order(action, typed);
        input.setValue("");
    }

    private static List<Line> lines(PartyBoard board) {
        List<Line> lines = new ArrayList<>();
        boolean inParty = board.parties().stream().anyMatch(PartyBoard.Listing::mine);
        for (PartyView.Offer offer : board.invitations()) {
            lines.add(new Line(Component.translatable("screen.crawlmode.party.invites", offer.from(), offer.party()),
                    Component.empty(), GOLD, 0, true, List.of(
                            new Choice(Component.translatable("screen.crawlmode.party.join"), Action.ACCEPT, offer.party(), 40),
                            new Choice(Component.translatable("screen.crawlmode.party.decline"), Action.DECLINE, offer.party(), 48))));
        }
        if (board.parties().isEmpty()) {
            lines.add(new Line(Component.translatable("screen.crawlmode.party.none_yet"), Component.empty(), QUIET, 0,
                    false, List.of()));
        }
        for (PartyBoard.Listing party : board.parties()) {
            lines.add(new Line(Component.translatable("screen.crawlmode.party.listing", party.name(), party.members().size()),
                    Component.empty(), party.mine() ? GOLD : TEXT, 0, true, List.of()));
            for (PartyBoard.Entry member : party.members()) {
                boolean other = !member.name().equals(board.self());
                List<Choice> choices = party.mine() && board.leads() && other ? List.of(
                        new Choice(Component.translatable("screen.crawlmode.party.lead"), Action.LEAD, member.name(), 36),
                        new Choice(Component.translatable("screen.crawlmode.party.remove"), Action.KICK, member.name(), 48))
                        : List.of();
                lines.add(new Line(Component.literal((member.leader() ? "★ " : "") + member.name()), state(board, member),
                        member.fallen() ? FALLEN : !member.online() ? QUIET : member.leader() ? GOLD : TEXT, 8, false,
                        choices));
            }
        }
        if (!board.alone().isEmpty()) {
            lines.add(new Line(Component.translatable("screen.crawlmode.party.alone"), Component.empty(), QUIET, 0, true,
                    List.of()));
        }
        for (PartyBoard.Unattached crawler : board.alone()) {
            List<Choice> choices = inParty && !crawler.name().equals(board.self()) ? List.of(
                    new Choice(Component.translatable("screen.crawlmode.party.invite"), Action.INVITE, crawler.name(), 48))
                    : List.of();
            lines.add(new Line(Component.literal(crawler.name()), crawler.ready() && !board.begun()
                    ? Component.translatable("screen.crawlmode.party.is_ready") : Component.empty(), TEXT, 8, false, choices));
        }
        return lines;
    }

    private static Component state(PartyBoard board, PartyBoard.Entry member) {
        return member.fallen() ? Component.translatable("hud.crawlmode.party.fallen")
                : !member.online() ? Component.translatable("hud.crawlmode.party.offline")
                : member.ready() && !board.begun() ? Component.translatable("screen.crawlmode.party.is_ready")
                : Component.empty();
    }

    @Override
    public void tick() {
        if (++age % ASK_EVERY_TICKS == 0) {
            ClientPacketDistributor.sendToServer(new PartyBoardWantedPayload());
        }
        PartyBoard latest = PartyClient.board().orElse(null);
        if (latest != null && (!latest.equals(built) || ranking && !PartyClient.ranks().equals(ranked))) {
            rebuildWidgets();
        }
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(graphics, mouseX, mouseY, partialTick);
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, CharacterSheetScreen.PANEL, left(), top(), PANEL_WIDTH, PANEL_HEIGHT);
        int textLeft = left() + PADDING;
        int textRight = left() + PANEL_WIDTH - PADDING;
        graphics.text(font, title, textLeft, top() + TITLE_TOP, TEXT);
        if (built != null) {
            Component count = built.begun() ? Component.translatable("screen.crawlmode.party.in_person")
                    : Component.translatable("screen.crawlmode.party.ready_count", built.readyCount(), built.present());
            graphics.text(font, count, textRight - font.width(count), top() + TITLE_TOP, built.begun() ? QUIET : READY);
        }
        for (int i = 0; i < ROWS && scrolled + i < lines.size(); i++) {
            drawLine(graphics, lines.get(scrolled + i), textLeft, textRight, top() + LIST_TOP + i * ROW);
        }
        if (lines.size() > ROWS) {
            int track = ROWS * ROW;
            int bar = track * ROWS / lines.size();
            int barTop = top() + LIST_TOP + (track - bar) * scrolled / (lines.size() - ROWS);
            graphics.fill(textRight + 2, barTop, textRight + 4, barTop + bar, QUIET);
        }
        HostBannerClient.line().ifPresent(said -> {
            List<FormattedCharSequence> wrapped = font.split(Component.literal(said), textRight - textLeft);
            for (int i = 0; i < Math.min(HOST_LINES, wrapped.size()); i++) {
                graphics.text(font, wrapped.get(i), textLeft, top() + HOST_TOP + i * 10, GOLD);
            }
        });
    }

    private void drawLine(GuiGraphicsExtractor graphics, Line line, int textLeft, int textRight, int top) {
        if (line.banded()) {
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, CharacterSheetScreen.ROW, textLeft, top, textRight - textLeft, ROW - 1);
        }
        int taken = line.choices().stream().mapToInt(choice -> choice.width() + 2).sum();
        int stateRight = textRight - 4 - taken;
        graphics.text(font, line.state(), stateRight - font.width(line.state()), top + 3, QUIET);
        int room = stateRight - font.width(line.state()) - textLeft - line.indent() - 8;
        graphics.text(font, font.substrByWidth(line.text(), room).getString(), textLeft + 4 + line.indent(), top + 3,
                line.colour());
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (lines.size() > ROWS) {
            scrolled = Math.clamp(scrolled - (int) Math.signum(scrollY), 0, lines.size() - ROWS);
            rebuildWidgets();
        }
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (input.isFocused() && event.isConfirmation() && built != null) {
            submit(built.parties().stream().anyMatch(PartyBoard.Listing::mine) ? Action.SAY : Action.FOUND);
            return true;
        }
        if (!input.isFocused() && PartyClient.OPEN_KEY.matches(event)) {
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
