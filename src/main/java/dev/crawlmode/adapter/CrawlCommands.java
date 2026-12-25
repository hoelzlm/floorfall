package dev.crawlmode.adapter;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import java.util.OptionalInt;
import java.util.function.Predicate;

final class CrawlCommands {
    interface Hooks<S> {
        void apocalypse(S source, boolean atOnce);

        void end(S source);

        void spawn(S source, String faction, String rank);

        void calling(S source, String calling);

        void floor(S source, int floor);

        void skip(S source, OptionalInt minutes);

        void ranks(S source);

        void stairwell(S source);

        void fresh(S source);

        void leave(S source);
    }

    private CrawlCommands() {}

    static <S> void register(CommandDispatcher<S> dispatcher, Predicate<S> operator, Hooks<S> hooks) {
        dispatcher.register(LiteralArgumentBuilder.<S>literal("crawl")
                .then(LiteralArgumentBuilder.<S>literal("ranks").executes(ctx -> {
                    hooks.ranks(ctx.getSource());
                    return 1;
                }))
                .then(LiteralArgumentBuilder.<S>literal("apocalypse").requires(operator).executes(ctx -> {
                    hooks.apocalypse(ctx.getSource(), false);
                    return 1;
                }).then(LiteralArgumentBuilder.<S>literal("now").executes(ctx -> {
                    hooks.apocalypse(ctx.getSource(), true);
                    return 1;
                })))
                .then(LiteralArgumentBuilder.<S>literal("end").requires(operator).executes(ctx -> {
                    hooks.end(ctx.getSource());
                    return 1;
                }))
                .then(LiteralArgumentBuilder.<S>literal("calling").requires(operator)
                        .then(RequiredArgumentBuilder.<S, String>argument("calling", StringArgumentType.word())
                                .executes(ctx -> {
                                    hooks.calling(ctx.getSource(), StringArgumentType.getString(ctx, "calling"));
                                    return 1;
                                })))
                .then(LiteralArgumentBuilder.<S>literal("floor").requires(operator)
                        .then(RequiredArgumentBuilder.<S, Integer>argument("floor", IntegerArgumentType.integer(1))
                                .executes(ctx -> {
                                    hooks.floor(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "floor"));
                                    return 1;
                                })))
                .then(LiteralArgumentBuilder.<S>literal("spawn").requires(operator)
                        .then(RequiredArgumentBuilder.<S, String>argument("faction", StringArgumentType.word())
                                .then(RequiredArgumentBuilder.<S, String>argument("rank", StringArgumentType.word())
                                        .executes(ctx -> {
                                            hooks.spawn(ctx.getSource(), StringArgumentType.getString(ctx, "faction"),
                                                    StringArgumentType.getString(ctx, "rank"));
                                            return 1;
                                        })))));
        dispatcher.register(LiteralArgumentBuilder.<S>literal("crawlgame")
                .then(LiteralArgumentBuilder.<S>literal("fresh").executes(ctx -> {
                    hooks.fresh(ctx.getSource());
                    return 1;
                }))
                .then(LiteralArgumentBuilder.<S>literal("leave").executes(ctx -> {
                    hooks.leave(ctx.getSource());
                    return 1;
                }))
                .then(LiteralArgumentBuilder.<S>literal("skip")
                        .requires(operator)
                        .executes(ctx -> {
                            hooks.skip(ctx.getSource(), OptionalInt.empty());
                            return 1;
                        })
                        .then(RequiredArgumentBuilder.<S, Integer>argument("minutes", IntegerArgumentType.integer(0))
                                .executes(ctx -> {
                                    hooks.skip(ctx.getSource(),
                                            OptionalInt.of(IntegerArgumentType.getInteger(ctx, "minutes")));
                                    return 1;
                                }))));
        dispatcher.register(LiteralArgumentBuilder.<S>literal("stairwell")
                .requires(operator)
                .executes(ctx -> {
                    hooks.stairwell(ctx.getSource());
                    return 1;
                }));
    }
}
