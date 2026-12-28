package dev.crawlmode.gametest;

import static dev.crawlmode.gametest.CreatureGameTests.PATIENCE;
import static dev.crawlmode.gametest.CreatureGameTests.crawler;
import static dev.crawlmode.gametest.CreatureGameTests.fights;
import static dev.crawlmode.gametest.CreatureGameTests.onlyAbilities;
import static dev.crawlmode.gametest.CreatureGameTests.spawn;
import static dev.crawlmode.gametest.CreatureGameTests.strikesFrom;

import dev.crawlmode.creature.AbilityPuddle;
import dev.crawlmode.creature.CrawlCreature;
import dev.crawlmode.creature.CreatureTypes;
import dev.crawlmode.engine.faction.Rank;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

final class FloorTwoCreatureGameTests {
    private static final String GRUBS = "mash_grubs";
    private static final String DINGOES = "dune_dingoes";
    private static final String WASPS = "rust_wasps";
    private static final String GRUBLING = "Grubling";
    private static final int CEILING = 6;

    private FloorTwoCreatureGameTests() {}

    private static List<CrawlCreature> named(GameTestHelper helper, String name) {
        return helper.getLevel().getEntitiesOfClass(CrawlCreature.class,
                new AABB(helper.absoluteVec(new Vec3(-1, 0, -1)), helper.absoluteVec(new Vec3(10, 9, 10))),
                creature -> creature.isAlive() && creature.getName().getString().equals(name));
    }

    private static boolean isRanked(LivingEntity creature) {
        return creature.entityTags().stream().anyMatch(tag -> tag.endsWith(":" + Rank.GRUNT.key()));
    }

