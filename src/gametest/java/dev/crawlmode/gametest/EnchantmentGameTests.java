package dev.crawlmode.gametest;

import dev.crawlmode.CrawlMode;
import dev.crawlmode.engine.faction.Factions;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

final class EnchantmentGameTests {
    private static final float EAST = -90.0F;
    private static final float WEST = 90.0F;

    private EnchantmentGameTests() {}

    private static Mob husk(GameTestHelper helper, int x, int z) {
        Mob husk = helper.spawnWithNoFreeWill(EntityTypes.HUSK, x, 1, z);
        husk.setYRot(WEST);
        husk.setYHeadRot(WEST);
        return husk;
    }

    private static <T extends AbstractArrow> T shoot(GameTestHelper helper, T shot, ItemStack ammo, Vec3 from, float speed) {
        shot.setPos(helper.absoluteVec(from));
        return Projectile.spawnProjectile(shot, helper.getLevel(), ammo, flying -> flying.shoot(1, 0, 0, speed, 0));
    }

    private static Arrow shootArrow(GameTestHelper helper, ServerPlayer crawler, ItemStack bow, Vec3 from, float speed) {
        ItemStack ammo = new ItemStack(Items.ARROW);
        return shoot(helper, new Arrow(helper.getLevel(), crawler, ammo, bow), ammo, from, speed);
    }

    private static double strengthOfPush(GameTestHelper helper, ServerPlayer crawler) {
        crawler.setDeltaMovement(Vec3.ZERO);
        crawler.knockback(1, 1, 0, helper.getLevel().damageSources().generic(), 1);
        return crawler.getDeltaMovement().horizontalDistance();
    }

    private static void struckBy(GameTestHelper helper, Mob attacker, ServerPlayer crawler) {
        crawler.damageCooldownTime = 0;
        crawler.setHealth(crawler.getMaxHealth());
        attacker.doHurtTarget(helper.getLevel(), crawler);
    }

    @CrawlGameTest
    static void blazingSetsTheVictimOnFire(GameTestHelper helper) {
        ServerPlayer crawler = MockCrawlers.join(helper);
        Mob victim = husk(helper, 4, 4);
        Enchanted.damageOfHit(crawler, Enchanted.with(helper, Items.DIAMOND_AXE, "blazing", 1), victim);
        helper.assertTrue(victim.getRemainingFireTicks() > 0, "victim is not on fire");
        helper.succeed();
    }

    @CrawlGameTest
    static void blazingHitsABurningTargetHarder(GameTestHelper helper) {
        ServerPlayer crawler = MockCrawlers.join(helper);
        Mob victim = husk(helper, 4, 4);
        ItemStack sword = Enchanted.with(helper, Items.IRON_SWORD, "blazing", 2);
        float first = Enchanted.damageOfHit(crawler, sword, victim);
        float second = Enchanted.damageOfHit(crawler, sword, victim);
        helper.assertTrue(second > first + 1, "burning target took " + second + " after " + first);
        helper.succeed();
    }

    @CrawlGameTest
    static void weepingKeepsHurtingAfterTheHit(GameTestHelper helper) {
        ServerPlayer crawler = MockCrawlers.join(helper);
        Mob victim = husk(helper, 4, 4);
        Enchanted.damageOfHit(crawler, Enchanted.with(helper, Items.IRON_SWORD, "weeping", 1), victim);
        float afterHit = victim.getHealth();
        helper.succeedWhen(() -> helper.assertTrue(victim.getHealth() <= afterHit - 2, "the wound does not hurt"));
    }

    @CrawlGameTest
    static void spoilsportStopsTheVictimFromHealing(GameTestHelper helper) {
        ServerPlayer crawler = MockCrawlers.join(helper);
        Mob spoiled = husk(helper, 4, 3);
        Mob free = husk(helper, 4, 5);
        Enchanted.damageOfHit(crawler, Enchanted.with(helper, Items.IRON_SWORD, "spoilsport", 1), spoiled);
        Enchanted.damageOfHit(crawler, new ItemStack(Items.IRON_SWORD), free);
        spoiled.setHealth(10);
        free.setHealth(10);
        spoiled.heal(3);
        free.heal(3);
        helper.assertValueEqual(spoiled.getHealth(), 10.0F, "health of the spoiled victim");
        helper.assertValueEqual(free.getHealth(), 13.0F, "health of the other victim");
        helper.succeed();
    }

