package dev.crawlmode.gametest;

import static dev.crawlmode.gametest.SpellGameTests.ANY_BOSS;
import static dev.crawlmode.gametest.SpellGameTests.arena;
import static dev.crawlmode.gametest.SpellGameTests.assertHurt;
import static dev.crawlmode.gametest.SpellGameTests.assertUnhurt;
import static dev.crawlmode.gametest.SpellGameTests.cast;
import static dev.crawlmode.gametest.SpellGameTests.selected;

import dev.crawlmode.creature.Territory;
import dev.crawlmode.engine.boss.Lair;
import dev.crawlmode.engine.faction.Rank;
import dev.crawlmode.magic.CardboardColleague;
import dev.crawlmode.magic.Hexes;
import dev.crawlmode.magic.Magic;
import dev.crawlmode.magic.SpellZone;
import dev.crawlmode.magic.ZoneKind;
import dev.crawlmode.network.ChooseSpellPayload;
import dev.crawlmode.npc.CrawlNpc;
import dev.crawlmode.npc.NpcTypes;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

final class SpellShapeGameTests {
    private static final int LONG_ENOUGH = 40;
    private static final float A_PUNCH = 4;
    private static final float DOWN = 40;

    private SpellShapeGameTests() {}

    private static void hit(FloorArena arena, LivingEntity victim, float damage) {
        victim.damageCooldownTime = 0;
        victim.hurtServer(arena.level(), arena.level().damageSources().magic(), damage);
    }

    private static void punch(FloorArena arena, ServerPlayer by, LivingEntity victim) {
        victim.damageCooldownTime = 0;
        victim.hurtServer(arena.level(), arena.level().damageSources().playerAttack(by), A_PUNCH);
    }

    private static List<ZoneKind> lasting(FloorArena arena) {
        return arena.all(Magic.ZONE.get()).stream().filter(zone -> zone.life() >= LONG_ENOUGH).map(SpellZone::kind)
                .filter(kind -> kind != ZoneKind.SEAL).toList();
    }

    private static float lost(LivingEntity body) {
        return body.getMaxHealth() - body.getHealth();
    }

    private static void assertNear(GameTestHelper helper, double found, double expected, String what) {
        helper.assertTrue(Math.abs(found - expected) < 0.15, what + " is " + found + " instead of " + expected);
    }

    private static void assertRefused(GameTestHelper helper, ServerPlayer crawler) {
        helper.assertValueEqual(selected(crawler).cooldownLeft(), 0, "cooldown of a refused Spell");
    }

