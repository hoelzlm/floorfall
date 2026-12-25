package dev.crawlmode.adapter;

import dev.crawlmode.client.PartySettings;
import dev.crawlmode.engine.Effect;
import dev.crawlmode.engine.Event;
import dev.crawlmode.engine.party.Parties;
import dev.crawlmode.engine.party.PartyOrder;
import dev.crawlmode.engine.party.PartyView;
import dev.crawlmode.engine.ranking.Rank;
import dev.crawlmode.engine.ranking.Ranks;
import dev.crawlmode.network.PartyBoardPayload;
import dev.crawlmode.network.PartyOrderPayload;
import dev.crawlmode.network.PartyViewPayload;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.network.PacketDistributor;

final class PartyAdapter {
    private PartyAdapter() {}

    static void register(IEventBus modBus, ModContainer container, Consumer<Event> engine,
            Function<UUID, PartyView> views, Function<UUID, Optional<PartyBoardPayload>> boards) {
        container.registerConfig(ModConfig.Type.CLIENT, PartySettings.SPEC, PartySettings.FILE);
        Commands commands = new Commands(engine, views);
        NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent event) ->
                PartyCommands.register(event.getDispatcher(), commands));
        new PartyLink(commands::clicked, views, boards).register(modBus);
    }

    static void order(ServerPlayer player, PartyOrder order, Consumer<Event> engine) {
        engine.accept(new Event.PartyOrdered(player.getUUID(), order));
    }

    static Set<UUID> near(ServerPlayer player) {
        return player.level().players().stream()
                .filter(other -> other.closerThan(player, Parties.IN_PERSON_BLOCKS))
                .map(ServerPlayer::getUUID).collect(Collectors.toSet());
    }

    static void show(ServerPlayer player, Effect.ShowParty show) {
        if (player.connection.hasChannel(PartyViewPayload.TYPE)) {
            PacketDistributor.sendToPlayer(player, new PartyViewPayload(show.view()));
        }
    }

    static void hint(ServerPlayer player) {
        player.sendSystemMessage(Component.translatable("party.crawlmode.hint",
                Component.keybind("key.crawlmode.party").withStyle(ChatFormatting.YELLOW)).withStyle(ChatFormatting.AQUA));
    }

    static void invite(ServerPlayer player, Effect.PartyInvitation invitation) {
        player.sendSystemMessage(Component.literal(invitation.from() + " invites you to " + invitation.party() + "  ")
                .append(button("[Join]", ChatFormatting.GREEN, "/party accept " + invitation.party()))
                .append(Component.literal("  "))
                .append(button("[Decline]", ChatFormatting.RED, "/party decline " + invitation.party())));
    }

    static void chat(ServerPlayer player, Effect.PartySays said) {
        player.sendSystemMessage(Component.literal("[Party] <" + said.from() + "> " + said.text()).withStyle(ChatFormatting.AQUA));
    }

    private static Component button(String label, ChatFormatting colour, String command) {
        return Component.literal(label)
                .withStyle(style -> style.withColor(colour).withClickEvent(new ClickEvent.RunCommand(command)));
    }

    private static final class Commands implements PartyCommands.Hooks<CommandSourceStack> {
        private final Consumer<Event> engine;
        private final Function<UUID, PartyView> views;

        private Commands(Consumer<Event> engine, Function<UUID, PartyView> views) {
            this.engine = engine;
            this.views = views;
        }

        private void order(CommandSourceStack source, PartyOrder order) {
            if (source.getEntity() instanceof ServerPlayer player) {
                PartyAdapter.order(player, order, engine);
            }
        }

        void clicked(ServerPlayer player, PartyOrderPayload clicked) {
            String text = clicked.text();
            PartyAdapter.order(player, switch (clicked.action()) {
                case FOUND -> new PartyOrder.Found(text);
                case RENAME -> new PartyOrder.Rename(text);
                case INVITE -> new PartyOrder.Invite(text, near(player));
                case ACCEPT -> new PartyOrder.Accept(text);
                case DECLINE -> new PartyOrder.Decline(text);
                case LEAVE -> new PartyOrder.Leave();
                case KICK -> new PartyOrder.Kick(text);
                case LEAD -> new PartyOrder.Lead(text);
                case READY -> new PartyOrder.Ready(true);
                case UNREADY -> new PartyOrder.Ready(false);
                case SAY -> new PartyOrder.Say(text);
            }, engine);
        }

        @Override
        public void found(CommandSourceStack source, String name) {
            order(source, new PartyOrder.Found(name));
        }

        @Override
        public void rename(CommandSourceStack source, String name) {
            order(source, new PartyOrder.Rename(name));
        }

        @Override
        public void invite(CommandSourceStack source, String crawler) {
            if (source.getEntity() instanceof ServerPlayer player) {
                order(source, new PartyOrder.Invite(crawler, near(player)));
            }
        }

        @Override
        public void accept(CommandSourceStack source, String party) {
            order(source, new PartyOrder.Accept(party));
        }

        @Override
        public void decline(CommandSourceStack source, String party) {
            order(source, new PartyOrder.Decline(party));
        }

        @Override
        public void leave(CommandSourceStack source) {
            order(source, new PartyOrder.Leave());
        }

        @Override
        public void kick(CommandSourceStack source, String crawler) {
            order(source, new PartyOrder.Kick(crawler));
        }

        @Override
        public void lead(CommandSourceStack source, String crawler) {
            order(source, new PartyOrder.Lead(crawler));
        }

        @Override
        public void ready(CommandSourceStack source, boolean ready) {
            order(source, new PartyOrder.Ready(ready));
        }

        @Override
        public void say(CommandSourceStack source, String text) {
            order(source, new PartyOrder.Say(text));
        }

        @Override
        public void list(CommandSourceStack source) {
            if (source.getEntity() instanceof ServerPlayer player) {
                PartyView view = views.apply(player.getUUID());
                lines(view).forEach(line -> player.sendSystemMessage(Component.literal(line)));
                view.invitations().forEach(offer -> PartyAdapter.invite(player,
                        new Effect.PartyInvitation(player.getUUID(), offer.party(), offer.from())));
            }
        }

        @Override
        public Collection<String> online(CommandSourceStack source) {
            return source.getOnlinePlayerNames();
        }

        private static List<String> lines(PartyView view) {
            if (view.name().isEmpty()) {
                return List.of("You are in no Party.");
            }
            return Stream.concat(
                    Stream.of(view.name() + " (" + view.members().size() + "/" + Parties.MOST_MEMBERS + ")"),
                    view.members().stream().map(Commands::line)).toList();
        }

        private static String line(PartyView.Member member) {
            return " " + member.name() + (member.leader() ? ", leader" : "") + (member.ready() ? ", ready" : "")
                    + (member.floor() > 0 ? ", Floor " + member.floor() : "")
                    + (member.fallen() ? ", fallen" : member.online() ? "" : ", offline");
        }
    }

    static List<String> rankLines(Ranks ranks) {
        List<String> lines = new ArrayList<>();
        lines.add("Ranking of Parties");
        ranks.parties().forEach(rank -> lines.add(rankLine(rank)));
        lines.add("Ranking of Crawlers");
        ranks.crawlers().forEach(rank -> lines.add(rankLine(rank)));
        return lines;
    }

    private static String rankLine(Rank rank) {
        return rank.place() + ". " + rank.name() + (rank.out() ? " (fallen)" : "") + ": Floor " + rank.floor() + ", Level "
                + rank.level() + ", Bosses " + rank.bosses() + ", Viewers " + rank.viewers() + ", " + rank.points() + " points";
    }
}