    @CrawlGameTest
    static void shoulderChargeIsForSprintingOnly(GameTestHelper helper) {
        ServerPlayer crawler = MockCrawlers.join(helper);
        ItemStack charging = Enchanted.with(helper, Items.IRON_SWORD, "shoulder_charge", 1);
        ItemStack plain = new ItemStack(Items.IRON_SWORD);
        Mob walkedInto = husk(helper, 4, 2);
        Mob charged = husk(helper, 4, 4);
        Mob control = husk(helper, 4, 6);
        float walking = Enchanted.damageOfHit(crawler, charging, walkedInto);
        crawler.setSprinting(true);
        float sprinting = Enchanted.damageOfHit(crawler, charging, charged);
        crawler.setSprinting(true);
        float ordinary = Enchanted.damageOfHit(crawler, plain, control);
        helper.assertValueEqual(walking, ordinary, "damage of a walking hit");
        helper.assertTrue(sprinting > ordinary + 1, "a sprinting hit did " + sprinting + " instead of more than " + ordinary);
        double flight = charged.getDeltaMovement().horizontalDistance();
        double push = control.getDeltaMovement().horizontalDistance();
        helper.assertTrue(flight > push * 1.5, "pushed at " + flight + " against " + push);
        helper.succeed();
    }

    @CrawlGameTest(ownCrawl = true)
    static void seekingCurvesAnArrowIntoAMonsterBesideItsPathAndMakesItGlow(GameTestHelper helper) {
        ServerPlayer crawler = MockCrawlers.join(helper);
        Mob victim = husk(helper, 7, 6);
        shootArrow(helper, crawler, Enchanted.with(helper, Items.BOW, "seeking", 2), new Vec3(1.5, 2.2, 4.5), 1.5F);
        helper.succeedWhen(() -> {
            helper.assertTrue(victim.getHealth() < victim.getMaxHealth(), "the arrow missed");
            helper.assertTrue(victim.hasEffect(MobEffects.GLOWING), "victim does not glow");
        });
    }

    @CrawlGameTest(ownCrawl = true)
    static void seekingCurvesATridentIntoAFactionMonsterThatIsNoVanillaEnemy(GameTestHelper helper) {
        ServerPlayer crawler = MockCrawlers.join(helper);
        Mob victim = helper.spawnWithNoFreeWill(EntityTypes.IRON_GOLEM, 7, 1, 7);
        victim.addTag(Factions.MOB_TAG);
        ItemStack trident = Enchanted.with(helper, Items.TRIDENT, "seeking", 2);
        shoot(helper, new ThrownTrident(helper.getLevel(), crawler, trident), trident, new Vec3(1.5, 2.2, 4.5), 1.5F);
        helper.succeedWhen(() -> helper.assertTrue(victim.getHealth() < victim.getMaxHealth(), "the trident missed"));
    }

    @CrawlGameTest(ownCrawl = true)
    static void seekingLeavesNpcsPetsAndOtherCrawlersAlone(GameTestHelper helper) {
        ServerPlayer crawler = MockCrawlers.join(helper);
        MockCrawlers.join(helper).snapTo(helper.absoluteVec(new Vec3(5.5, 1, 6.5)));
        helper.spawnWithNoFreeWill(EntityTypes.VILLAGER, 7, 1, 6);
        Wolf pet = helper.spawnWithNoFreeWill(EntityTypes.WOLF, 7, 1, 2);
        pet.tame(crawler);
        for (int y = 1; y < 5; y++) {
            helper.setBlock(new BlockPos(8, y, 4), Blocks.STONE);
        }
        Arrow arrow = shootArrow(helper, crawler, Enchanted.with(helper, Items.BOW, "seeking", 2), new Vec3(1.5, 2.2, 4.5), 1.5F);
        double line = arrow.getZ();
        helper.succeedWhen(() -> {
            helper.assertTrue(arrow.tickCount > 2 && arrow.getDeltaMovement().lengthSqr() < 1e-6, "still flying");
            helper.assertValueEqual(arrow.getZ(), line, "line of flight");
        });
    }