    private static void assertCast(GameTestHelper helper, ServerPlayer crawler) {
        helper.assertTrue(selected(crawler).cooldownLeft() > 0, "the Spell was not cast");
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void aBeamGoesThroughEverybodyAndFollowsTheCaster(GameTestHelper helper) {
        FloorArena arena = arena(helper, "long_story");
        ServerPlayer companion = arena.companion(4.5, 6.5);
        Mob first = arena.dummy(5.5, 6.5);
        Mob second = arena.dummy(7.5, 6.5);
        Mob aside = arena.dummy(2.5, 10.5);
        cast(helper, arena)
                .thenWaitUntil(() -> assertHurt(helper, second))
                .thenExecute(() -> {
                    assertHurt(helper, first);
                    assertUnhurt(helper, aside);
                    arena.look(arena.crawler(), 0, 0);
                })
                .thenWaitUntil(() -> assertHurt(helper, aside))
                .thenExecute(() -> assertUnhurt(helper, companion))
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void anOverdraftIsPaidInHeartsAndNeverKills(GameTestHelper helper) {
        FloorArena arena = arena(helper, "overdraft");
        ServerPlayer crawler = arena.crawler();
        ServerPlayer poor = arena.caster("overdraft");
        Mob monster = arena.broadDummy(8.5, 6.5);
        poor.setHealth(6);
        cast(helper, arena)
                .thenWaitUntil(() -> assertHurt(helper, monster))
                .thenExecute(() -> {
                    assertNear(helper, lost(crawler), 6, "health paid");
                    cast(poor);
                })
                .thenIdle(3)
                .thenExecute(() -> {
                    helper.assertValueEqual(poor.getHealth(), 6F, "health of a Crawler who cannot pay");
                    assertRefused(helper, poor);
                })
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void closingTimeEndsTheNearlyDeadButNoBoss(GameTestHelper helper) {
        FloorArena arena = arena(helper, "closing_time");
        Mob weak = arena.dummy(4.5, 4.5);
        Mob healthy = arena.dummy(4.5, 6.5);
        Mob boss = arena.boss(4.5, 8.5);
        SpellGameTests.wall(arena, 6);
        Mob hidden = arena.dummy(7.5, 6.5);
        List.of(weak, boss, hidden).forEach(monster -> monster.setHealth(5));
        cast(helper, arena)
                .thenWaitUntil(() -> helper.assertTrue(weak.isDeadOrDying(), "the weak monster is still here"))
                .thenExecute(() -> {
                    assertUnhurt(helper, healthy);
                    helper.assertValueEqual(boss.getHealth(), 5F, "health of the Boss");
                    helper.assertValueEqual(hidden.getHealth(), 5F, "health behind the wall");
                })
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void theCrowdShoutsAtWhatStandsAhead(GameTestHelper helper) {
        FloorArena arena = arena(helper, "crowd_work");
        Mob ahead = arena.dummy(5.5, 6.5);
        Mob behind = arena.dummy(0.7, 6.5);
        ServerPlayer companion = arena.companion(4.5, 7.5);
        cast(helper, arena)
                .thenWaitUntil(() -> assertHurt(helper, ahead))
                .thenExecute(() -> {
                    assertUnhurt(helper, behind);
                    assertUnhurt(helper, companion);
                })
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void aGustHurtsOnlyWhoeverMeetsAWall(GameTestHelper helper) {
        FloorArena arena = arena(helper, "exit_interview");
        for (int y = 1; y <= 4; y++) {
            for (int z = 0; z <= 6; z++) {
                arena.set(6, y, z, Blocks.STONE);
            }
        }
        Mob atTheWall = arena.monster(4.5, 5.8);
        Mob inTheOpen = arena.monster(5.5, 8.3);
        cast(helper, arena)
                .thenWaitUntil(() -> assertHurt(helper, atTheWall))
                .thenIdle(15)
                .thenExecute(() -> {
                    assertUnhurt(helper, inTheOpen);
                    helper.assertTrue(arena.where(inTheOpen).x > 7, "nobody was blown away");
                })
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void aThoughtComesBackFromTheWall(GameTestHelper helper) {
        FloorArena arena = arena(helper, "stray_thought");
        SpellGameTests.wall(arena, 7);
        Mob hidden = arena.dummy(9.5, 6.5);
        Mob behind = arena.broadDummy(0.8, 6.5);
        Map<BlockPos, BlockState> before = arena.blocks();
        cast(helper, arena)
                .thenWaitUntil(() -> assertHurt(helper, behind))
                .thenWaitUntil(() -> helper.assertTrue(arena.all(Magic.STRAY_THOUGHT.get()).isEmpty(), "it flies for ever"))
                .thenExecute(() -> {
                    assertUnhurt(helper, hidden);
                    assertUnhurt(helper, arena.crawler());
                    helper.assertValueEqual(arena.blocks(), before, "blocks");
                })
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void theCriticShootsAtWhatItSees(GameTestHelper helper) {
        FloorArena arena = arena(helper, "rented_critic");
        SpellGameTests.wall(arena, 8);
        ServerPlayer companion = arena.companion(4.5, 5.5);
        Mob seen = arena.dummy(6.5, 9.5);
        Mob hidden = arena.dummy(9.5, 6.5);
        cast(helper, arena)
                .thenWaitUntil(() -> helper.assertTrue(lost(seen) > 6, "the critic has nothing to say"))
                .thenExecute(() -> {
                    assertUnhurt(helper, hidden);
                    assertUnhurt(helper, companion);
                })
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void finePrintWaitsForAMonster(GameTestHelper helper) {
        FloorArena arena = arena(helper, "fine_print");
        ServerPlayer crawler = arena.crawler();
        arena.look(crawler, -90, DOWN);
        ServerPlayer companion = arena.companion(4.4, 6.5);
        Mob[] signer = new Mob[1];
        cast(helper, arena)
                .thenIdle(LONG_ENOUGH)
                .thenExecute(() -> {
                    assertCast(helper, crawler);
                    helper.assertValueEqual(lasting(arena), List.of(ZoneKind.PRINT), "Spells on the ground");
                    signer[0] = arena.dummy(4.4, 6.5);
                })
                .thenWaitUntil(() -> helper.assertTrue(signer[0] != null && lost(signer[0]) > 0, "nobody signed"))
                .thenExecute(() -> assertUnhurt(helper, companion))
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void gumHoldsMonstersAndABossLess(GameTestHelper helper) {
        FloorArena arena = arena(helper, "chewing_gum");
        ServerPlayer crawler = arena.crawler();
        Mob monster = arena.monster(10.5, 6.5);
        Mob boss = arena.monster(10.5, 8.5);
        boss.addTag(ANY_BOSS);
        cast(helper, arena)
                .thenWaitUntil(() -> assertCast(helper, crawler))
                .thenExecuteFor(LONG_ENOUGH, () -> List.of(monster, boss).forEach(stuck -> stuck.getNavigation()
                        .moveTo(crawler.getX(), crawler.getY(), stuck.getZ(), 1)))
                .thenExecute(() -> {
                    helper.assertTrue(arena.where(monster).x > 9.5, "the monster walked to " + arena.where(monster).x);
                    helper.assertTrue(arena.where(boss).x < 9.5, "the Boss is stuck at " + arena.where(boss).x);
                })
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void monstersFallForTheCardboardColleague(GameTestHelper helper) {
        FloorArena arena = arena(helper, "cardboard_colleague");
        ServerPlayer crawler = arena.crawler();
        Mob monster = arena.monster(5.5, 6.5);
        Mob boss = arena.monster(6.5, 9.5);
        boss.addTag(ANY_BOSS);
        monster.setTarget(crawler);
        boss.setTarget(crawler);
        cast(helper, arena)
                .thenWaitUntil(() -> helper.assertTrue(monster.getTarget() instanceof CardboardColleague, "nobody is fooled"))
                .thenExecute(() -> {
                    helper.assertTrue(boss.getTarget() == crawler, "the Boss was fooled");
                    CardboardColleague colleague = arena.all(Magic.COLLEAGUE.get()).getFirst();
                    punch(arena, crawler, colleague);
                    assertUnhurt(helper, colleague);
                    monster.setTarget(crawler);
                    helper.assertTrue(monster.getTarget() == colleague, "the monster looked away");
                })
                .thenWaitUntil(() -> helper.assertTrue(arena.all(Magic.COLLEAGUE.get()).stream().allMatch(one -> lost(one) > 0),
                        "the cardboard is as new"))
                .thenWaitUntil(() -> helper.assertTrue(arena.all(Magic.COLLEAGUE.get()).isEmpty(), "the cardboard stays for ever"))
                .thenSucceed();
    }

    private static void aTargetTakesMore(GameTestHelper helper, boolean isBoss, double more) {
        FloorArena arena = arena(helper, "open_season");
        Mob monster = isBoss ? arena.boss(6.5, 6.5) : arena.dummy(6.5, 6.5);
        cast(helper, arena)
                .thenWaitUntil(() -> assertCast(helper, arena.crawler()))
                .thenExecute(() -> {
                    hit(arena, monster, 10);
                    assertNear(helper, lost(monster), 10 * more, "harm");
                })
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void aMarkedMonsterTakesMoreFromEverybody(GameTestHelper helper) {
        aTargetTakesMore(helper, false, 1.3);
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void aMarkedBossTakesHalfAsMuchMore(GameTestHelper helper) {
        aTargetTakesMore(helper, true, 1.15);
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void timeStopsForMonstersAndShorterForABoss(GameTestHelper helper) {
        FloorArena arena = arena(helper, "smoke_break");
        ServerPlayer crawler = arena.crawler();
        Mob monster = arena.monster(7.5, 4.5);
        Mob boss = arena.monster(7.5, 8.5);
        boss.addTag(ANY_BOSS);
        Vec3[] stood = new Vec3[1];
        cast(helper, arena)
                .thenWaitUntil(() -> assertCast(helper, crawler))
                .thenExecute(() -> stood[0] = monster.position())
                .thenExecuteFor(35, () -> List.of(monster, boss).forEach(body -> body.getNavigation()
                        .moveTo(crawler.getX(), crawler.getY(), crawler.getZ(), 1)))
                .thenExecute(() -> {
                    helper.assertValueEqual(monster.position(), stood[0], "place of the paused monster");
                    helper.assertTrue(arena.where(boss).x < 7.2, "the Boss still waits");
                    hit(arena, monster, 3);
                    assertHurt(helper, monster);
                })
                .thenWaitUntil(() -> helper.assertTrue(arena.where(monster).x < 7.2 || !monster.position().equals(stood[0]),
                        "time stands still for ever"))
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void aChickenHarmsNobodyUntilItIsHurt(GameTestHelper helper) {
        FloorArena arena = arena(helper, "career_change");
        ServerPlayer crawler = arena.crawler();
        Mob monster = arena.monster(5.5, 6.5);
        cast(helper, arena)
                .thenWaitUntil(() -> helper.assertTrue(Hexes.looksLikeAChicken(monster), "it is no chicken"))
                .thenExecute(() -> {
                    monster.setTarget(crawler);
                    helper.assertTrue(monster.getTarget() == null, "the chicken has a target");
                    monster.doHurtTarget(arena.level(), crawler);
                    assertUnhurt(helper, crawler);
                    hit(arena, monster, 1);
                    helper.assertFalse(Hexes.looksLikeAChicken(monster), "it is still a chicken");
                    monster.setTarget(crawler);
                    helper.assertTrue(monster.getTarget() == crawler, "it forgot its old job");
                })
                .thenSucceed();
    }

    private static void aBossRefuses(GameTestHelper helper, String spell) {
        FloorArena arena = arena(helper, spell);
        Mob boss = arena.boss(5.5, 6.5);
        Vec3 stood = boss.position();
        cast(helper, arena)
                .thenIdle(5)
                .thenExecute(() -> {
                    assertRefused(helper, arena.crawler());
                    helper.assertValueEqual(boss.position(), stood, "place of the Boss");
                })
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void noBossBecomesAChicken(GameTestHelper helper) {
        aBossRefuses(helper, "career_change");
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void noBossIsTakenOver(GameTestHelper helper) {
        aBossRefuses(helper, "hostile_takeover");
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void noBossGivesUpItsChair(GameTestHelper helper) {
        aBossRefuses(helper, "musical_chairs");
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void aHiredMonsterFightsTheOthersForTheCaster(GameTestHelper helper) {
        FloorArena arena = arena(helper, "hostile_takeover");
        ServerPlayer crawler = arena.crawler();
        Mob hired = arena.monster(5.5, 6.5);
        Mob rival = arena.dummy(8.5, 6.5);
        rival.addTag(Rank.SHAMAN.tag());
        rival.setHealth(1);
        cast(helper, arena)
                .thenWaitUntil(() -> helper.assertTrue(hired.getTarget() == rival, "the monster does not work"))
                .thenExecute(() -> {
                    hired.doHurtTarget(arena.level(), crawler);
                    assertUnhurt(helper, crawler);
                    hired.setTarget(crawler);
                    helper.assertTrue(hired.getTarget() != crawler, "the monster turned on its employer");
                })
                .thenWaitUntil(() -> helper.assertTrue(rival.isDeadOrDying(), "the rival is still alive"))
                .thenWaitUntil(() -> helper.assertTrue(SpellGameTests.sheet(crawler).experience() > 0, "the caster got no experience"))
                .thenWaitUntil(() -> {
                    hired.setTarget(crawler);
                    helper.assertTrue(hired.getTarget() == crawler, "the contract never ends");
                })
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void aGroupSharesItsHarm(GameTestHelper helper) {
        FloorArena arena = arena(helper, "group_rate");
        Mob first = arena.dummy(6.5, 6.5);
        Mob second = arena.dummy(6.5, 8.5);
        Mob third = arena.dummy(6.5, 4.5);
        Mob boss = arena.boss(7.5, 7.5);
        cast(helper, arena)
                .thenWaitUntil(() -> assertCast(helper, arena.crawler()))
                .thenExecute(() -> {
                    hit(arena, first, 10);
                    assertNear(helper, lost(first), 10, "harm of the first");
                    assertNear(helper, lost(second), 3.5, "harm of the second");
                    assertNear(helper, lost(third), 3.5, "harm of the third");
                    assertUnhurt(helper, boss);
                })
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void aColdSpreadsToWhoeverStandsClose(GameTestHelper helper) {
        FloorArena arena = arena(helper, "office_cold");
        SpellGameTests.wall(arena, 8);
        ServerPlayer companion = arena.companion(5.5, 7.5);
        Mob first = arena.dummy(6.5, 6.5);
        Mob second = arena.dummy(6.5, 8.3);
        Mob third = arena.dummy(6.5, 10.1);
        Mob hidden = arena.dummy(9.4, 6.5);
        Mob far = arena.dummy(6.5, 1.5);
        cast(helper, arena)
                .thenWaitUntil(() -> assertHurt(helper, third))
                .thenWaitUntil(() -> helper.assertTrue(arena.all(Magic.ZONE.get()).isEmpty(), "the cold never ends"))
                .thenExecute(() -> {
                    assertHurt(helper, first);
                    assertHurt(helper, second);
                    assertUnhurt(helper, hidden);
                    assertUnhurt(helper, far);
                    assertUnhurt(helper, companion);
                })
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void anElevatorGoesUpAndComesDownHard(GameTestHelper helper) {
        FloorArena arena = arena(helper, "elevator_pitch");
        Mob rider = arena.monster(8.5, 6.5);
        Mob boss = arena.boss(8.5, 8.5);
        cast(helper, arena)
                .thenWaitUntil(() -> helper.assertTrue(arena.where(rider).y > 2.5, "the elevator does not move"))
                .thenExecute(() -> {
                    assertUnhurt(helper, rider);
                    helper.assertFalse(boss.hasEffect(MobEffects.LEVITATION), "the Boss was lifted");
                })
                .thenWaitUntil(() -> assertHurt(helper, rider))
                .thenExecute(() -> helper.assertTrue(arena.where(rider).y < 1.6, "it was hurt in the air"))
                .thenWaitUntil(() -> assertHurt(helper, boss))
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void casterAndMonsterTradePlaces(GameTestHelper helper) {
        FloorArena arena = arena(helper, "musical_chairs");
        ServerPlayer crawler = arena.crawler();
        Mob monster = arena.dummy(8.5, 6.5);
        Vec3 mine = crawler.position();
        Vec3 theirs = monster.position();
        cast(helper, arena)
                .thenWaitUntil(() -> helper.assertTrue(crawler.position().distanceTo(theirs) < 0.1, "the caster did not move"))
                .thenExecute(() -> helper.assertTrue(monster.position().distanceTo(mine) < 0.1, "the monster did not move"))
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void aGuardIsNotSwappedOutOfItsLair(GameTestHelper helper) {
        FloorArena arena = arena(helper, "musical_chairs");
        Mob guard = arena.dummy(8.5, 6.5);
        int x = guard.getBlockX();
        int z = guard.getBlockZ();
        Territory.bindTo(guard, new Lair(x - 2, z - 6, x + 6, z + 8));
        refusesToTrade(helper, arena, guard);
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void aRidingMonsterKeepsItsSeat(GameTestHelper helper) {
        FloorArena arena = arena(helper, "musical_chairs");
        Mob rider = arena.dummy(8.5, 6.5);
        Entity seat = EntityTypes.MINECART.create(arena.level(), EntitySpawnReason.COMMAND);
        seat.setPos(rider.position());
        arena.level().addFreshEntity(seat);
        rider.startRiding(seat, true, false);
        refusesToTrade(helper, arena, rider);
    }

    private static void refusesToTrade(GameTestHelper helper, FloorArena arena, Mob monster) {
        ServerPlayer crawler = arena.crawler();
        Vec3 mine = crawler.position();
        cast(helper, arena)
                .thenIdle(5)
                .thenExecute(() -> {
                    assertRefused(helper, crawler);
                    helper.assertTrue(crawler.position().distanceTo(mine) < 0.1, "the caster moved");
                })
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void aMissileGoesBackToItsShooter(GameTestHelper helper) {
        FloorArena arena = arena(helper, "no_refunds");
        ServerPlayer crawler = arena.crawler();
        Mob shooter = arena.dummy(9.5, 6.5);
        cast(helper, arena)
                .thenWaitUntil(() -> assertCast(helper, crawler))
                .thenExecute(() -> {
                    Arrow arrow = new Arrow(arena.level(), shooter, new ItemStack(Items.ARROW), null);
                    Vec3 way = crawler.getEyePosition().subtract(shooter.getEyePosition());
                    arrow.shoot(way.x, way.y, way.z, 1.2F, 0);
                    arena.level().addFreshEntity(arrow);
                })
                .thenWaitUntil(() -> assertHurt(helper, shooter))
                .thenExecute(() -> {
                    assertUnhurt(helper, crawler);
                    helper.assertTrue(arena.all(EntityTypes.ARROW).isEmpty(), "the arrow is still here");
                })
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void bubbleWrapTakesTheHarmAndPops(GameTestHelper helper) {
        FloorArena arena = arena(helper, "bubble_wrap");
        ServerPlayer crawler = arena.crawler();
        ServerPlayer companion = arena.companion(3.5, 9.5);
        Mob monster = arena.dummy(3.5, 6.5);
        cast(helper, arena)
                .thenWaitUntil(() -> assertNear(helper, companion.getAbsorptionAmount(), 8, "padding of the companion"))
                .thenExecute(() -> {
                    hit(arena, crawler, 8);
                    assertUnhurt(helper, crawler);
                })
                .thenWaitUntil(() -> helper.assertTrue(monster.getDeltaMovement().horizontalDistance() > 0.1, "nothing popped"))
                .thenIdle(2)
                .thenExecute(() -> helper.assertValueEqual(crawler.getAttributeValue(Attributes.MAX_ABSORPTION), 0.0, "room for padding"))
                .thenWaitUntil(() -> helper.assertValueEqual(companion.getAbsorptionAmount(), 0F, "padding after its time"))
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void monstersForgetACrawlerDuringTheBreak(GameTestHelper helper) {
        FloorArena arena = arena(helper, "commercial_break");
        ServerPlayer crawler = arena.crawler();
        Mob monster = arena.monster(12.5, 4.5);
        Mob boss = arena.monster(12.5, 8.5);
        boss.addTag(ANY_BOSS);
        monster.setTarget(crawler);
        boss.setTarget(crawler);
        cast(helper, arena)
                .thenWaitUntil(() -> helper.assertTrue(monster.getTarget() == null, "the monster remembers"))
                .thenExecute(() -> {
                    monster.setTarget(crawler);
                    helper.assertTrue(monster.getTarget() == null, "the monster found the Crawler again");
                    helper.assertTrue(boss.getTarget() == crawler, "the Boss forgot");
                    punch(arena, crawler, boss);
                    monster.setTarget(crawler);
                    helper.assertTrue(monster.getTarget() == crawler, "the break goes on after a hit");
                })
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void theRubberBandSnapsBackAndHeals(GameTestHelper helper) {
        FloorArena arena = arena(helper, "rubber_band");
        ServerPlayer crawler = arena.crawler();
        Vec3 pin = crawler.position();
        cast(helper, arena)
                .thenWaitUntil(() -> assertCast(helper, crawler))
                .thenExecute(() -> {
                    crawler.teleportTo(pin.x + 6, pin.y, pin.z);
                    MockCrawlers.arrive(crawler);
                    hit(arena, crawler, 10);
                })
                .thenWaitUntil(() -> helper.assertTrue(crawler.position().distanceTo(pin) < 0.1, "the band did not snap"))
                .thenExecute(() -> helper.assertTrue(crawler.getHealth() >= 14, "health is " + crawler.getHealth()))
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void paperCutsWhoeverComesClose(GameTestHelper helper) {
        FloorArena arena = arena(helper, "paper_cuts");
        ServerPlayer companion = arena.companion(3.5, 6.5);
        SpellGameTests.wall(arena, 1);
        Mob close = arena.dummy(3.5, 7.5);
        Mob hidden = arena.dummy(0.6, 6.5);
        Mob far = arena.dummy(8.5, 6.5);
        cast(helper, arena)
                .thenWaitUntil(() -> helper.assertTrue(lost(close) > 7, "one cut is not enough"))
                .thenExecute(() -> {
                    assertUnhurt(helper, companion);
                    assertUnhurt(helper, far);
                    assertUnhurt(helper, hidden);
                })
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void aSpotlessRecordWashesHarmOffAndKeepsItOff(GameTestHelper helper) {
        FloorArena arena = arena(helper, "spotless_record");
        ServerPlayer crawler = arena.crawler();
        ServerPlayer companion = arena.companion(4.5, 6.5);
        crawler.addEffect(new MobEffectInstance(MobEffects.WITHER, 400));
        crawler.addEffect(new MobEffectInstance(MobEffects.SPEED, 4000));
        companion.addEffect(new MobEffectInstance(MobEffects.POISON, 400));
        cast(helper, arena)
                .thenWaitUntil(() -> helper.assertFalse(companion.hasEffect(MobEffects.POISON), "the companion is poisoned"))
                .thenExecute(() -> {
                    helper.assertFalse(crawler.hasEffect(MobEffects.WITHER), "the caster withers");
                    helper.assertTrue(crawler.hasEffect(MobEffects.SPEED), "the good effect is gone too");
                    crawler.addEffect(new MobEffectInstance(MobEffects.POISON, 400));
                    helper.assertFalse(crawler.hasEffect(MobEffects.POISON), "poison sticks");
                })
                .thenWaitUntil(() -> helper.assertTrue(crawler.addEffect(new MobEffectInstance(MobEffects.POISON, 400)), "nothing ever sticks"))
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void noSpellTouchesCrawlersPetsNpcsOrBlocks(GameTestHelper helper) {
        FloorArena arena = arena(helper, "spite_bolt");
        ServerPlayer companion = arena.companion(4.5, 7.5);
        Wolf pet = arena.pet(4.5, 5.5);
        CrawlNpc npc = arena.place(NpcTypes.all().get(NpcTypes.NPCS.safeRoomTrader().id()).get()
                .create(arena.level(), EntitySpawnReason.EVENT), 5.5, 6.5);
        npc.setNoAi(true);
        Vec3 stood = npc.position();
        arena.set(6, 1, 4, Blocks.DECORATED_POT);
        arena.set(7, 1, 8, Blocks.GLASS);
        List.of(7.5, 9.5).forEach(x -> arena.broadDummy(x, 6.5));
        List<ServerPlayer> casters = Magic.rules().spells().stream().map(spell -> arena.caster(spell.id())).toList();
        Map<BlockPos, BlockState> before = arena.blocks();
        GameTestSequence show = cast(helper, arena);
        casters.forEach(caster -> show.thenExecute(() -> cast(caster)).thenIdle(4));
        show.thenIdle(4 * LONG_ENOUGH)
                .thenExecute(() -> {
                    assertUnhurt(helper, companion);
                    assertUnhurt(helper, pet);
                    assertUnhurt(helper, npc);
                    helper.assertTrue(companion.getActiveEffects().isEmpty() && npc.getActiveEffects().isEmpty(), "a bystander has an effect");
                    helper.assertValueEqual(npc.position(), stood, "place of the NPC");
                })
                .thenWaitUntil(() -> helper.assertValueEqual(arena.blocks().entrySet().stream()
                        .filter(block -> !block.getValue().is(Blocks.LIGHT) && !block.getValue().equals(before.get(block.getKey())))
                        .toList(), List.of(), "changed blocks"))
                .thenSucceed();
    }

    private static void everythingEndsWhenTheCasterIsGone(GameTestHelper helper, Consumer<ServerPlayer> goAway) {
        FloorArena arena = arena(helper, "rented_critic");
        List<ServerPlayer> casters = Stream.of("rented_critic", "fine_print", "cardboard_colleague", "smoke_break", "career_change",
                "hostile_takeover", "chewing_gum", "bubble_wrap", "stray_thought", "paper_cuts").map(arena::caster).toList();
        Mob monster = arena.monster(6.5, 6.5);
        Crawls.skipTimer(helper.getLevel().getServer(), 5);
        GameTestSequence show = cast(helper, arena);
        show.thenExecute(() -> casters.forEach(SpellGameTests::cast))
                .thenWaitUntil(() -> helper.assertTrue(Hexes.looksLikeAChicken(monster), "no Spell holds the monster"))
                .thenExecute(() -> {
                    helper.assertFalse(arena.all(Magic.COLLEAGUE.get()).isEmpty(), "nobody put the cardboard up");
                    casters.forEach(goAway);
                    goAway.accept(arena.crawler());
                    helper.assertValueEqual(arena.all(Magic.COLLEAGUE.get()).size() + arena.all(Magic.STRAY_THOUGHT.get()).size(), 0,
                            "things left behind");
                    helper.assertFalse(Hexes.looksLikeAChicken(monster), "the monster is still a chicken");
                    helper.assertFalse(Hexes.isTurned(monster), "the monster still works for somebody");
                    casters.forEach(caster -> helper.assertValueEqual(caster.getAttributeValue(Attributes.MAX_ABSORPTION), 0.0, "padding"));
                    helper.assertValueEqual(lasting(arena), List.of(), "Spells that go on");
                })
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void everySpellEndsWithTheDescent(GameTestHelper helper) {
        everythingEndsWhenTheCasterIsGone(helper, Crawls::useStairwell);
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void everySpellEndsWhenItsCasterLeavesTheGame(GameTestHelper helper) {
        everythingEndsWhenTheCasterIsGone(helper, MockCrawlers::leave);
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void theWheelChoosesASpellByItsName(GameTestHelper helper) {
        FloorArena arena = arena(helper, "spite_bolt", "fine_print", "paper_cuts");
        ServerPlayer crawler = arena.crawler();
        crawler.connection.handleCustomPayload(new ServerboundCustomPayloadPacket(new ChooseSpellPayload("paper_cuts")));
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertValueEqual(selected(crawler).id(), "paper_cuts", "chosen Spell"))
                .thenExecute(() -> crawler.connection.handleCustomPayload(
                        new ServerboundCustomPayloadPacket(new ChooseSpellPayload("no_such_spell"))))
                .thenIdle(3)
                .thenExecute(() -> helper.assertValueEqual(selected(crawler).id(), "paper_cuts", "chosen Spell"))
                .thenSucceed();
    }
}
