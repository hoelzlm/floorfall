package dev.crawlmode.adapter;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import java.util.OptionalInt;
import java.util.function.Predicate;

final class CrawlCommands {
    interface Hooks<S> {
        void apocalypse(S source);

        void skip(S source, OptionalInt minutes);

        void stairwell(S source);

        void fresh(S source);

        void leave(S source);
    }

    private CrawlCommands() {}

    static <S> void register(CommandDispatcher<S> dispatcher, Predicate<S> operator, Hooks<S> hooks) {
        dispatcher.register(LiteralArgumentBuilder.<S>literal("crawl")
                .requires(operator)
                .then(LiteralArgumentBuilder.<S>literal("apocalypse").executes(ctx -> {
                    hooks.apocalypse(ctx.getSource());
                    return 1;
                })));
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
