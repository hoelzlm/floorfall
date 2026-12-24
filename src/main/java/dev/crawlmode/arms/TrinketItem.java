package dev.crawlmode.arms;

import dev.crawlmode.engine.arms.Trinket;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

final class TrinketItem extends Item {
    private final Trinket trinket;

    TrinketItem(Trinket trinket, Item.Properties properties) {
        super(properties.stacksTo(1).rarity(Rarity.RARE));
        this.trinket = trinket;
    }

    Trinket trinket() {
        return trinket;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!(player instanceof ServerPlayer crawler)) {
            return InteractionResult.SUCCESS;
        }
        ItemStack before = TrinketSlot.exchange(crawler, crawler.getItemInHand(hand).copyWithCount(1));
        crawler.playSound(SoundEvents.ARMOR_EQUIP_CHAIN.value(), 1.0F, 1.2F);
        crawler.setItemInHand(hand, before);
        return InteractionResult.SUCCESS.heldItemTransformedTo(before);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display,
            Consumer<Component> lines, TooltipFlag flag) {
        ArmsTooltip.describe(this, trinket.charm().figures(), lines);
        lines.accept(Component.translatable("tooltip.crawlmode.trinket").withStyle(ChatFormatting.BLUE));
        lines.accept(Component.translatable("tooltip.crawlmode.trinket_off").withStyle(ChatFormatting.BLUE));
    }
}
