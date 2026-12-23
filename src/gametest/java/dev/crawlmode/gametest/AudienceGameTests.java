package dev.crawlmode.gametest;

import dev.crawlmode.audience.SponsorCrate;
import dev.crawlmode.creature.CrawlCreature;
import dev.crawlmode.engine.audience.AudienceView;
import dev.crawlmode.engine.audience.Trend;
import dev.crawlmode.engine.faction.Rank;
import dev.crawlmode.network.AudiencePayload;
import dev.crawlmode.network.HostLinePayload;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

final class AudienceGameTests {
    private static final int START = 1000;
    private static final int KILL = 1000;
    private static final int NEW_WEAPON = 3000;
    private static final int EXPLOSION = 2500;
    private static final int KILLS_FOR_A_MILESTONE = 30;

    private AudienceGameTests() {}

    private static AudienceView view(ServerPlayer crawler) {
        return MockCrawlers.received(crawler, AudiencePayload.class).getLast().view().orElseThrow();
    }

    private static void kill(ServerPlayer crawler, DamageSource source) {
        ServerLevel level = crawler.level();
        Zombie zombie = EntityTypes.ZOMBIE.create(level, EntitySpawnReason.EVENT);
        zombie.setPos(crawler.position());
        level.addFreshEntity(zombie);
        zombie.hurtServer(level, source, Float.MAX_VALUE);
    }

