package dev.crawlmode.arms;

import dev.crawlmode.combat.Monsters;
import dev.crawlmode.engine.arms.SignatureWeapon;
import dev.crawlmode.engine.arms.WeaponAbility;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.component.Weapon;
import net.minecraft.world.level.Level;

final class SignatureWeaponItem extends Item {
    private static final double BARE_HAND_DAMAGE = 1;
    private static final double BARE_HAND_SPEED = 4;
    private static final int ENCHANTABILITY = 15;

    private final SignatureWeapon weapon;

    SignatureWeaponItem(SignatureWeapon weapon, Item.Properties properties) {
        super(properties.durability(weapon.durability()).rarity(Rarity.RARE).enchantable(ENCHANTABILITY)
                .component(DataComponents.WEAPON, new Weapon(1)).attributes(attributes(weapon)));
        this.weapon = weapon;
    }

    private static ItemAttributeModifiers attributes(SignatureWeapon weapon) {
        return ItemAttributeModifiers.builder()
                .add(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_ID,
                        weapon.attack() - BARE_HAND_DAMAGE, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                .add(Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_ID,
                        weapon.speed() - BARE_HAND_SPEED, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                .build();
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!(level instanceof ServerLevel server) || !(player instanceof ServerPlayer crawler)) {
            return InteractionResult.SUCCESS;
        }
        ItemStack stack = crawler.getItemInHand(hand);
        if (!WeaponAbilities.perform(weapon.ability(), server, crawler, stack)) {
            crawler.sendOverlayMessage(Component.translatable("message.crawlmode.no_target"));
            return InteractionResult.FAIL;
        }
        crawler.getCooldowns().addCooldown(stack, weapon.cooldownTicks());
        LastingCooldowns.remember(crawler, stack, weapon.cooldownTicks());
        stack.hurtAndBreak(1, crawler, hand);
        return InteractionResult.SUCCESS;
    }

    @Override
    public void hurtEnemy(ItemStack stack, LivingEntity victim, LivingEntity attacker) {
        if (weapon.ability() instanceof WeaponAbility.Vent vent && Monsters.isMonster(victim)) {
            stack.set(Arms.GRUDGES.get(), vent.afterHit(stack.getOrDefault(Arms.GRUDGES.get(), 0)));
        }
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return super.isFoil(stack) || weapon.ability() instanceof WeaponAbility.Vent vent
                && stack.getOrDefault(Arms.GRUDGES.get(), 0) >= vent.most();
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || !oldStack.is(newStack.getItem());
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display,
            Consumer<Component> lines, TooltipFlag flag) {
        ArmsTooltip.describe(this, weapon.ability().figures(), lines);
        if (weapon.ability() instanceof WeaponAbility.Vent vent) {
            lines.accept(Component.translatable("tooltip.crawlmode.grudges",
                    stack.getOrDefault(Arms.GRUDGES.get(), 0), vent.most()).withStyle(ChatFormatting.RED));
        }
        ArmsTooltip.cooldown(weapon.cooldownSeconds(), lines);
    }
}
