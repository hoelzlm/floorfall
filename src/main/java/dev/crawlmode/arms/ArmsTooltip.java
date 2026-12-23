package dev.crawlmode.arms;

import dev.crawlmode.engine.arms.ArmourSet;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;

final class ArmsTooltip {
    private ArmsTooltip() {}

    static void describe(Item item, List<Double> figures, Consumer<Component> lines) {
        String key = item.getDescriptionId();
        lines.accept(Component.translatable(key + ".flavour").withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
        lines.accept(Component.translatable(key + ".effect", figures.stream().map(ArmsTooltip::plain).toArray())
                .withStyle(ChatFormatting.GOLD));
    }

    static void cooldown(int seconds, Consumer<Component> lines) {
        lines.accept(Component.translatable("tooltip.crawlmode.cooldown", seconds).withStyle(ChatFormatting.BLUE));
    }

    static void set(Item piece, ArmourSet set, Consumer<Component> lines) {
        lines.accept(Component.translatable(piece.getDescriptionId() + ".flavour").withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
        lines.accept(Component.translatable("tooltip.crawlmode.set." + set.id()).withStyle(ChatFormatting.GOLD));
        lines.accept(Component.translatable("tooltip.crawlmode.set.own_blast", Math.round(100 * (1 - set.selfBlastShare())))
                .withStyle(ChatFormatting.GOLD));
        lines.accept(Component.translatable("tooltip.crawlmode.set.rescue", set.rescueCooldownSeconds() / 60)
                .withStyle(ChatFormatting.GOLD));
    }

    private static String plain(double figure) {
        return figure == Math.rint(figure) ? Long.toString(Math.round(figure)) : Double.toString(figure);
    }
}
