package dev.crawlmode.gametest;

import dev.crawlmode.CrawlMode;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

final class ArmsBench {
    private static final int WALL_X = 8;
    private static final int TOUGH = 200;
    private static final float BLOW = 10;
    private static final ResourceKey<DamageType> SPELL =
            ResourceKey.create(Registries.DAMAGE_TYPE, Identifier.fromNamespaceAndPath(CrawlMode.MOD_ID, "spell"));

    private ArmsBench() {}

    static ItemStack stack(String id) {
        return new ItemStack(BuiltInRegistries.ITEM.get(Identifier.fromNamespaceAndPath(CrawlMode.MOD_ID, id)).orElseThrow(), 1);
    }

    static ServerPlayer crawlerHolding(GameTestHelper helper, String id) {
        ServerPlayer crawler = MockCrawlers.join(helper);
        crawler.setItemInHand(InteractionHand.MAIN_HAND, stack(id));
        return crawler;
    }

    static ServerPlayer companion(GameTestHelper helper, double x, double z) {
        ServerPlayer companion = MockCrawlers.join(helper);
        companion.snapTo(helper.absoluteVec(new Vec3(x, 1, z)));
        return companion;
    }

    static InteractionResult use(ServerPlayer crawler) {
        return crawler.gameMode.useItem(crawler, crawler.level(), crawler.getMainHandItem(), InteractionHand.MAIN_HAND);
    }

    static InteractionResult useOffHand(ServerPlayer crawler) {
        return crawler.gameMode.useItem(crawler, crawler.level(), crawler.getOffhandItem(), InteractionHand.OFF_HAND);
    }

    static void turn(ServerPlayer crawler, float yaw, float pitch) {
        crawler.setYRot(yaw);
        crawler.setYHeadRot(yaw);
        crawler.setXRot(pitch);
    }

    static boolean coolsDown(ServerPlayer crawler) {
        return crawler.getCooldowns().isOnCooldown(crawler.getMainHandItem());
    }

    static void strikeBack(ServerPlayer crawler, Mob monster, float damage) {
        crawler.damageCooldownTime = 0;
        crawler.hurtServer(crawler.level(), crawler.damageSources().mobAttack(monster), damage);
    }

    static float blow(ServerPlayer crawler, Mob victim) {
        float before = victim.getHealth();
        victim.damageCooldownTime = 0;
        victim.hurtServer(crawler.level(), crawler.damageSources().playerAttack(crawler), BLOW);
        return before - victim.getHealth();
    }

    static float spell(ServerPlayer crawler, Mob victim, float damage) {
        float before = victim.getHealth();
        victim.hurtServer(crawler.level(), crawler.damageSources().source(SPELL, crawler), damage);
        return before - victim.getHealth();
    }

    static Mob tough(Mob monster) {
        monster.getAttribute(Attributes.MAX_HEALTH).setBaseValue(TOUGH);
        monster.setHealth(TOUGH);
        return monster;
    }

    static float lost(Mob monster) {
        return monster.getMaxHealth() - monster.getHealth();
    }

    static Mob monster(GameTestHelper helper, int x, int z) {
        return helper.spawnWithNoFreeWill(EntityTypes.HUSK, new BlockPos(x, 1, z));
    }

    static void wall(GameTestHelper helper) {
        BlockPos.betweenClosed(WALL_X, 1, 0, WALL_X, 4, 8).forEach(pos -> helper.setBlock(pos, Blocks.GLASS));
    }

    static void assertWallStands(GameTestHelper helper) {
        BlockPos.betweenClosed(WALL_X, 1, 0, WALL_X, 4, 8).forEach(pos -> helper.assertBlockPresent(Blocks.GLASS, pos));
    }

    static void wearStuntDouble(ServerPlayer crawler) {
        wear(crawler, "stunt_double");
    }

    static void wear(ServerPlayer crawler, String set) {
        crawler.setItemSlot(EquipmentSlot.HEAD, stack(set + "_helmet"));
        crawler.setItemSlot(EquipmentSlot.CHEST, stack(set + "_chestplate"));
        crawler.setItemSlot(EquipmentSlot.LEGS, stack(set + "_leggings"));
        crawler.setItemSlot(EquipmentSlot.FEET, stack(set + "_boots"));
    }

    static void assertHurt(GameTestHelper helper, List<Mob> monsters) {
        for (Mob monster : monsters) {
            helper.assertTrue(monster.getHealth() < monster.getMaxHealth(),
                    "unhurt monster at " + helper.relativePos(monster.blockPosition()));
        }
    }

    static void assertUnhurt(GameTestHelper helper, ServerPlayer crawler) {
        helper.assertValueEqual(crawler.getHealth(), crawler.getMaxHealth(), "health of a Crawler who must not be hurt");
    }
}
