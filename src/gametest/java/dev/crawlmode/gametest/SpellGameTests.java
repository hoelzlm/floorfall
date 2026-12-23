package dev.crawlmode.gametest;

import dev.crawlmode.combat.Targets;
import dev.crawlmode.engine.arms.Sight;
import dev.crawlmode.engine.boss.Bosses;
import dev.crawlmode.engine.faction.Rank;
import dev.crawlmode.engine.magic.KnownSpell;
import dev.crawlmode.engine.magic.Spellbook;
import dev.crawlmode.engine.progression.CharacterSheet;
import dev.crawlmode.magic.Magic;
import dev.crawlmode.network.AudiencePayload;
import dev.crawlmode.network.CastSpellPayload;
import dev.crawlmode.network.CharacterSheetPayload;
import dev.crawlmode.network.CycleSpellsPayload;
import dev.crawlmode.network.SpellbookPayload;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

final class SpellGameTests {
    private static final long VIEWERS_FOR_A_SPELL_KILL = 3500;
    private static final String ANY_BOSS = Bosses.MOB_TAG + "test";

    private SpellGameTests() {}

    private static long viewers(ServerPlayer crawler) {
        return MockCrawlers.received(crawler, AudiencePayload.class).getLast().view().orElseThrow().viewers();
    }

    private static FloorArena arena(GameTestHelper helper, String... spells) {
        FloorArena arena = FloorArena.enter(helper);
        for (String spell : spells) {
            read(arena.crawler(), spell);
        }
        return arena;
    }

    private static ItemStack read(ServerPlayer crawler, String spell) {
        ItemStack tome = new ItemStack(Magic.tome(spell));
        crawler.setItemInHand(InteractionHand.MAIN_HAND, tome);
        tome.use(crawler.level(), crawler, InteractionHand.MAIN_HAND);
        return crawler.getItemInHand(InteractionHand.MAIN_HAND);
    }

    private static void cast(ServerPlayer crawler) {
        crawler.connection.handleCustomPayload(new ServerboundCustomPayloadPacket(new CastSpellPayload()));
    }

