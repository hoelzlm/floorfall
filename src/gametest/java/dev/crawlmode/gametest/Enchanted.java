package dev.crawlmode.gametest;

import dev.crawlmode.CrawlMode;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;

public final class Enchanted {
    private static final double ALWAYS_READY = 1000;

    private Enchanted() {}

    public static ItemStack with(GameTestHelper helper, Item item, String enchantment, int level) {
        ItemStack stack = new ItemStack(item);
        stack.enchant(of(helper, enchantment), level);
        return stack;
    }

    static Holder<Enchantment> of(GameTestHelper helper, String enchantment) {
        return helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(ResourceKey.create(
                Registries.ENCHANTMENT, Identifier.fromNamespaceAndPath(CrawlMode.MOD_ID, enchantment)));
    }

    public static float damageOfHit(ServerPlayer crawler, ItemStack weapon, LivingEntity victim) {
        crawler.getAttribute(Attributes.ATTACK_SPEED).setBaseValue(ALWAYS_READY);
        crawler.setItemInHand(InteractionHand.MAIN_HAND, weapon);
        victim.damageCooldownTime = 0;
        victim.setHealth(victim.getMaxHealth());
        crawler.attack(victim);
        return victim.getMaxHealth() - victim.getHealth();
    }
}
