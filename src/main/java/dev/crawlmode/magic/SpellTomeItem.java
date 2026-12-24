package dev.crawlmode.magic;

import dev.crawlmode.engine.Clock;
import dev.crawlmode.engine.magic.SpellDef;
import dev.crawlmode.engine.magic.SpellStrength;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

final class SpellTomeItem extends Item {
    private static final int TEXT_WIDTH = 38;

    private final SpellDef spell;
    private final BiConsumer<UUID, String> read;

    SpellTomeItem(SpellDef spell, BiConsumer<UUID, String> read, Item.Properties properties) {
        super(properties);
        this.spell = spell;
        this.read = read;
    }

    @Override
    public Component getName(ItemStack stack) {
        return Component.translatable("item.crawlmode.spell_tome", spell.name());
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (player instanceof ServerPlayer crawler) {
            read.accept(crawler.getUUID(), spell.id());
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display,
            Consumer<Component> lines, TooltipFlag flag) {
        StringBuilder line = new StringBuilder();
        for (String word : spell.text().split(" ")) {
            if (line.length() + word.length() > TEXT_WIDTH) {
                lines.accept(Component.literal(line.toString().strip()).withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
                line.setLength(0);
            }
            line.append(word).append(' ');
        }
        lines.accept(Component.literal(line.toString().strip()).withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        SpellStrength strength = spell.strength(1, 0);
        lines.accept(Component.translatable("spell.crawlmode.power." + spell.shape().unit().key(), number(strength.power()))
                .withStyle(ChatFormatting.LIGHT_PURPLE));
        String cooldown = number(spell.cooldownTicks(1) / (double) Clock.TICKS_PER_SECOND);
        lines.accept((strength.health() > 0
                ? Component.translatable("spell.crawlmode.price.health", spell.cost(1), number(strength.health()), cooldown)
                : Component.translatable("spell.crawlmode.price", spell.cost(1), cooldown)).withStyle(ChatFormatting.BLUE));
    }

    private static String number(double value) {
        return value == Math.rint(value) ? String.valueOf((long) value) : String.valueOf(value);
    }
}