    @CrawlGameTest
    static void cheapSeatsHitsHarderFromAfar(GameTestHelper helper) {
        ServerPlayer near = MockCrawlers.join(helper);
        ServerPlayer far = MockCrawlers.join(helper);
        far.setNoGravity(true);
        far.snapTo(helper.absoluteVec(new Vec3(4.5, 16, 4.5)), EAST, 0);
        LivingEntity shotFromNear = husk(helper, 5, 2);
        LivingEntity shotFromFar = husk(helper, 5, 6);
        ItemStack bow = Enchanted.with(helper, Items.BOW, "cheap_seats", 2);
        shootArrow(helper, near, bow, new Vec3(4, 2, 2.5), 1);
        shootArrow(helper, far, bow, new Vec3(4, 2, 6.5), 1);
        helper.succeedWhen(() -> {
            helper.assertTrue(shotFromNear.getHealth() < shotFromNear.getMaxHealth(), "the near shot missed");
            helper.assertTrue(shotFromFar.getHealth() < shotFromNear.getHealth() - 3, "the far shot is not harder");
        });
    }

    @CrawlGameTest
    static void bottomlessSparesSomeArrows(GameTestHelper helper) {
        ServerPlayer crawler = MockCrawlers.join(helper);
        ItemStack bow = Enchanted.with(helper, Items.BOW, "bottomless", 3);
        crawler.setItemInHand(InteractionHand.MAIN_HAND, bow);
        crawler.getInventory().add(new ItemStack(Items.ARROW, 60));
        crawler.setXRot(90);
        for (int shot = 0; shot < 50; shot++) {
            bow.releaseUsing(helper.getLevel(), crawler, bow.getUseDuration(crawler) - 20);
        }
        helper.getEntities(EntityTypes.ARROW).forEach(Arrow::discard);
        int left = crawler.getInventory().countItem(Items.ARROW);
        helper.assertTrue(left > 10 && left < 60, left + " of 60 arrows left after 50 shots");
        helper.succeed();
    }

    @CrawlGameTest
    static void houseLightsGiveNightVision(GameTestHelper helper) {
        ServerPlayer crawler = MockCrawlers.join(helper);
        crawler.setItemSlot(EquipmentSlot.HEAD, Enchanted.with(helper, Items.IRON_HELMET, "house_lights", 1));
        helper.succeedWhen(() -> helper.assertTrue(crawler.hasEffect(MobEffects.NIGHT_VISION), "no night vision"));
    }

    @CrawlGameTest
    static void reboundHurtsAndThrowsBackTheAttacker(GameTestHelper helper) {
        ServerPlayer crawler = MockCrawlers.join(helper);
        crawler.setItemSlot(EquipmentSlot.CHEST, Enchanted.with(helper, Items.IRON_CHESTPLATE, "rebound", 1));
        Mob attacker = husk(helper, 4, 4);
        struckBy(helper, attacker, crawler);
        helper.assertTrue(attacker.getHealth() < attacker.getMaxHealth(), "the attacker is unhurt");
        helper.assertTrue(attacker.getDeltaMovement().x > 0.5, "the attacker moves at " + attacker.getDeltaMovement());
        helper.succeed();
    }

    @CrawlGameTest
    static void plotArmourSometimesGrantsExtraHearts(GameTestHelper helper) {
        ServerPlayer crawler = MockCrawlers.join(helper);
        crawler.setItemSlot(EquipmentSlot.CHEST, Enchanted.with(helper, Items.IRON_CHESTPLATE, "plot_armour", 1));
        Mob attacker = husk(helper, 4, 4);
        int hits = 0;
        while (crawler.getAbsorptionAmount() == 0 && hits < 200) {
            struckBy(helper, attacker, crawler);
            hits++;
        }
        helper.assertTrue(crawler.getAbsorptionAmount() > 0, "no extra hearts after " + hits + " hits");
        helper.succeed();
    }