    private static GameTestSequence cast(GameTestHelper helper, FloorArena arena) {
        return helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(arena.isAwake(), "the Floor does not tick yet"))
                .thenExecute(() -> cast(arena.crawler()));
    }

    private static Spellbook book(ServerPlayer crawler) {
        return MockCrawlers.received(crawler, SpellbookPayload.class).getLast().book().orElseThrow();
    }

    private static KnownSpell selected(ServerPlayer crawler) {
        return book(crawler).selected().orElseThrow();
    }

    private static CharacterSheet sheet(ServerPlayer crawler) {
        return MockCrawlers.received(crawler, CharacterSheetPayload.class).getLast().sheet().orElseThrow();
    }

    private static void assertHurt(GameTestHelper helper, LivingEntity monster) {
        helper.assertTrue(monster.getHealth() < monster.getMaxHealth(), "the monster is unhurt");
    }

    private static void assertUnhurt(GameTestHelper helper, LivingEntity bystander) {
        helper.assertValueEqual(bystander.getHealth(), bystander.getMaxHealth(), "health of " + bystander.getName().getString());
    }

    private static double distance(Entity one, Entity other) {
        return one.position().subtract(other.position()).horizontalDistance();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void aTomeTeachesOnceAndThenCountsAsPractice(GameTestHelper helper) {
        ServerPlayer crawler = MockCrawlers.join(helper);
        helper.assertValueEqual(read(crawler, "spite_bolt").getCount(), 1, "tomes left outside the Crawl");
        Crawls.apocalypse(helper.getLevel().getServer());
        helper.assertTrue(read(crawler, "spite_bolt").isEmpty(), "the tome was not used up");
        helper.assertValueEqual(selected(crawler).id(), "spite_bolt", "chosen Spell");
        helper.assertValueEqual(selected(crawler).rank(), 1, "rank");
        helper.assertTrue(read(crawler, "spite_bolt").isEmpty(), "the second tome was not used up");
        helper.assertValueEqual(book(crawler).spells().size(), 1, "known Spells");
        helper.assertValueEqual(selected(crawler).rank(), 2, "rank after a second tome");
        helper.succeed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void theClientsKeysChooseAndCast(GameTestHelper helper) {
        FloorArena arena = arena(helper, "spite_bolt", "lantern_moth");
        ServerPlayer crawler = arena.crawler();
        int mana = sheet(crawler).mana();
        crawler.connection.handleCustomPayload(new ServerboundCustomPayloadPacket(new CycleSpellsPayload(true)));
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertValueEqual(selected(crawler).id(), "lantern_moth", "chosen Spell"))
                .thenExecute(() -> cast(crawler))
                .thenWaitUntil(() -> helper.assertValueEqual(sheet(crawler).mana(), mana - 6, "Mana"))
                .thenExecute(() -> helper.assertTrue(selected(crawler).cooldownLeft() > 0, "the Spell is not cooling down"))
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void aSpellTakesTheFirstBodyOnItsLine(GameTestHelper helper) {
        FloorArena arena = arena(helper, "chain_gossip");
        Mob broad = arena.broadDummy(8.5, 6.5);
        Mob slender = arena.dummy(8.2, 6.5);
        helper.assertTrue(arena.crawler().distanceTo(slender) < arena.crawler().distanceTo(broad), "the slender one stands nearer");
        Optional<LivingEntity> aimed = Targets.aimedAt(arena.crawler(), List.of(slender, broad), 16, Sight.SPELL);
        helper.assertTrue(aimed.orElseThrow() == broad, "the bigger body is in front of the slender one");
        helper.succeed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void aBoltBendsTowardsAMonsterAndPassesACrawler(GameTestHelper helper) {
        FloorArena arena = arena(helper, "spite_bolt");
        ServerPlayer crawler = arena.crawler();
        ServerPlayer companion = arena.companion(4.5, 6.5);
        crawler.setYRot(-80);
        Mob monster = arena.dummy(6.5, 6.5);
        cast(helper, arena)
                .thenWaitUntil(() -> assertHurt(helper, monster))
                .thenExecute(() -> assertUnhurt(helper, companion))
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void lightningJumpsOnButSparesCrawlersAndPets(GameTestHelper helper) {
        FloorArena arena = arena(helper, "chain_gossip");
        ServerPlayer crawler = arena.crawler();
        ServerPlayer companion = arena.companion(5.5, 5.5);
        Wolf pet = arena.pet(5.5, 7.5);
        Mob first = arena.dummy(6.5, 6.5);
        Mob second = arena.dummy(6.5, 8.5);
        cast(helper, arena)
                .thenWaitUntil(() -> assertHurt(helper, second))
                .thenExecute(() -> {
                    assertUnhurt(helper, pet);
                    assertHurt(helper, first);
                    assertUnhurt(helper, companion);
                    assertUnhurt(helper, crawler);
                })
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void aSpellWithoutATargetGivesTheManaBack(GameTestHelper helper) {
        FloorArena arena = arena(helper, "chain_gossip");
        ServerPlayer crawler = arena.crawler();
        int mana = sheet(crawler).mana();
        cast(helper, arena)
                .thenIdle(5)
                .thenExecute(() -> {
                    helper.assertValueEqual(sheet(crawler).mana(), mana, "Mana");
                    helper.assertValueEqual(selected(crawler).cooldownLeft(), 0, "cooldown");
                    helper.assertValueEqual(selected(crawler).experience(), 0, "rank experience");
                })
                .thenSucceed();
    }

    private static void areaSpellHurtsMonstersOnly(GameTestHelper helper, String spell) {
        FloorArena arena = arena(helper, spell);
        ServerPlayer crawler = arena.crawler();
        ServerPlayer companion = arena.companion(5.5, 7.5);
        arena.set(5, 1, 2, Blocks.DECORATED_POT);
        arena.set(6, 1, 2, Blocks.GLASS);
        Map<BlockPos, BlockState> before = arena.blocks();
        Mob monster = arena.dummy(5.5, 6.5);
        cast(helper, arena)
                .thenWaitUntil(() -> assertHurt(helper, monster))
                .thenIdle(50)
                .thenExecute(() -> {
                    assertUnhurt(helper, companion);
                    assertUnhurt(helper, crawler);
                    helper.assertTrue(!companion.isOnFire() && !companion.hasEffect(MobEffects.SLOWNESS), "the companion suffers");
                    helper.assertValueEqual(arena.blocks(), before, "blocks");
                })
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void aCurtainOfFireBurnsMonstersOnly(GameTestHelper helper) {
        areaSpellHurtsMonstersOnly(helper, "curtain_call");
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void frostHurtsMonstersOnly(GameTestHelper helper) {
        areaSpellHurtsMonstersOnly(helper, "cold_reception");
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void fallingRocksHurtMonstersOnly(GameTestHelper helper) {
        areaSpellHurtsMonstersOnly(helper, "loose_ceiling");
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void frostSlowsABossLess(GameTestHelper helper) {
        FloorArena arena = arena(helper, "cold_reception");
        ServerPlayer crawler = arena.crawler();
        Mob monster = arena.dummy(5.5, 6.5);
        Mob boss = arena.dummy(4.5, 8.5);
        boss.addTag(ANY_BOSS);
        cast(helper, arena)
                .thenWaitUntil(() -> assertHurt(helper, boss))
                .thenExecute(() -> {
                    helper.assertValueEqual(monster.getEffect(MobEffects.SLOWNESS).getAmplifier(), 3, "Slowness of a monster");
                    helper.assertValueEqual(boss.getEffect(MobEffects.SLOWNESS).getAmplifier(), 0, "Slowness of a Boss");
                })
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void theBubbleKeepsMonstersAndMissilesOut(GameTestHelper helper) {
        FloorArena arena = arena(helper, "stubborn_bubble");
        ServerPlayer crawler = arena.crawler();
        Mob monster = arena.monster(4.5, 6.5);
        cast(helper, arena)
                .thenWaitUntil(() -> helper.assertTrue(distance(monster, crawler) > 2.8, "the monster is still inside"))
                .thenExecute(() -> {
                    Vec3 eye = monster.getEyePosition();
                    Arrow arrow = new Arrow(arena.level(), monster, new ItemStack(Items.ARROW), null);
                    arrow.setPos(eye);
                    Vec3 way = crawler.getEyePosition().subtract(eye);
                    arrow.shoot(way.x, way.y, way.z, 1.2F, 0);
                    arena.level().addFreshEntity(arrow);
                })
                .thenIdle(30)
                .thenExecute(() -> {
                    assertUnhurt(helper, crawler);
                    helper.assertTrue(arena.all(EntityTypes.ARROW).isEmpty(), "the arrow came through");
                })
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void aKindWordHealsCasterAndCompanion(GameTestHelper helper) {
        FloorArena arena = arena(helper, "kind_word");
        ServerPlayer crawler = arena.crawler();
        ServerPlayer companion = arena.companion(4.5, 7.5);
        crawler.setHealth(5);
        companion.setHealth(5);
        cast(helper, arena)
                .thenWaitUntil(() -> helper.assertTrue(crawler.getHealth() >= 12, "the caster has " + crawler.getHealth()))
                .thenExecute(() -> helper.assertTrue(companion.getHealth() >= 8.5F && companion.getHealth() < 12,
                        "the companion has " + companion.getHealth()))
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void skippingStopsAtAWall(GameTestHelper helper) {
        FloorArena arena = arena(helper, "skipstone");
        ServerPlayer crawler = arena.crawler();
        for (int z = 0; z <= 14; z++) {
            for (int y = 1; y < 7; y++) {
                arena.set(6, y, z, Blocks.GLASS);
            }
        }
        cast(helper, arena)
                .thenWaitUntil(() -> helper.assertTrue(arena.where(crawler).x > 5, "the caster did not skip"))
                .thenExecute(() -> {
                    helper.assertTrue(arena.where(crawler).x < 6, "the caster passed the wall");
                    helper.assertTrue(arena.level().noCollision(crawler), "the caster is stuck");
                })
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void theDrainPullsMonstersTogetherAndLeavesCrawlersAlone(GameTestHelper helper) {
        FloorArena arena = arena(helper, "drain_plug");
        ServerPlayer crawler = arena.crawler();
        ServerPlayer companion = arena.companion(5.5, 4.5);
        Vec3 stood = companion.position();
        Mob aimedAt = arena.monster(6.5, 6.5);
        Mob apart = arena.monster(6.5, 10.5);
        helper.assertTrue(distance(aimedAt, apart) > 3, "the monsters start together");
        cast(helper, arena)
                .thenWaitUntil(() -> helper.assertTrue(distance(aimedAt, apart) < 1.5, "the monsters are still apart"))
                .thenExecute(() -> helper.assertTrue(companion.position().distanceTo(stood) < 0.1, "the companion was pulled"))
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void aFrightenedMonsterRunsAndForgetsItsTarget(GameTestHelper helper) {
        FloorArena arena = arena(helper, "stage_fright");
        ServerPlayer crawler = arena.crawler();
        Mob monster = arena.monster(4.5, 6.5);
        monster.setTarget(crawler);
        cast(helper, arena)
                .thenWaitUntil(() -> helper.assertTrue(monster.hasEffect(Magic.STAGE_FRIGHT), "the monster is not frightened"))
                .thenWaitUntil(() -> helper.assertTrue(distance(monster, crawler) > 3, "the monster did not run"))
                .thenExecute(() -> {
                    monster.setTarget(crawler);
                    helper.assertTrue(monster.getTarget() == null, "the monster still has a target");
                    assertUnhurt(helper, crawler);
                })
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void houndsBiteMonstersNotCrawlersAndLeaveAgain(GameTestHelper helper) {
        FloorArena arena = arena(helper, "borrowed_hounds");
        ServerPlayer crawler = arena.crawler();
        ServerPlayer companion = arena.companion(4.5, 8.5);
        Mob monster = arena.dummy(6.5, 6.5);
        cast(helper, arena)
                .thenWaitUntil(() -> assertHurt(helper, monster))
                .thenExecute(() -> {
                    helper.assertValueEqual(arena.all(Magic.HOUND.get()).size(), 2, "hounds");
                    assertUnhurt(helper, companion);
                })
                .thenWaitUntil(() -> helper.assertTrue(arena.all(Magic.HOUND.get()).isEmpty(), "the hounds are still here"))
                .thenExecute(() -> assertUnhurt(helper, companion))
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void theMothLightsTheWayMarksMonstersAndTakesItsLightAlong(GameTestHelper helper) {
        FloorArena arena = arena(helper, "lantern_moth");
        ServerPlayer crawler = arena.crawler();
        Mob monster = arena.dummy(6.5, 6.5);
        Map<BlockPos, BlockState> before = arena.blocks();
        cast(helper, arena)
                .thenWaitUntil(() -> helper.assertTrue(monster.hasEffect(MobEffects.GLOWING), "the monster does not glow"))
                .thenExecute(() -> {
                    helper.assertTrue(arena.blocks().values().stream().anyMatch(state -> state.is(Blocks.LIGHT)), "it is dark");
                    arena.all(Magic.MOTH.get()).forEach(Entity::discard);
                    helper.assertValueEqual(arena.blocks(), before, "blocks");
                })
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void aKillWithASpellCountsForTheAudienceAndTheCaster(GameTestHelper helper) {
        FloorArena arena = arena(helper, "chain_gossip");
        ServerPlayer crawler = arena.crawler();
        crawler.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
        Mob monster = arena.dummy(6.5, 6.5);
        monster.addTag(Rank.SHAMAN.tag());
        monster.setHealth(1);
        long before = viewers(crawler);
        cast(helper, arena)
                .thenWaitUntil(() -> helper.assertTrue(monster.isDeadOrDying(), "the monster survived"))
                .thenExecute(() -> {
                    helper.assertValueEqual(viewers(crawler) - before, VIEWERS_FOR_A_SPELL_KILL, "viewers won by the kill");
                    helper.assertTrue(sheet(crawler).experience() > 0, "the caster got no experience");
                })
                .thenSucceed();
    }

    private static void theMothsLightGoesOutWhenItsCasterIsGone(GameTestHelper helper, Consumer<ServerPlayer> goAway) {
        FloorArena arena = arena(helper, "lantern_moth");
        Map<BlockPos, BlockState> before = arena.blocks();
        Crawls.skipTimer(helper.getLevel().getServer(), 5);
        cast(helper, arena)
                .thenWaitUntil(() -> helper.assertFalse(arena.blocks().equals(before), "it is dark"))
                .thenExecute(() -> goAway.accept(arena.crawler()))
                .thenExecute(() -> helper.assertTrue(arena.blocks().equals(before), "the light still shines"))
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void theMothsLightGoesOutWhenItsCasterDescends(GameTestHelper helper) {
        theMothsLightGoesOutWhenItsCasterIsGone(helper, Crawls::useStairwell);
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void theMothsLightGoesOutWhenItsCasterLeavesTheGame(GameTestHelper helper) {
        theMothsLightGoesOutWhenItsCasterIsGone(helper, MockCrawlers::leave);
    }

    private static void wall(FloorArena arena, int x) {
        for (int y = 1; y <= 7; y++) {
            for (int z = 0; z <= 14; z++) {
                arena.set(x, y, z, Blocks.STONE);
            }
        }
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void theMothMarksNothingBehindAWall(GameTestHelper helper) {
        FloorArena arena = arena(helper, "lantern_moth");
        wall(arena, 5);
        Mob seen = arena.dummy(4.5, 8.5);
        Mob hidden = arena.dummy(6.5, 6.5);
        cast(helper, arena)
                .thenWaitUntil(() -> helper.assertTrue(seen.hasEffect(MobEffects.GLOWING), "the monster does not glow"))
                .thenExecute(() -> helper.assertFalse(hidden.hasEffect(MobEffects.GLOWING), "the moth looked through the wall"))
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void theBubblePushesNothingBehindAWall(GameTestHelper helper) {
        FloorArena arena = arena(helper, "stubborn_bubble");
        wall(arena, 3);
        Mob near = arena.dummy(2.5, 8.5);
        Mob hidden = arena.dummy(4.5, 6.5);
        cast(helper, arena)
                .thenWaitUntil(() -> helper.assertTrue(near.getDeltaMovement().horizontalDistance() > 0.1, "nothing was pushed"))
                .thenExecute(() -> helper.assertValueEqual(hidden.getDeltaMovement().horizontalDistance(), 0.0, "push through the wall"))
                .thenSucceed();
    }
}
