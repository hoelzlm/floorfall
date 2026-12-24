package dev.crawlmode.gametest;

import dev.crawlmode.arms.Arms;
import dev.crawlmode.arms.TrinketSlot;
import dev.crawlmode.engine.Clock;
import dev.crawlmode.engine.arms.Arsenal;
import dev.crawlmode.engine.arms.Trinket;
import dev.crawlmode.network.TakeOffTrinketPayload;
import dev.crawlmode.npc.CrawlPet;
import dev.crawlmode.npc.NpcTypes;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

final class TrinketGameTests {
    private static final int SETTLED = Clock.ticks(Trinket.SETTLE_SECONDS) + 5;
    private static final int LONG = 400;
    private static final int FIRST_BAG_SLOT = 9;
    private static final List<String> ALL = Arsenal.shipped().trinkets().stream().map(Trinket::id).toList();

    private TrinketGameTests() {}

    private static void putOn(ServerPlayer crawler, String trinket) {
        crawler.setItemInHand(InteractionHand.MAIN_HAND, ArmsBench.stack(trinket));
        ArmsBench.use(crawler);
    }

    private static ServerPlayer wearing(GameTestHelper helper, String trinket) {
        ServerPlayer crawler = MockCrawlers.join(helper);
        putOn(crawler, trinket);
        return crawler;
    }

    private static boolean isReady(ServerPlayer crawler) {
        return !crawler.getCooldowns().isOnCooldown(TrinketSlot.worn(crawler));
    }

    private static int trinketsCarried(ServerPlayer crawler) {
        return ALL.stream().mapToInt(id -> crawler.getInventory().countItem(ArmsBench.stack(id).getItem())).sum();
    }

    @CrawlGameTest
    static void onlyOneTrinketIsWornAndNoneIsLostOrDoubled(GameTestHelper helper) {
        ServerPlayer crawler = MockCrawlers.join(helper);
        int bag = FIRST_BAG_SLOT;
        for (String trinket : ALL) {
            ItemStack worn = TrinketSlot.worn(crawler).copy();
            putOn(crawler, trinket);
            helper.assertTrue(TrinketSlot.worn(crawler).is(ArmsBench.stack(trinket).getItem()), trinket + " is not worn");
            helper.assertValueEqual(TrinketSlot.worn(crawler).getCount(), 1, "trinkets worn");
            helper.assertTrue(ItemStack.matches(crawler.getMainHandItem(), worn), "the one before did not come back");
            crawler.getInventory().setItem(bag++, crawler.getMainHandItem().copy());
            crawler.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        }
        helper.assertValueEqual(trinketsCarried(crawler), ALL.size() - 1, "trinkets carried besides the worn one");
        crawler.connection.handleCustomPayload(new ServerboundCustomPayloadPacket(new TakeOffTrinketPayload()));
        crawler.connection.handleCustomPayload(new ServerboundCustomPayloadPacket(new TakeOffTrinketPayload()));
        helper.assertTrue(TrinketSlot.worn(crawler).isEmpty(), "still worn");
        helper.assertValueEqual(trinketsCarried(crawler), ALL.size(), "trinkets after taking the last one off twice");
        helper.succeed();
    }

    @CrawlGameTest
    static void aTrinketInTheHandsOrTheBagDoesNothing(GameTestHelper helper) {
        ServerPlayer crawler = MockCrawlers.join(helper);
        crawler.setItemInHand(InteractionHand.OFF_HAND, ArmsBench.stack("rear_view_mirror"));
        crawler.getInventory().add(ArmsBench.stack("rear_view_mirror"));
        Mob behind = ArmsBench.monster(helper, 0, 4);
        ArmsBench.strikeBack(crawler, behind, 10);
        helper.assertValueEqual(crawler.getHealth(), 10.0F, "health after a blow of 10 from behind");
        helper.succeed();
    }

    @CrawlGameTest(maxTicks = LONG)
    static void aFreshlyWornTrinketHasToSettleAndSwappingDoesNotSpeedItUp(GameTestHelper helper) {
        ServerPlayer crawler = wearing(helper, "rear_view_mirror");
        Mob behind = ArmsBench.monster(helper, 0, 4);
        ArmsBench.strikeBack(crawler, behind, 10);
        helper.assertValueEqual(crawler.getHealth(), 10.0F, "health after a blow before it settled");
        helper.startSequence()
                .thenIdle(SETTLED)
                .thenExecute(() -> {
                    helper.assertTrue(isReady(crawler), "not settled");
                    putOn(crawler, "catchers_mitt");
                    putOn(crawler, "rear_view_mirror");
                    helper.assertFalse(isReady(crawler), "ready at once after swapping twice");
                })
                .thenSucceed();
    }