    private static void killWith(ServerPlayer crawler, Item weapon) {
        crawler.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(weapon));
        kill(crawler, crawler.damageSources().playerAttack(crawler));
    }

    private static void reachTheFirstMilestone(ServerPlayer crawler) {
        crawler.setHealth(2);
        for (int i = 0; i < KILLS_FOR_A_MILESTONE; i++) {
            killWith(crawler, Items.STICK);
        }
        crawler.setHealth(crawler.getMaxHealth());
        crawler.getInventory().clearContent();
    }

    private static List<SponsorCrate> cratesNear(ServerPlayer crawler) {
        return crawler.level().getEntitiesOfClass(SponsorCrate.class, crawler.getBoundingBox().inflate(16));
    }

    private static int count(ServerPlayer crawler, Item item) {
        return crawler.getInventory().countItem(item);
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void killsReachTheAudienceWithTheirWeaponAndTheirStyle(GameTestHelper helper) {
        ServerPlayer crawler = MockCrawlers.join(helper);
        Crawls.apocalypse(helper.getLevel().getServer());
        helper.assertValueEqual(view(crawler).viewers(), (long) START, "viewers at the start");
        killWith(crawler, Items.STICK);
        helper.assertValueEqual(view(crawler).viewers(), (long) START + KILL + NEW_WEAPON, "viewers after a kill with a new weapon");
        helper.assertValueEqual(view(crawler).trend(), Trend.RISING, "trend");
        long before = view(crawler).viewers();
        kill(crawler, crawler.damageSources().explosion(crawler, crawler));
        helper.assertTrue(view(crawler).viewers() - before >= EXPLOSION, "the explosion won too few viewers");
        helper.succeed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void aSponsorCrateFallsNearTheCrawlerAndOnlyTheAddresseeOpensIt(GameTestHelper helper) {
        ServerPlayer crawler = MockCrawlers.join(helper);
        ServerPlayer companion = MockCrawlers.join(helper);
        Crawls.apocalypse(helper.getLevel().getServer());
        reachTheFirstMilestone(crawler);
        helper.assertTrue(MockCrawlers.received(crawler, HostLinePayload.class).stream().anyMatch(HostLinePayload::aside),
                "the Host said nothing about the milestone");
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertValueEqual(cratesNear(crawler).size(), 1, "crates near the Crawler"))
                .thenExecute(() -> helper.assertFalse(cratesNear(crawler).getFirst().onGround(), "the crate did not fall"))
                .thenWaitUntil(() -> helper.assertTrue(cratesNear(crawler).getFirst().onGround(), "the crate is still falling"))
                .thenExecute(() -> {
                    SponsorCrate crate = cratesNear(crawler).getFirst();
                    BlockPos at = crate.blockPosition();
                    helper.assertTrue(crate.level().noCollision(crate), "the crate is stuck in a block");
                    helper.assertFalse(crate.level().getBlockState(at.below()).isAir(), "no ground under the crate");
                    helper.assertTrue(crate.distanceTo(crawler) <= 10, "the crate is too far away");
                    crate.hurtServer(crawler.level(), crawler.damageSources().playerAttack(crawler), 100);
                    companion.interactOn(crate, InteractionHand.MAIN_HAND, Vec3.ZERO);
                    helper.assertFalse(crate.isRemoved(), "somebody else opened or broke the crate");
                    crawler.interactOn(crate, InteractionHand.MAIN_HAND, Vec3.ZERO);
                    helper.assertTrue(crate.isRemoved(), "the crate is still there");
                    helper.assertValueEqual(count(crawler, ArmsBench.stack("copper_loot_box").getItem()), 2,
                            "Loot Boxes, one of the crate and one for the Achievement of a first crate");
                    helper.assertValueEqual(count(crawler, ArmsBench.stack("red_rescue").getItem()), 2, "the sponsor's own gift");
                    helper.assertValueEqual(view(crawler).backers().getFirst().brand(), "Near Miss Mutual", "sponsor");
                })
                .thenIdle(60)
                .thenExecute(() -> helper.assertTrue(cratesNear(crawler).isEmpty(), "a second crate came"))
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void theAudienceLeavesTheEliminated(GameTestHelper helper) {
        ServerPlayer crawler = MockCrawlers.join(helper);
        Crawls.apocalypse(helper.getLevel().getServer());
        Crawls.die(crawler);
        helper.assertTrue(MockCrawlers.received(crawler, AudiencePayload.class).getLast().view().isEmpty(), "viewers still shown");
        helper.succeed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void aMonsterLeftBehindByAnotherWinsNoViewers(GameTestHelper helper) {
        ServerPlayer crawler = MockCrawlers.join(helper);
        Crawls.apocalypse(helper.getLevel().getServer());
        CrawlCreature rider = CreatureGameTests.spawn(helper, "dune_dingoes", Rank.GRUNT, 4, 4);
        rider.hurtServer(helper.getLevel(), helper.getLevel().damageSources().genericKill(), Float.MAX_VALUE);
        CrawlCreature loose = helper.getLevel().getEntitiesOfClass(CrawlCreature.class, rider.getBoundingBox().inflate(4), LivingEntity::isAlive)
                .getFirst();
        loose.hurtServer(helper.getLevel(), crawler.damageSources().playerAttack(crawler), Float.MAX_VALUE);
        helper.assertTrue(loose.isDeadOrDying(), "it survived");
        helper.assertValueEqual(view(crawler).viewers(), (long) START, "viewers");
        helper.succeed();
    }

    private static void aKillWithAThrownExplosiveIsAKillWithANewWeapon(GameTestHelper helper, String explosive) {
        FloorArena arena = FloorArena.enter(helper);
        ServerPlayer crawler = arena.crawler();
        crawler.setXRot(45);
        crawler.setPermanentlyInvulnerable(true);
        crawler.setItemInHand(InteractionHand.MAIN_HAND, ArmsBench.stack(explosive));
        Mob monster = arena.dummy(5, 6.5);
        monster.setHealth(1);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(arena.isAwake(), "the Floor does not tick yet"))
                .thenExecute(() -> ArmsBench.use(crawler))
                .thenWaitUntil(() -> helper.assertTrue(monster.isDeadOrDying(), "the monster is alive"))
                .thenWaitUntil(() -> helper.assertTrue(MockCrawlers.received(crawler, AudiencePayload.class).stream()
                        .flatMap(payload -> payload.view().stream()).map(AudienceView::viewers).toList()
                        .contains((long) START + KILL + EXPLOSION + NEW_WEAPON), "viewers after the kill: " + view(crawler).viewers()))
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void aJugOfFirewaterIsANewWeapon(GameTestHelper helper) {
        aKillWithAThrownExplosiveIsAKillWithANewWeapon(helper, "firewater_jug");
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void aChimneyBombIsANewWeapon(GameTestHelper helper) {
        aKillWithAThrownExplosiveIsAKillWithANewWeapon(helper, "chimney_bomb");
    }
}