    private static void sturdy(ServerPlayer crawler) {
        crawler.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, -1, 4));
    }

    @CrawlGameTest(maxTicks = PATIENCE)
    static void vatGrubFindsAndHurtsACrawler(GameTestHelper helper) {
        fights(helper, GRUBS, Rank.GRUNT);
    }

    @CrawlGameTest(maxTicks = PATIENCE)
    static void bloatedGrubFindsAndHurtsACrawler(GameTestHelper helper) {
        fights(helper, GRUBS, Rank.ELITE);
    }

    @CrawlGameTest(maxTicks = PATIENCE)
    static void pupaBrewerFindsAndHurtsACrawler(GameTestHelper helper) {
        fights(helper, GRUBS, Rank.SHAMAN);
    }

    @CrawlGameTest(maxTicks = PATIENCE)
    static void dingoRiderFindsAndHurtsACrawler(GameTestHelper helper) {
        fights(helper, DINGOES, Rank.GRUNT);
    }

    @CrawlGameTest(maxTicks = PATIENCE)
    static void dingoPackleaderFindsAndHurtsACrawler(GameTestHelper helper) {
        fights(helper, DINGOES, Rank.ELITE);
    }

    @CrawlGameTest(maxTicks = PATIENCE)
    static void dingoMysticFindsAndHurtsACrawler(GameTestHelper helper) {
        fights(helper, DINGOES, Rank.SHAMAN);
    }

    @CrawlGameTest(maxTicks = PATIENCE)
    static void rustWaspFindsAndHurtsACrawler(GameTestHelper helper) {
        fights(helper, WASPS, Rank.GRUNT);
    }

    @CrawlGameTest(maxTicks = PATIENCE)
    static void hornetMatronFindsAndHurtsACrawler(GameTestHelper helper) {
        fights(helper, WASPS, Rank.ELITE);
    }

    @CrawlGameTest(maxTicks = PATIENCE)
    static void venomCallerFindsAndHurtsACrawler(GameTestHelper helper) {
        fights(helper, WASPS, Rank.SHAMAN);
    }

    @CrawlGameTest(maxTicks = PATIENCE)
    static void aRidersChargeCarriesTheLanceIntoTheCrawler(GameTestHelper helper) {
        strikesFrom(helper, DINGOES, Rank.GRUNT, 7);
    }

    @CrawlGameTest(maxTicks = PATIENCE)
    static void aGeyserEruptsUnderTheCrawlersFeet(GameTestHelper helper) {
        strikesFrom(helper, DINGOES, Rank.SHAMAN, 7);
    }

    @CrawlGameTest(maxTicks = 1200)
    static void aGrubLeftAliveHatchesIntoAVatbornThatFights(GameTestHelper helper) {
        ServerPlayer crawler = crawler(helper);
        CrawlCreature grub = onlyAbilities(spawn(helper, GRUBS, Rank.GRUNT, 7, 4));
        helper.succeedWhen(() -> {
            helper.assertFalse(grub.isAlive(), "still a grub");
            List<CrawlCreature> hatched = named(helper, "Vatborn");
            helper.assertValueEqual(hatched.size(), 1, "Vatborn for one grub");
            helper.assertTrue(hatched.get(0).getMaxHealth() > grub.getMaxHealth(), "not worse than a grub");
            helper.assertTrue(isRanked(hatched.get(0)), "the kill of a hatched grub counts for nothing");
            helper.assertTrue(crawler.getHealth() < crawler.getMaxHealth(), "the Vatborn did no damage");
        });
    }

    @CrawlGameTest(maxTicks = 1500)
    static void aBrewerLaysAFewGrublingsWithoutReward(GameTestHelper helper) {
        sturdy(crawler(helper));
        CrawlCreature brewer = onlyAbilities(spawn(helper, GRUBS, Rank.SHAMAN, 7, 4));
        brewer.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0);
        helper.runAfterDelay(1300, () -> {
            List<CrawlCreature> young = named(helper, GRUBLING);
            helper.assertValueEqual(young.size(), 4, "grublings of one brewer");
            for (CrawlCreature grubling : young) {
                helper.assertFalse(isRanked(grubling), "a grubling counts as a kill");
                helper.assertValueEqual(grubling.getExperienceReward(helper.getLevel(), null), 0, "experience of a grubling");
            }
            helper.succeed();
        });
    }

    @CrawlGameTest
    static void aFallenRiderLeavesOneLooseDingoWithoutReward(GameTestHelper helper) {
        CrawlCreature rider = spawn(helper, DINGOES, Rank.GRUNT, 4, 4);
        rider.hurtServer(helper.getLevel(), helper.getLevel().damageSources().genericKill(), Float.MAX_VALUE);
        List<CrawlCreature> dingoes = named(helper, "Loose Dingo");
        helper.assertValueEqual(dingoes.size(), 1, "dingoes of one rider");
        helper.assertFalse(isRanked(dingoes.get(0)), "a loose dingo counts as a kill");
        dingoes.get(0).hurtServer(helper.getLevel(), helper.getLevel().damageSources().genericKill(), Float.MAX_VALUE);
        helper.assertValueEqual(named(helper, "Loose Dingo").size(), 0, "dingoes after the last one died");
        helper.succeed();
    }

    @CrawlGameTest(maxTicks = PATIENCE)
    static void waspsFlyBetweenFloorAndCeiling(GameTestHelper helper) {
        for (int x = 0; x < 9; x++) {
            for (int z = 0; z < 9; z++) {
                helper.setBlock(new BlockPos(x, CEILING, z), Blocks.GLASS);
            }
        }
        sturdy(crawler(helper));
        List<CrawlCreature> wasps = List.of(spawn(helper, WASPS, Rank.GRUNT, 6, 2), spawn(helper, WASPS, Rank.ELITE, 6, 4),
                spawn(helper, WASPS, Rank.SHAMAN, 6, 6));
        double[] highest = new double[wasps.size()];
        helper.onEachTick(() -> {
            for (int i = 0; i < highest.length; i++) {
                double feet = helper.relativeVec(wasps.get(i).position()).y;
                highest[i] = Math.max(highest[i], feet);
                helper.assertTrue(feet > 0.9 && feet + wasps.get(i).getBbHeight() <= CEILING + 0.01, "left the room at " + feet);
            }
        });
        helper.runAfterDelay(400, () -> {
            for (int i = 0; i < highest.length; i++) {
                helper.assertTrue(highest[i] > 1.5, wasps.get(i).getName().getString() + " did not take off");
            }
            helper.succeed();
        });
    }

    @CrawlGameTest(maxTicks = PATIENCE)
    static void anArrowGroundsAWaspForAWhile(GameTestHelper helper) {
        CrawlCreature wasp = spawn(helper, WASPS, Rank.GRUNT, 4, 4);
        helper.runAfterDelay(60, () -> {
            helper.assertFalse(wasp.isHelpless(), "grounded before it was hit");
            Arrow arrow = new Arrow(helper.getLevel(), wasp.getX(), wasp.getY(), wasp.getZ(), new ItemStack(Items.ARROW), null);
            wasp.hurtServer(helper.getLevel(), helper.getLevel().damageSources().arrow(arrow, null), 1);
            helper.assertTrue(wasp.isHelpless(), "still flying");
        });
        helper.runAfterDelay(100, () -> helper.assertTrue(wasp.onGround(), "did not fall"));
        helper.startSequence().thenIdle(160)
                .thenExecute(() -> helper.assertFalse(wasp.isHelpless(), "grounded for good"))
                .thenWaitUntil(() -> helper.assertFalse(wasp.onGround(), "never took off again"))
                .thenSucceed();
    }

    @CrawlGameTest(maxTicks = PATIENCE)
    static void aGroundedWaspStaysDownWhenItWantsToFlyOn(GameTestHelper helper) {
        CrawlCreature wasp = spawn(helper, WASPS, Rank.GRUNT, 4, 4);
        helper.runAfterDelay(60, () -> {
            Arrow arrow = new Arrow(helper.getLevel(), wasp.getX(), wasp.getY(), wasp.getZ(), new ItemStack(Items.ARROW), null);
            wasp.hurtServer(helper.getLevel(), helper.getLevel().damageSources().arrow(arrow, null), 1);
        });
        helper.startSequence().thenIdle(100)
                .thenExecuteFor(40, () -> {
                    helper.assertTrue(wasp.onGround(), "it left the ground");
                    wasp.getNavigation().moveTo(wasp.getX(), wasp.getY() + 3, wasp.getZ(), 1);
                })
                .thenSucceed();
    }

    @CrawlGameTest(maxTicks = PATIENCE)
    static void aWaspsDiveRustsArmour(GameTestHelper helper) {
        ServerPlayer crawler = crawler(helper);
        crawler.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
        onlyAbilities(spawn(helper, WASPS, Rank.GRUNT, 6, 4));
        helper.succeedWhen(() -> helper.assertTrue(crawler.getItemBySlot(EquipmentSlot.CHEST).getDamageValue() >= 6, "no rust"));
    }

    @CrawlGameTest(maxTicks = PATIENCE)
    static void aSwarmFollowsAndPoisonsTheCrawler(GameTestHelper helper) {
        ServerPlayer crawler = crawler(helper);
        onlyAbilities(spawn(helper, WASPS, Rank.SHAMAN, 7, 4));
        helper.succeedWhen(() -> helper.assertTrue(crawler.hasEffect(MobEffects.POISON), "not poisoned"));
    }

    @CrawlGameTest(maxTicks = PATIENCE)
    static void aLassoPullsTheCrawlerTowardsThePackleader(GameTestHelper helper) {
        ServerPlayer crawler = crawler(helper);
        CrawlCreature leader = onlyAbilities(spawn(helper, DINGOES, Rank.ELITE, 7, 4));
        Vec3 spot = leader.position();
        helper.onEachTick(() -> leader.setPos(spot));
        helper.succeedWhen(() -> helper.assertTrue(crawler.getDeltaMovement().x > 0.3, "not pulled"));
    }

    @CrawlGameTest(maxTicks = PATIENCE)
    static void spilledMashStaysOnTheGroundAndDriesUp(GameTestHelper helper) {
        crawler(helper);
        CrawlCreature brewer = onlyAbilities(spawn(helper, GRUBS, Rank.SHAMAN, 7, 4));
        AbilityPuddle[] seen = new AbilityPuddle[1];
        helper.succeedWhen(() -> {
            if (seen[0] == null) {
                helper.getEntities(CreatureTypes.PUDDLE.get()).stream().findFirst().ifPresent(puddle -> {
                    seen[0] = puddle;
                    brewer.discard();
                });
            }
            helper.assertTrue(seen[0] != null, "nothing spilled");
            helper.assertTrue(seen[0].isRemoved(), "still wet");
        });
    }

    @CrawlGameTest
    static void floorTwoCreaturesNeitherDespawnNorFightTheirOwn(GameTestHelper helper) {
        int x = 1;
        for (String faction : List.of(GRUBS, DINGOES, WASPS)) {
            CrawlCreature grunt = spawn(helper, faction, Rank.GRUNT, x, 1);
            CrawlCreature elite = spawn(helper, faction, Rank.ELITE, x, 4);
            CrawlCreature shaman = spawn(helper, faction, Rank.SHAMAN, x, 7);
            for (CrawlCreature creature : List.of(grunt, elite, shaman)) {
                helper.assertTrue(creature.isPersistenceRequired() && !creature.removeWhenFarAway(1.0e6), creature + " despawns");
            }
            grunt.setTarget(elite);
            helper.assertTrue(grunt.getTarget() == null, faction + " fights itself");
            x += 3;
        }
        helper.succeed();
    }
}