    @CrawlGameTest(maxTicks = LONG)
    static void theSlotAndItsCooldownSurviveARejoin(GameTestHelper helper) {
        ServerPlayer crawler = wearing(helper, "squeaky_toy");
        helper.startSequence()
                .thenIdle(SETTLED)
                .thenExecute(() -> crawler.setShiftKeyDown(true))
                .thenIdle(3)
                .thenExecute(() -> {
                    helper.assertFalse(isReady(crawler), "it did not squeak");
                    ServerPlayer back = MockCrawlers.rejoin(helper, crawler);
                    helper.assertTrue(TrinketSlot.worn(back).is(ArmsBench.stack("squeaky_toy").getItem()), "the trinket is gone");
                    helper.assertFalse(isReady(back), "leaving made it ready");
                    helper.assertValueEqual(trinketsCarried(back), 0, "trinkets in the bag");
                })
                .thenSucceed();
    }

    @CrawlGameTest
    static void aDeadCrawlerDropsTheTrinketOnce(GameTestHelper helper) {
        ServerPlayer crawler = wearing(helper, "perfect_record");
        crawler.hurtServer(crawler.level(), crawler.damageSources().magic(), 500);
        helper.assertTrue(crawler.isDeadOrDying(), "still alive");
        helper.assertTrue(TrinketSlot.worn(crawler).isEmpty(), "worn by the dead");
        long lying = crawler.level().getEntitiesOfClass(ItemEntity.class, crawler.getBoundingBox().inflate(6),
                item -> item.getItem().is(ArmsBench.stack("perfect_record").getItem())).size();
        helper.assertValueEqual(lying, 1L, "trinkets on the ground");
        helper.succeed();
    }

    @CrawlGameTest(maxTicks = LONG)
    static void theMittCatchesOneMissile(GameTestHelper helper) {
        ServerPlayer crawler = wearing(helper, "catchers_mitt");
        Mob archer = ArmsBench.monster(helper, 7, 4);
        helper.startSequence()
                .thenIdle(SETTLED)
                .thenExecute(() -> shoot(helper, archer, crawler))
                .thenWaitUntil(() -> helper.assertFalse(isReady(crawler), "nothing caught"))
                .thenExecute(() -> {
                    ArmsBench.assertUnhurt(helper, crawler);
                    shoot(helper, archer, crawler);
                })
                .thenWaitUntil(() -> helper.assertTrue(crawler.getHealth() < 20, "a second one caught at once"))
                .thenSucceed();
    }

    private static void shoot(GameTestHelper helper, Mob archer, ServerPlayer at) {
        Arrow arrow = new Arrow(helper.getLevel(), archer, new ItemStack(Items.ARROW), null);
        Vec3 from = archer.getEyePosition().add(-1, 0, 0);
        arrow.setPos(from);
        arrow.setDeltaMovement(at.getEyePosition().subtract(from).normalize().scale(1.5));
        helper.getLevel().addFreshEntity(arrow);
    }

