package dev.crawlmode.adapter;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import java.util.Collection;
import java.util.function.Consumer;

final class PartyCommands {
    interface Hooks<S> {
        void found(S source, String name);

        void rename(S source, String name);

        void invite(S source, String crawler);

        void accept(S source, String party);

        void decline(S source, String party);

        void leave(S source);

        void kick(S source, String crawler);

        void lead(S source, String crawler);

        void ready(S source, boolean ready);

        void say(S source, String text);

        void list(S source);

        Collection<String> online(S source);
    }

    private interface Action<S> {
        void run(S source, String argument);
    }

    private PartyCommands() {}

    static <S> void register(CommandDispatcher<S> dispatcher, Hooks<S> hooks) {
        dispatcher.register(LiteralArgumentBuilder.<S>literal("party")
                .then(PartyCommands.<S>bare("create", source -> hooks.found(source, ""))
                        .then(text("name", hooks::found)))
                .then(LiteralArgumentBuilder.<S>literal("name").then(text("name", hooks::rename)))
                .then(LiteralArgumentBuilder.<S>literal("invite").then(crawler(hooks, hooks::invite)))
                .then(PartyCommands.<S>bare("accept", source -> hooks.accept(source, ""))
                        .then(text("party", hooks::accept)))
                .then(PartyCommands.<S>bare("decline", source -> hooks.decline(source, ""))
                        .then(text("party", hooks::decline)))
                .then(bare("leave", hooks::leave))
                .then(LiteralArgumentBuilder.<S>literal("kick").then(crawler(hooks, hooks::kick)))
                .then(LiteralArgumentBuilder.<S>literal("lead").then(crawler(hooks, hooks::lead)))
                .then(bare("ready", source -> hooks.ready(source, true)))
                .then(bare("unready", source -> hooks.ready(source, false)))
                .then(bare("list", hooks::list)));
        dispatcher.register(LiteralArgumentBuilder.<S>literal("p").then(text("text", hooks::say)));
    }

    private static <S> LiteralArgumentBuilder<S> bare(String name, Consumer<S> action) {
        return LiteralArgumentBuilder.<S>literal(name).executes(ctx -> {
            action.accept(ctx.getSource());
            return 1;
        });
    }

    private static <S> RequiredArgumentBuilder<S, String> text(String name, Action<S> action) {
        return RequiredArgumentBuilder.<S, String>argument(name, StringArgumentType.greedyString()).executes(ctx -> {
            action.run(ctx.getSource(), StringArgumentType.getString(ctx, name));
            return 1;
        });
    }

    private static <S> RequiredArgumentBuilder<S, String> crawler(Hooks<S> hooks, Action<S> action) {
        return RequiredArgumentBuilder.<S, String>argument("crawler", StringArgumentType.word())
                .suggests((ctx, builder) -> {
                    hooks.online(ctx.getSource()).stream()
                            .filter(name -> name.toLowerCase().startsWith(builder.getRemainingLowerCase()))
                            .forEach(builder::suggest);
                    return builder.buildFuture();
                })
                .executes(ctx -> {
                    action.run(ctx.getSource(), StringArgumentType.getString(ctx, "crawler"));
                    return 1;
                });
    }
}
