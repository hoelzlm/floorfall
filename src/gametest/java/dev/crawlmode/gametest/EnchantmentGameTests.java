package dev.crawlmode.gametest;

import dev.crawlmode.CrawlMode;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

final class EnchantmentGameTests {
    private EnchantmentGameTests() {}

    private static ItemStack enchanted(GameTestHelper helper, Item item, String enchantment) {
        ItemStack stack = new ItemStack(item);
        stack.enchant(helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(
                ResourceKey.create(Registries.ENCHANTMENT, Identifier.fromNamespaceAndPath(CrawlMode.MOD_ID, enchantment))), 1);
        return stack;
    }

    @CrawlGameTest
    static void blazingSetsTheVictimOnFire(GameTestHelper helper) {
        ServerPlayer crawler = MockCrawlers.join(helper);
        crawler.setItemInHand(InteractionHand.MAIN_HAND, enchanted(helper, Items.DIAMOND_AXE, "blazing"));
        Zombie victim = helper.spawnWithNoFreeWill(EntityTypes.ZOMBIE, 4, 1, 4);
        crawler.attack(victim);
        helper.assertTrue(victim.getRemainingFireTicks() > 0, "victim is not on fire");
        helper.succeed();
    }

    @CrawlGameTest
    static void seekingMakesTheVictimOfAnArrowGlow(GameTestHelper helper) {
        ServerPlayer crawler = MockCrawlers.join(helper);
        Zombie victim = helper.spawnWithNoFreeWill(EntityTypes.ZOMBIE, 6, 1, 4);
        Arrow arrow = new Arrow(helper.getLevel(), crawler, new ItemStack(Items.ARROW), enchanted(helper, Items.BOW, "seeking"));
        arrow.shootFromRotation(crawler, 0.0F, -90.0F, 0.0F, 2.0F, 0.0F);
        helper.getLevel().addFreshEntity(arrow);
        helper.succeedWhen(() -> helper.assertTrue(victim.hasEffect(MobEffects.GLOWING), "victim does not glow"));
    }
}