    @CrawlGameTest(maxTicks = LONG)
    static void theMagnetPullsWhatIsInTheOpen(GameTestHelper helper) {
        ServerPlayer crawler = wearing(helper, "magnetic_personality");
        BlockPos.betweenClosed(4, 1, 6, 8, 4, 6).forEach(pos -> helper.setBlock(pos, Blocks.GLASS));
        ItemEntity walled = helper.spawnItem(Items.EMERALD, new Vec3(6.5, 1.1, 7.6));
        ItemEntity open = helper.spawnItem(Items.DIAMOND, new Vec3(7.5, 1.1, 2.5));
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(open.isRemoved() && crawler.getInventory().countItem(Items.DIAMOND) == 1, "not pulled"))
                .thenExecute(() -> helper.assertTrue(walled.isAlive() && helper.relativeVec(walled.position()).z > 7, "through the wall"))
                .thenSucceed();
    }

    @CrawlGameTest(maxTicks = LONG)
    static void theMirrorHalvesBlowsFromBehindAndShowsWhoComes(GameTestHelper helper) {
        ServerPlayer crawler = wearing(helper, "rear_view_mirror");
        Mob behind = ArmsBench.monster(helper, 0, 4);
        Mob ahead = ArmsBench.monster(helper, 5, 4);
        behind.setTarget(crawler);
        ahead.setTarget(crawler);
        helper.startSequence()
                .thenIdle(SETTLED)
                .thenWaitUntil(() -> helper.assertTrue(behind.hasEffect(MobEffects.GLOWING), "nobody seen"))
                .thenExecute(() -> {
                    helper.assertFalse(ahead.hasEffect(MobEffects.GLOWING), "the one ahead glows");
                    ArmsBench.strikeBack(crawler, behind, 8);
                    helper.assertValueEqual(crawler.getHealth(), 16.0F, "health after 8 from behind");
                    ArmsBench.strikeBack(crawler, ahead, 8);
                    helper.assertValueEqual(crawler.getHealth(), 8.0F, "health after 8 from ahead");
                })
                .thenSucceed();
    }

    @CrawlGameTest(maxTicks = LONG)
    static void theSqueakCallsWhoCanSeeIt(GameTestHelper helper) {
        ServerPlayer crawler = wearing(helper, "squeaky_toy");
        ServerPlayer companion = ArmsBench.companion(helper, 2.5, 1.5);
        BlockPos.betweenClosed(4, 1, 6, 8, 4, 6).forEach(pos -> helper.setBlock(pos, Blocks.GLASS));
        Mob seen = ArmsBench.monster(helper, 6, 3);
        Mob walled = ArmsBench.monster(helper, 7, 7);
        helper.startSequence()
                .thenIdle(SETTLED)
                .thenExecute(() -> {
                    seen.setTarget(companion);
                    walled.setTarget(companion);
                    crawler.setShiftKeyDown(true);
                })
                .thenIdle(3)
                .thenExecute(() -> {
                    helper.assertTrue(seen.getTarget() == crawler, "it did not come");
                    helper.assertTrue(walled.getTarget() == companion, "heard through the wall");
                    helper.assertFalse(isReady(crawler), "no cooldown");
                })
                .thenSucceed();
    }

    @CrawlGameTest(maxTicks = LONG)
    static void theWarrantyReplacesAWastedExplosiveButNotAUsedOne(GameTestHelper helper) {
        ServerPlayer crawler = wearing(helper, "extended_warranty");
        ArmsBench.turn(crawler, -90, 50);
        ItemStack fuse = ArmsBench.stack("extended_family");
        helper.startSequence()
                .thenIdle(SETTLED)
                .thenExecute(() -> {
                    crawler.getInventory().clearContent();
                    crawler.setItemInHand(InteractionHand.MAIN_HAND, fuse.copy());
                    ArmsBench.use(crawler);
                    crawler.snapTo(helper.absoluteVec(new Vec3(1.5, 1, 1.5)));
                    helper.assertValueEqual(crawler.getInventory().countItem(fuse.getItem()), 0, "in the bag after the throw");
                })
                .thenWaitUntil(() -> helper.assertValueEqual(crawler.getInventory().countItem(fuse.getItem()), 1, "in the bag"))
                .thenExecute(() -> helper.assertFalse(isReady(crawler), "no cooldown"))
                .thenIdle(30)
                .thenExecute(() -> helper.assertValueEqual(crawler.getInventory().countItem(fuse.getItem()), 1, "one for every piece"))
                .thenSucceed();
    }

    @CrawlGameTest(maxTicks = LONG)
    static void theWarrantyDoesNotCoverAHit(GameTestHelper helper) {
        ServerPlayer crawler = wearing(helper, "extended_warranty");
        Mob monster = ArmsBench.tough(ArmsBench.monster(helper, 5, 4));
        ArmsBench.turn(crawler, -90, 50);
        helper.startSequence()
                .thenIdle(SETTLED)
                .thenExecute(() -> {
                    crawler.setItemInHand(InteractionHand.MAIN_HAND, ArmsBench.stack("group_therapy"));
                    ArmsBench.use(crawler);
                })
                .thenWaitUntil(() -> ArmsBench.assertHurt(helper, List.of(monster)))
                .thenIdle(5)
                .thenExecute(() -> helper.assertValueEqual(
                        crawler.getInventory().countItem(ArmsBench.stack("group_therapy").getItem()), 0, "came back after a hit"))
                .thenSucceed();
    }

    @CrawlGameTest(maxTicks = LONG)
    static void overtimeShortensTheCooldownOfTheWeaponPerKill(GameTestHelper helper) {
        ServerPlayer crawler = wearing(helper, "overtime_card");
        ArmsBench.tough(ArmsBench.monster(helper, 4, 4));
        float[] left = new float[1];
        helper.startSequence()
                .thenIdle(SETTLED)
                .thenExecute(() -> {
                    crawler.setItemInHand(InteractionHand.MAIN_HAND, ArmsBench.stack("bellringer"));
                    ArmsBench.use(crawler);
                    helper.assertTrue(ArmsBench.coolsDown(crawler), "no cooldown to shorten");
                })
                .thenIdle(20)
                .thenExecute(() -> {
                    left[0] = crawler.level().getGameTime();
                    for (int i = 0; i < 3; i++) {
                        kill(crawler, ArmsBench.monster(helper, 6, 2));
                    }
                })
                .thenWaitUntil(() -> helper.assertFalse(ArmsBench.coolsDown(crawler), "still cooling down"))
                .thenExecute(() -> {
                    float waited = crawler.level().getGameTime() - left[0];
                    helper.assertTrue(waited > 5 && waited < 40, "ready " + waited + " ticks after three kills");
                })
                .thenSucceed();
    }

    private static void kill(ServerPlayer crawler, LivingEntity monster) {
        monster.hurtServer(crawler.level(), crawler.damageSources().playerAttack(crawler), 1000);
    }

    @CrawlGameTest(maxTicks = LONG)
    static void theInsurancePaysInCoinsUntilTheyRunOut(GameTestHelper helper) {
        ServerPlayer crawler = wearing(helper, "insurance_policy");
        Mob monster = ArmsBench.monster(helper, 5, 4);
        helper.startSequence()
                .thenIdle(SETTLED)
                .thenExecute(() -> {
                    crawler.getInventory().add(NpcTypes.COIN.toStack(9));
                    ArmsBench.strikeBack(crawler, monster, 10);
                    float covered = crawler.getHealth();
                    helper.assertTrue(covered > 13 && covered < 14, "health with cover " + covered);
                    helper.assertValueEqual(crawler.getInventory().countItem(NpcTypes.COIN.get()), 2, "coins left");
                    crawler.setHealth(20);
                    ArmsBench.strikeBack(crawler, monster, 10);
                    helper.assertValueEqual(crawler.getHealth(), 11.0F, "health with two coins");
                    crawler.setHealth(20);
                    ArmsBench.strikeBack(crawler, monster, 10);
                    helper.assertValueEqual(crawler.getHealth(), 10.0F, "health without a coin");
                })
                .thenSucceed();
    }

    @CrawlGameTest(maxTicks = LONG)
    static void theTreatPouchSendsThePet(GameTestHelper helper) {
        ServerPlayer crawler = wearing(helper, "treat_pouch");
        CrawlPet pet = (CrawlPet) helper.spawnWithNoFreeWill(NpcTypes.PET.get(), new BlockPos(3, 1, 6));
        pet.tame(crawler);
        Mob monster = ArmsBench.tough(ArmsBench.monster(helper, 7, 2));
        helper.startSequence()
                .thenIdle(SETTLED)
                .thenExecute(() -> {
                    ArmsBench.blow(crawler, monster);
                    float once = ArmsBench.lost(monster);
                    helper.assertTrue(once > 12, "lost only " + once);
                    helper.assertTrue(pet.distanceTo(monster) < 3, "the pet stayed " + pet.distanceTo(monster) + " away");
                    float blow = ArmsBench.blow(crawler, monster);
                    helper.assertTrue(blow < 11, "a second bite at once: " + blow);
                })
                .thenSucceed();
    }

    @CrawlGameTest(maxTicks = LONG)
    static void sprintingDropsPeelsThatTripMonstersOnly(GameTestHelper helper) {
        ServerPlayer crawler = wearing(helper, "banana_stand");
        Mob monster = ArmsBench.monster(helper, 6, 6);
        helper.startSequence()
                .thenIdle(SETTLED)
                .thenExecute(() -> helper.assertTrue(helper.getEntities(Arms.BANANA_PEEL.get()).isEmpty(), "a peel without a step"))
                .thenWaitUntil(() -> {
                    crawler.setSprinting(true);
                    crawler.setOnGround(true);
                    helper.assertFalse(helper.getEntities(Arms.BANANA_PEEL.get()).isEmpty(), "no peel");
                })
                .thenIdle(5)
                .thenExecute(() -> {
                    helper.assertFalse(crawler.hasEffect(Arms.DAZZLED), "slipped on the own peel");
                    monster.snapTo(helper.getEntities(Arms.BANANA_PEEL.get()).getFirst().position());
                })
                .thenWaitUntil(() -> helper.assertTrue(monster.hasEffect(Arms.DAZZLED), "nobody slips"))
                .thenSucceed();
    }

    @CrawlGameTest(maxTicks = LONG)
    static void theStrawIsQuickAndSharesWhatRestores(GameTestHelper helper) {
        ServerPlayer crawler = wearing(helper, "crazy_straw");
        ServerPlayer companion = ArmsBench.companion(helper, 4.5, 4.5);
        helper.startSequence()
                .thenIdle(SETTLED)
                .thenExecute(() -> {
                    crawler.setHealth(4);
                    companion.setHealth(4);
                    crawler.setItemInHand(InteractionHand.MAIN_HAND, ArmsBench.stack("red_rescue"));
                    ArmsBench.use(crawler);
                })
                .thenIdle(12)
                .thenExecute(() -> {
                    helper.assertTrue(crawler.getHealth() >= 14, "not drunk yet");
                    helper.assertTrue(companion.getHealth() >= 14, "not shared");
                    crawler.getCooldowns().removeCooldown(crawler.getCooldowns().getCooldownGroup(ArmsBench.stack("red_rescue")));
                    crawler.setItemInHand(InteractionHand.MAIN_HAND, ArmsBench.stack("stone_cold_sober"));
                    ArmsBench.use(crawler);
                })
                .thenIdle(12)
                .thenExecute(() -> {
                    helper.assertFalse(crawler.getActiveEffects().isEmpty(), "the second one was not drunk");
                    helper.assertTrue(companion.getActiveEffects().isEmpty(), "a friend was turned to stone");
                })
                .thenSucceed();
    }

    @CrawlGameTest(maxTicks = LONG)
    static void aPerfectRecordGrowsPerKillAndEndsWithAHit(GameTestHelper helper) {
        ServerPlayer crawler = wearing(helper, "perfect_record");
        Mob anvil = ArmsBench.tough(ArmsBench.monster(helper, 5, 4));
        helper.startSequence()
                .thenIdle(SETTLED)
                .thenExecute(() -> {
                    float plain = ArmsBench.blow(crawler, anvil);
                    for (int i = 0; i < 30; i++) {
                        kill(crawler, ArmsBench.monster(helper, 6, 2));
                    }
                    anvil.setHealth(anvil.getMaxHealth());
                    float best = ArmsBench.blow(crawler, anvil);
                    helper.assertTrue(best > plain * 1.3 && best < plain * 1.5, "after thirty kills " + best + ", before " + plain);
                    ArmsBench.strikeBack(crawler, anvil, 1);
                    helper.assertValueEqual(ArmsBench.blow(crawler, anvil), plain, "after a hit");
                })
                .thenSucceed();
    }

    @CrawlGameTest(maxTicks = LONG)
    static void thePogoSpringStompsAndBouncesOff(GameTestHelper helper) {
        ServerPlayer crawler = wearing(helper, "pogo_spring");
        Mob monster = ArmsBench.tough(ArmsBench.monster(helper, 5, 4));
        helper.startSequence()
                .thenIdle(SETTLED)
                .thenExecute(() -> {
                    crawler.snapTo(monster.position().add(0, monster.getBbHeight() + 0.1, 0));
                    crawler.fallDistance = 4;
                    crawler.doTick();
                    helper.assertTrue(ArmsBench.lost(monster) > 8, "stomped for " + ArmsBench.lost(monster));
                    helper.assertValueEqual(crawler.fallDistance, 0.0, "fall distance after the bounce");
                    helper.assertFalse(isReady(crawler), "no cooldown");
                })
                .thenSucceed();
    }

    @CrawlGameTest(maxTicks = LONG)
    static void aSpectatorsTrinketRests(GameTestHelper helper) {
        ServerPlayer crawler = wearing(helper, "squeaky_toy");
        Mob monster = ArmsBench.monster(helper, 5, 4);
        helper.startSequence()
                .thenIdle(SETTLED)
                .thenExecute(() -> {
                    crawler.setGameMode(GameType.SPECTATOR);
                    crawler.setShiftKeyDown(true);
                })
                .thenIdle(3)
                .thenExecute(() -> {
                    helper.assertTrue(crawler.isSpectator(), "no spectator");
                    helper.assertTrue(isReady(crawler), "a spectator squeaks");
                    helper.assertTrue(monster.getTarget() != crawler, "a spectator is hunted");
                })
                .thenSucceed();
    }
}
