package dev.crawlmode.arms;

import dev.crawlmode.combat.Monsters;
import dev.crawlmode.engine.arms.HeldAbility;
import dev.crawlmode.engine.arms.LastingAbility;
import dev.crawlmode.engine.arms.Role;
import dev.crawlmode.engine.arms.SignatureWeapon;
import dev.crawlmode.engine.arms.WeaponAbility;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SwingAnimationType;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.AttackRange;
import net.minecraft.world.item.component.BlocksAttacks;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.component.UseEffects;
import net.minecraft.world.item.component.Weapon;
import net.minecraft.world.level.Level;

final class SignatureWeaponItem extends Item {
    private static final double BARE_HAND_DAMAGE = 1;
    private static final double BARE_HAND_SPEED = 4;
    private static final int ENCHANTABILITY = 15;
    private static final float HIT_MARGIN = 0.3F;
    private static final int STAB_TICKS = 8;
    private static final float RAISING_SECONDS = 0.15F;
    private static final float FRONT_DEGREES = 90;

    private final SignatureWeapon weapon;

    SignatureWeaponItem(SignatureWeapon weapon, Item.Properties properties) {
        super(handling(weapon.ability(), properties.durability(weapon.durability()).rarity(Rarity.RARE).enchantable(ENCHANTABILITY)
                .component(DataComponents.WEAPON, new Weapon(1)).attributes(attributes(weapon))));
        this.weapon = weapon;
    }

    private static Item.Properties handling(WeaponAbility ability, Item.Properties properties) {
        if (ability instanceof HeldAbility held) {
            properties.component(DataComponents.USE_EFFECTS, new UseEffects(false, false, (float) held.walkingSpeed()));
        }
        return switch (ability) {
            case HeldAbility.Brace brace -> properties
                    .component(DataComponents.ATTACK_RANGE, new AttackRange(0, (float) brace.length(), 0, (float) brace.length() + 1, HIT_MARGIN, 1))
                    .component(DataComponents.ATTACK_ANIMATION, new SwingAnimation(SwingAnimationType.STAB, STAB_TICKS));
            case HeldAbility.Evict evict -> properties.delayedComponent(DataComponents.BLOCKS_ATTACKS, context -> new BlocksAttacks(
                    RAISING_SECONDS, 1, List.of(new BlocksAttacks.DamageReduction(FRONT_DEGREES, Optional.empty(), 0, 1)),
                    new BlocksAttacks.ItemDamageFunction(3, 1, 1), Optional.of(context.getOrThrow(DamageTypeTags.BYPASSES_SHIELD)),
                    Optional.of(SoundEvents.SHIELD_BLOCK), Optional.of(SoundEvents.SHIELD_BREAK)));
            default -> properties;
        };
    }

    static WeaponAbility abilityOf(ItemStack stack) {
        return stack.getItem() instanceof SignatureWeaponItem item ? item.weapon.ability() : null;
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
        ItemStack stack = player.getItemInHand(hand);
        if (weapon.ability() instanceof HeldAbility held) {
            player.startUsingItem(hand);
            if (level instanceof ServerLevel server && player instanceof ServerPlayer crawler) {
                if (held.alwaysCoolsDown()) {
                    LastingCooldowns.remember(crawler, stack, weapon.cooldownTicks());
                }
                HeldAbilities.begin(held, server, crawler, stack);
            }
            return InteractionResult.CONSUME;
        }
        if (!(level instanceof ServerLevel server) || !(player instanceof ServerPlayer crawler)) {
            return InteractionResult.SUCCESS;
        }
        Outcome outcome = WeaponAbilities.perform(weapon.ability(), server, crawler, stack);
        if (outcome == Outcome.MISSED) {
            crawler.sendOverlayMessage(Component.translatable("message.crawlmode.no_target"));
            return InteractionResult.FAIL;
        }
        spend(crawler, stack, hand, outcome == Outcome.READY_AGAIN ? 0 : weapon.cooldownTicks());
        return InteractionResult.SUCCESS;
    }

    private static void spend(ServerPlayer crawler, ItemStack stack, InteractionHand hand, int cooldownTicks) {
        if (cooldownTicks > 0) {
            crawler.getCooldowns().addCooldown(stack, cooldownTicks);
            LastingCooldowns.remember(crawler, stack, cooldownTicks);
        }
        stack.hurtAndBreak(1, crawler, hand);
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity user) {
        return weapon.ability() instanceof HeldAbility held ? held.holdTicks() : super.getUseDuration(stack, user);
    }

    @Override
    public ItemUseAnimation getUseAnimation(ItemStack stack) {
        return switch (weapon.ability()) {
            case HeldAbility.Parry parry -> ItemUseAnimation.BLOCK;
            case HeldAbility.Evict evict -> ItemUseAnimation.BLOCK;
            default -> super.getUseAnimation(stack);
        };
    }

    @Override
    public void onUseTick(Level level, LivingEntity user, ItemStack stack, int ticksLeft) {
        if (weapon.ability() instanceof HeldAbility held && level instanceof ServerLevel server && user instanceof ServerPlayer crawler) {
            HeldAbilities.tick(held, server, crawler, held.holdTicks() - ticksLeft);
        }
    }

    @Override
    public void onStopUsing(ItemStack stack, LivingEntity user, int ticksLeft) {
        if (weapon.ability() instanceof HeldAbility held && user instanceof ServerPlayer crawler && crawler.isAlive()
                && HeldAbilities.end(held, crawler.level(), crawler)) {
            spend(crawler, stack, crawler.getUsedItemHand(), HeldAbilities.cooldownTicks(held, crawler, weapon.cooldownTicks()));
        }
    }

    @Override
    public void hurtEnemy(ItemStack stack, LivingEntity victim, LivingEntity attacker) {
        if (weapon.ability() instanceof WeaponAbility.Vent vent && Monsters.isMonster(victim)) {
            stack.set(Arms.GRUDGES.get(), vent.afterHit(stack.getOrDefault(Arms.GRUDGES.get(), 0)));
        }
        if (weapon.ability() instanceof LastingAbility lasting && Monsters.isMonster(victim) && attacker instanceof ServerPlayer crawler) {
            LastingAbilities.afterHit(lasting, crawler.level(), victim, crawler);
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
        if (weapon.ability() instanceof LastingAbility.Perform) {
            lines.accept(Component.translatable("tooltip.crawlmode.role." + stack.getOrDefault(Arms.ROLE.get(), Role.EXTRA).key())
                    .withStyle(ChatFormatting.LIGHT_PURPLE));
        }
        ArmsTooltip.cooldown(weapon.cooldownSeconds(), lines);
    }
}
