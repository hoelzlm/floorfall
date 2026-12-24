package dev.crawlmode.arms;

import dev.crawlmode.engine.arms.ArmourSet;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;

final class ArmsTooltip {
    private static final int LONGEST_LINE = 52;

    private ArmsTooltip() {}

    static void describe(Item item, List<Double> figures, Consumer<Component> lines) {
        lines.accept(flavour(item));
        effect(item.getDescriptionId() + ".effect", figures, lines);
    }

    private static Component flavour(Item item) {
        return Component.translatable(item.getDescriptionId() + ".flavour").withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC);
    }

    private static void effect(String key, List<Double> figures, Consumer<Component> lines) {
        wrapped(Component.translatable(key, figures.stream().map(ArmsTooltip::plain).toArray()).getString())
                .forEach(line -> lines.accept(Component.literal(line).withStyle(ChatFormatting.GOLD)));
    }

    private static List<String> wrapped(String text) {
        List<String> lines = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String word : text.split(" ")) {
            if (!line.isEmpty() && line.length() + word.length() >= LONGEST_LINE) {
                lines.add(line.toString());
                line.setLength(0);
            }
            line.append(line.isEmpty() ? "" : " ").append(word);
        }
        lines.add(line.toString());
        return lines;
    }

    static void cooldown(int seconds, Consumer<Component> lines) {
        lines.accept(Component.translatable("tooltip.crawlmode.cooldown", seconds).withStyle(ChatFormatting.BLUE));
    }

    static void set(Item piece, ArmourSet set, Consumer<Component> lines) {
        lines.accept(flavour(piece));
        effect("tooltip.crawlmode.set." + set.id(), set.power().figures(), lines);
    }

    private static String plain(double figure) {
        return figure == Math.rint(figure) ? Long.toString(Math.round(figure)) : Double.toString(figure);
    }
}