    @CrawlGameTest
    static void noShoesPolicyPaysOnlyBarefoot(GameTestHelper helper) {
        ServerPlayer crawler = MockCrawlers.join(helper);
        double damage = crawler.getAttributeValue(Attributes.ATTACK_DAMAGE);
        double speed = crawler.getAttributeValue(Attributes.MOVEMENT_SPEED);
        crawler.setItemSlot(EquipmentSlot.LEGS, Enchanted.with(helper, Items.IRON_LEGGINGS, "no_shoes_policy", 1));
        helper.startSequence()
                .thenWaitUntil(() -> {
                    helper.assertTrue(crawler.getAttributeValue(Attributes.ATTACK_DAMAGE) > damage + 1, "hits no harder barefoot");
                    helper.assertTrue(crawler.getAttributeValue(Attributes.MOVEMENT_SPEED) > speed * 1.1, "runs no faster barefoot");
                })
                .thenExecute(() -> {
                    crawler.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.IRON_BOOTS));
                    crawler.snapTo(crawler.position().add(1, 0, 0));
                })
                .thenWaitUntil(() -> {
                    helper.assertValueEqual(crawler.getAttributeValue(Attributes.ATTACK_DAMAGE), damage, "damage in boots");
                    helper.assertValueEqual(crawler.getAttributeValue(Attributes.MOVEMENT_SPEED), speed, "speed in boots");
                })
                .thenSucceed();
    }

    @CrawlGameTest
    static void footingWeakensAPush(GameTestHelper helper) {
        ServerPlayer crawler = MockCrawlers.join(helper);
        double before = strengthOfPush(helper, crawler);
        crawler.setItemSlot(EquipmentSlot.FEET, Enchanted.with(helper, Items.LEATHER_BOOTS, "footing", 2));
        helper.succeedWhen(() -> {
            double after = strengthOfPush(helper, crawler);
            helper.assertTrue(after < before / 2, "pushed at " + after + " instead of " + before);
        });
    }

    @CrawlGameTest
    static void springHeelsJumpHigherAndLandSofter(GameTestHelper helper) {
        ServerPlayer crawler = MockCrawlers.join(helper);
        crawler.jumpFromGround();
        double jump = crawler.getDeltaMovement().y;
        crawler.setItemSlot(EquipmentSlot.FEET, Enchanted.with(helper, Items.LEATHER_BOOTS, "spring_heels", 1));
        helper.succeedWhen(() -> {
            crawler.jumpFromGround();
            helper.assertTrue(crawler.getDeltaMovement().y > jump + 0.05, "jumps no higher");
            crawler.setHealth(crawler.getMaxHealth());
            crawler.causeFallDamage(6, 1, helper.getLevel().damageSources().fall());
            helper.assertValueEqual(crawler.getHealth(), crawler.getMaxHealth(), "health after falling six blocks");
        });
    }

    @CrawlGameTest
    static void exitStrategySpeedsUpWhoeverIsHit(GameTestHelper helper) {
        ServerPlayer crawler = MockCrawlers.join(helper);
        crawler.setItemSlot(EquipmentSlot.FEET, Enchanted.with(helper, Items.LEATHER_BOOTS, "exit_strategy", 1));
        helper.assertFalse(crawler.hasEffect(MobEffects.SPEED), "fast before the hit");
        struckBy(helper, husk(helper, 4, 4), crawler);
        helper.assertTrue(crawler.hasEffect(MobEffects.SPEED), "not fast after the hit");
        helper.succeed();
    }

    @CrawlGameTest
    static void everyCrawlEnchantmentHasANameAndADescription(GameTestHelper helper) {
        List<String> missing = helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).listElementIds()
                .map(key -> key.identifier()).filter(id -> id.getNamespace().equals(CrawlMode.MOD_ID))
                .map(id -> id.toLanguageKey("enchantment"))
                .filter(key -> !Language.getInstance().has(key) || !Language.getInstance().has(key + ".desc")).toList();
        helper.assertValueEqual(missing, List.of(), "enchantments without a name or description");
        helper.succeed();
    }

    @CrawlGameTest
    static void theTooltipExplainsEachEnchantmentBelowItsName(GameTestHelper helper) {
        ItemStack sword = Enchanted.with(helper, Items.IRON_SWORD, "weeping", 2);
        sword.enchant(Enchanted.of(helper, "spoilsport"), 1);
        List<String> lines = sword.getTooltipLines(Item.TooltipContext.of(helper.getLevel()), null, TooltipFlag.NORMAL).stream()
                .map(Component::getString).toList();
        helper.assertValueEqual(lines.get(lines.indexOf("Weeping II") + 1), " Opens a wound that keeps hurting after the hit.", "line");
        helper.assertValueEqual(lines.get(lines.indexOf("Spoilsport I") + 1), " What you hit cannot heal for a while.", "line");
        helper.succeed();
    }
}
