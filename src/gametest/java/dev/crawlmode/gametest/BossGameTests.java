package dev.crawlmode.gametest;

import dev.crawlmode.arms.Arms;
import dev.crawlmode.creature.BlindCreature;
import dev.crawlmode.creature.BossLook;
import dev.crawlmode.creature.CrawlCreature;
import dev.crawlmode.creature.CreatureTypes;
import dev.crawlmode.creature.FinaleProp;
import dev.crawlmode.creature.GroundMark;
import dev.crawlmode.creature.Territory;
import dev.crawlmode.engine.boss.Lair;
import dev.crawlmode.engine.faction.AbilityKind;
import dev.crawlmode.engine.rail.LuggageTag;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.vehicle.minecart.Minecart;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

final class BossGameTests {
    private static final int LONG = 6000;
    private static final int TOUGH = 100;
    private static final int WARLORD_HEALTH = 700;
    private static final int PROMISED_TO_GET_AWAY = 30;

    private BossGameTests() {}

    private static final class Fight {
        private final GameTestHelper helper;
        private final FloorArena arena;
        private final ServerPlayer crawler;
        private final Vec3 origin;
        private CrawlCreature boss;
        private boolean immortal = true;
        private double sunk;

        private Fight(GameTestHelper helper, String faction) {
            this.helper = helper;
            arena = FloorArena.enter(helper);
            crawler = arena.crawler();
            origin = Vec3.atLowerCornerOf(arena.origin());
            crawler.getAttribute(Attributes.MAX_HEALTH).setBaseValue(TOUGH);
            helper.onEachTick(() -> {
                if (immortal) {
                    crawler.setHealth(crawler.getMaxHealth());
                }
            });
            spawn(faction);
        }

        private void spawn(String faction) {
            CommandSourceStack source = arena.level().getServer().createCommandSourceStack().withLevel(arena.level())
                    .withPosition(origin.add(8.5, 1, 7.5));
            source.getServer().getCommands().performPrefixedCommand(source, "crawl spawn " + faction + " boss");
            List<CrawlCreature> found = arena.level().getEntitiesOfClass(CrawlCreature.class, crawler.getBoundingBox().inflate(14),
                    CrawlCreature::isBoss);
            helper.assertValueEqual(found.size(), 1, faction + " Bosses");
            boss = found.getFirst();
            int x = arena.origin().getX();
            int z = arena.origin().getZ();
            Territory.bindTo(boss, new Lair(x - 1, z - 1, x + 16, z + 16));
        }

        private GameTestSequence begin() {
            return helper.startSequence()
                    .thenWaitUntil(() -> helper.assertTrue(arena.isAwake(), "the Floor does not tick yet"));
        }

        private GameTestSequence fighting() {
            return begin().thenWaitUntil(() -> helper.assertTrue(is(BossLook.Mood.FIGHTING), "still " + boss.bossLook()));
        }

        private boolean is(BossLook.Mood mood) {
            return boss.bossLook().mood() == mood;
        }

        private boolean winds(AbilityKind kind) {
            return boss.isWindingUp() && boss.act().filter(kind::equals).isPresent();
        }

        private void hit(Entity victim, float damage) {
            victim.hurtServer(arena.level(), arena.level().damageSources().playerAttack(crawler), damage);
            if (victim instanceof CrawlCreature creature) {
                creature.damageCooldownTime = 0;
            }
        }

        private void stand(Vec3 at) {
            crawler.teleportTo(at.x, origin.y + 1 - sunk, at.z);
        }

        private void flood() {
            for (int x = 0; x <= 14; x++) {
                for (int z = 0; z <= 14; z++) {
                    boolean rim = x == 0 || x == 14 || z == 0 || z == 14;
                    arena.set(x, -1, z, Blocks.STONE);
                    arena.set(x, 0, z, rim ? Blocks.STONE : Blocks.WATER);
                }
            }
            sunk = 1;
        }

        private void leap() {
            crawler.teleportTo(crawler.getX(), origin.y + 2, crawler.getZ());
            crawler.setDeltaMovement(Vec3.ZERO);
            crawler.setOnGround(false);
        }

        private void standNearBoss(double away) {
            Vec3 centre = origin.add(7.5, 1, 7.5);
            Vec3 way = centre.subtract(boss.position()).multiply(1, 0, 1);
            stand(boss.position().add((way.length() < 0.5 ? new Vec3(1, 0, 0) : way.normalize()).scale(away)));
        }

        private List<CrawlCreature> others() {
            return arena.level().getEntitiesOfClass(CrawlCreature.class, boss.getBoundingBox().inflate(20),
                    other -> other != boss && other.isAlive());
        }

        private List<? extends GroundMark> marks(GroundMark.Form form) {
            return arena.level().getEntities(CreatureTypes.GROUND_MARK.get(), mark -> mark.form() == form);
        }

        private GameTestSequence until(GameTestSequence sequence, String missing, BooleanSupplier reached) {
            return sequence.thenWaitUntil(() -> helper.assertTrue(reached.getAsBoolean(), missing));
        }

        private void signature(AbilityKind kind, Consumer<GameTestSequence> rest) {
            rest.accept(until(fighting(), kind + " never comes", () -> winds(kind)));
        }

        private void disarm() {
            boss.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(0);
        }

        private void clearTheAir() {
            arena.all(CreatureTypes.MISSILE.get()).forEach(Entity::discard);
            arena.all(CreatureTypes.PUDDLE.get()).forEach(Entity::discard);
            crawler.removeAllEffects();
        }

        private AtomicReference<Vec3> pin() {
            AtomicReference<Vec3> spot = new AtomicReference<>();
            helper.onEachTick(() -> {
                if (spot.get() != null) {
                    crawler.teleportTo(spot.get().x, spot.get().y, spot.get().z);
                    crawler.setDeltaMovement(Vec3.ZERO);
                }
            });
            return spot;
        }

        private void bare() {
            clearTheAir();
            immortal = false;
            crawler.setHealth(crawler.getMaxHealth());
        }

        private boolean lostHealthToTheBoss() {
            return crawler.getHealth() < crawler.getMaxHealth() - 12;
        }

        private Vec3 awayFromBossAlong(GroundMark lane) {
            double yaw = Math.toRadians(lane.turn());
            Vec3 way = new Vec3(-Math.sin(yaw), 0, Math.cos(yaw));
            return IntStream.range(1, (int) lane.length() - 1)
                    .mapToObj(along -> lane.position().add(way.scale(along + 0.5)).add(0, origin.y + 1 - lane.getY(), 0))
                    .max(Comparator.comparingDouble(at -> at.subtract(boss.position()).horizontalDistance())).orElseThrow();
        }

        private List<? extends GroundMark> ownMarks(GroundMark.Form form) {
            AABB lair = new AABB(origin.x - 1, origin.y - 2, origin.z - 1, origin.x + 16, origin.y + 8, origin.z + 16);
            return marks(form).stream().filter(mark -> lair.contains(mark.position())).toList();
        }

        private Vec3 besideTheCircle(boolean outside) {
            GroundMark circle = Stream.of(GroundMark.Form.REFUGE, GroundMark.Form.CIRCLE).flatMap(form -> ownMarks(form).stream())
                    .filter(mark -> Math.abs(mark.halfWidth() - 5) < 0.1).findFirst().orElseThrow();
            return IntStream.range(1, 15).boxed()
                    .flatMap(x -> IntStream.range(1, 15).mapToObj(z -> origin.add(x + 0.5, 1, z + 0.5)))
                    .filter(at -> {
                        double away = at.subtract(circle.position()).horizontalDistance();
                        return outside ? away > 6.5 : away > 3.9 && away < 4.8;
                    })
                    .findFirst().orElseThrow();
        }

        private Vec3 middleOfTheGreen(GroundMark square) {
            Vec3 middle = square.position().add(Vec3.directionFromRotation(0, square.turn()).scale(square.length() / 2));
            return new Vec3(middle.x, origin.y + 1, middle.z);
        }

        private Vec3 fromTheHedge(GroundMark hedge, double turnedBy, double away) {
            Vec3 at = hedge.position().add(Vec3.directionFromRotation(0, (float) (hedge.turn() + turnedBy)).scale(away));
            return new Vec3(at.x, origin.y + 1, at.z);
        }

        private boolean scratched() {
            return crawler.getHealth() < crawler.getMaxHealth() - 0.5;
        }

        private boolean hurtByBoss() {
            return crawler.getLastDamageSource() != null && crawler.getLastDamageSource().getEntity() == boss;
        }
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void aBossTakesNoHarmBeforeItsEntranceIsOver(GameTestHelper helper) {
        Fight fight = new Fight(helper, "marble_goblins");
        fight.until(fight.begin(), "no entrance", () -> fight.is(BossLook.Mood.ENTERING))
                .thenExecute(() -> {
                    fight.hit(fight.boss, 50);
                    helper.assertValueEqual(fight.boss.getHealth(), (float) WARLORD_HEALTH, "health during the entrance");
                })
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void oneBlowNeverSkipsAPhaseAndTheNewPhaseBringsHelpers(GameTestHelper helper) {
        Fight fight = new Fight(helper, "marble_goblins");
        GameTestSequence change = fight.fighting()
                .thenExecute(() -> {
                    fight.hit(fight.boss, 500);
                    helper.assertTrue(fight.boss.getHealth() > WARLORD_HEALTH * 0.5F, "one blow skipped a phase");
                });
        fight.until(change, "no phase change", () -> fight.is(BossLook.Mood.CHANGING))
                .thenExecute(() -> helper.assertValueEqual(fight.others().size(), 2, "helpers"))
                .thenExecute(() -> helper.assertValueEqual(fight.boss.bossLook().phase(), 1, "phase"))
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void aBossLeftAloneHealsAndSendsItsHelpersAway(GameTestHelper helper) {
        Fight fight = new Fight(helper, "marble_goblins");
        GameTestSequence alone = fight.until(fight.fighting().thenExecute(() -> fight.hit(fight.boss, 500)),
                "no helpers", () -> !fight.others().isEmpty())
                .thenExecute(() -> fight.stand(fight.origin.add(40, 0, 40)));
        fight.until(alone, "the Boss does not calm down", () -> fight.is(BossLook.Mood.CALM))
                .thenExecute(() -> {
                    helper.assertValueEqual(fight.boss.getHealth(), fight.boss.getMaxHealth(), "health");
                    helper.assertValueEqual(fight.boss.bossLook().phase(), 0, "phase");
                    helper.assertTrue(fight.others().isEmpty(), "helpers stayed");
                })
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void aBossDiesOverSecondsAndTakesItsHelpersWithIt(GameTestHelper helper) {
        Fight fight = new Fight(helper, "marble_goblins");
        fight.until(fight.fighting().thenExecute(() -> fight.hit(fight.boss, 500)), "no helpers", () -> !fight.others().isEmpty())
                .thenExecute(() -> fight.boss.kill(fight.arena.level()))
                .thenIdle(30)
                .thenExecute(() -> {
                    helper.assertFalse(fight.boss.isRemoved(), "the Boss is gone at once");
                    helper.assertTrue(fight.others().isEmpty(), "helpers outlive the Boss");
                })
                .thenWaitUntil(() -> helper.assertTrue(fight.boss.isRemoved(), "the Boss never goes"))
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void aBossNeverLeavesItsLairAndCannotBeShotFromOutside(GameTestHelper helper) {
        Fight fight = new Fight(helper, "sour_llamas");
        int x = fight.arena.origin().getX();
        int z = fight.arena.origin().getZ();
        Lair small = new Lair(x + 4, z + 1, x + 15, z + 15);
        fight.fighting().thenExecute(() -> {
            fight.stand(fight.origin.add(9.5, 1, 7.5));
            Territory.bindTo(fight.boss, small);
        }).thenIdle(20).thenExecute(() -> fight.stand(fight.origin.add(1.5, 1, 7.5))).thenExecuteFor(60, () ->
                helper.assertTrue(small.holds(fight.boss.getX(), fight.boss.getZ(), fight.boss.getBbWidth() / 2),
                        "the Boss stands at " + fight.arena.where(fight.boss)))
                .thenExecute(() -> {
                    float before = fight.boss.getHealth();
                    fight.hit(fight.boss, 20);
                    helper.assertValueEqual(fight.boss.getHealth(), before, "health after a shot from outside");
                })
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void theColumnCrushesWhoeverStaysInItsLane(GameTestHelper helper) {
        Fight fight = new Fight(helper, "marble_goblins");
        fight.signature(AbilityKind.TOPPLE, wound -> fight.until(wound.thenExecute(() ->
                helper.assertValueEqual(fight.marks(GroundMark.Form.LANE).size(), 1, "lanes")),
                "the column missed", fight::hurtByBoss).thenSucceed());
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void theMopScrubsWhoeverStandsInTheirOwnFootprints(GameTestHelper helper) {
        Fight fight = new Fight(helper, "marble_staff");
        fight.signature(AbilityKind.SPOTLESS, wound -> fight.until(wound.thenExecute(() -> {
            fight.immortal = false;
            fight.crawler.setHealth(fight.crawler.getMaxHealth());
        }), "nobody was scrubbed", () -> fight.hurtByBoss() && fight.crawler.getHealth() < fight.crawler.getMaxHealth() - 5)
                .thenSucceed());
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void theMopSparesWhoeverWalksOnInOneLine(GameTestHelper helper) {
        Fight fight = new Fight(helper, "marble_staff");
        AtomicInteger steps = new AtomicInteger(-1);
        helper.onEachTick(() -> {
            if (fight.boss != null && !fight.is(BossLook.Mood.STAGGERED)) {
                int step = steps.get() < 0 ? 0 : steps.getAndIncrement();
                double row = fight.arena.where(fight.boss).z < 7.5 ? 13.5 : 1.5;
                fight.stand(fight.origin.add(Math.min(14, 1 + step * 0.13), 1, row));
            }
        });
        fight.signature(AbilityKind.SPOTLESS, wound -> fight.until(wound.thenExecute(() -> {
            steps.set(0);
            fight.clearTheAir();
            fight.immortal = false;
            fight.crawler.setHealth(fight.crawler.getMaxHealth());
        }), "the Matron is not dazed", () -> fight.is(BossLook.Mood.STAGGERED)).thenExecute(() ->
                helper.assertValueEqual(fight.crawler.getHealth(), fight.crawler.getMaxHealth(), "health ahead of the mop"))
                .thenSucceed());
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void thePortraitsBurnWhoeverStaysInTheirSight(GameTestHelper helper) {
        Fight fight = new Fight(helper, "marble_portraits");
        fight.signature(AbilityKind.PRIVATE_VIEW, wound -> fight.until(wound.thenExecute(() -> {
            fight.immortal = false;
            fight.crawler.setHealth(fight.crawler.getMaxHealth());
        }), "no beam hit", () -> fight.hurtByBoss() && fight.crawler.getHealth() < fight.crawler.getMaxHealth() - 5).thenSucceed());
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void thePortraitsSpareWhoeverStandsBetweenTheirBeams(GameTestHelper helper) {
        Fight fight = new Fight(helper, "marble_portraits");
        AtomicReference<Vec3> spot = new AtomicReference<>();
        helper.onEachTick(() -> {
            if (spot.get() != null) {
                fight.crawler.teleportTo(spot.get().x, spot.get().y, spot.get().z);
            }
        });
        fight.signature(AbilityKind.PRIVATE_VIEW, wound -> fight.until(fight.until(wound, "not every frame is lit",
                () -> fight.marks(GroundMark.Form.LANE).size() == 4).thenExecute(() -> {
                    spot.set(outOfSight(fight));
                    fight.stand(spot.get());
                    fight.clearTheAir();
                    fight.immortal = false;
                    fight.crawler.setHealth(fight.crawler.getMaxHealth());
                }), "the frames never go dark", () -> fight.marks(GroundMark.Form.LANE).isEmpty()).thenExecute(() ->
                helper.assertValueEqual(fight.crawler.getHealth(), fight.crawler.getMaxHealth(), "health between the beams"))
                .thenSucceed());
    }

    private static Vec3 outOfSight(Fight fight) {
        List<? extends GroundMark> lanes = fight.marks(GroundMark.Form.LANE);
        for (int x = 1; x < 15; x++) {
            for (int z = 1; z < 15; z++) {
                Vec3 at = fight.origin.add(x, 1, z);
                if (lanes.stream().noneMatch(lane -> covers(lane, at, 0.5))) {
                    return at;
                }
            }
        }
        throw new IllegalStateException("the beams leave no room");
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void theButlerDoesWhatItsVassalsDid(GameTestHelper helper) {
        Fight fight = new Fight(helper, "servants_wing");
        fight.signature(AbilityKind.TOPPLE, wound -> fight.until(wound.thenExecute(() ->
                fight.boss.setHealth(fight.boss.getMaxHealth() / 2)), "no footprints are noted",
                () -> fight.winds(AbilityKind.SPOTLESS)).thenSucceed());
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void theBaronDoesWhatItsVassalsDid(GameTestHelper helper) {
        Fight fight = new Fight(helper, "long_gallery");
        fight.signature(AbilityKind.RAMPAGE, wound -> fight.until(fight.until(wound.thenExecute(() ->
                fight.boss.setHealth(fight.boss.getMaxHealth() / 2)), "no Overload", () -> fight.winds(AbilityKind.OVERLOAD))
                .thenExecute(() -> fight.boss.setHealth(fight.boss.getMaxHealth() / 5)), "no frames",
                () -> fight.winds(AbilityKind.PRIVATE_VIEW)).thenSucceed());
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void theReapingCutsWhoeverStandsStill(GameTestHelper helper) {
        Fight fight = new Fight(helper, "ruin_straw");
        AtomicReference<Vec3> spot = fight.pin();
        fight.signature(AbilityKind.REAPING, wound -> fight.until(wound.thenExecute(() -> {
            spot.set(fight.origin.add(1.5, 1, 1.5));
            fight.bare();
        }), "the scythe missed", () -> fight.lostHealthToTheBoss()).thenSucceed());
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void theReapingSparesWhoeverStepsIntoTheRowsThatAreGreen(GameTestHelper helper) {
        Fight fight = new Fight(helper, "ruin_straw");
        AtomicReference<Vec3> spot = fight.pin();
        AtomicBoolean reaping = new AtomicBoolean();
        helper.onEachTick(() -> {
            if (reaping.get()) {
                fight.ownMarks(GroundMark.Form.STUBBLE).stream().findFirst().ifPresent(row -> spot.set(fight.awayFromBossAlong(row)));
            }
        });
        fight.signature(AbilityKind.REAPING, wound -> fight.until(wound.thenExecute(() -> {
            reaping.set(true);
            fight.bare();
        }).thenIdle(2), "the rows never fade", () -> fight.ownMarks(GroundMark.Form.STUBBLE).isEmpty()).thenExecute(() ->
                helper.assertFalse(fight.lostHealthToTheBoss(), "caught: health between the cuts"))
                .thenSucceed());
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void highWaterTakesWhoeverStaysOutsideTheCircle(GameTestHelper helper) {
        Fight fight = new Fight(helper, "ruin_well");
        AtomicReference<Vec3> spot = fight.pin();
        fight.signature(AbilityKind.HIGH_WATER, wound -> fight.until(wound.thenExecute(() -> {
            spot.set(fight.besideTheCircle(true));
            fight.bare();
        }), "no first flood", () -> !fight.ownMarks(GroundMark.Form.SHALLOWS).isEmpty()).thenExecute(() ->
                helper.assertTrue(fight.lostHealthToTheBoss(), "the flood missed")).thenSucceed());
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void highWaterThenTakesWhoeverStaysInsideTheCircle(GameTestHelper helper) {
        Fight fight = new Fight(helper, "ruin_well");
        AtomicReference<Vec3> spot = fight.pin();
        fight.signature(AbilityKind.HIGH_WATER, wound -> fight.until(fight.until(wound.thenExecute(() -> {
            spot.set(fight.besideTheCircle(false));
            fight.bare();
        }), "no first flood", () -> !fight.ownMarks(GroundMark.Form.SHALLOWS).isEmpty()).thenExecute(() ->
                helper.assertFalse(fight.lostHealthToTheBoss(), "caught: health in the dry circle")),
                "the water never drains", () -> fight.ownMarks(GroundMark.Form.SHALLOWS).isEmpty()).thenExecute(() ->
                helper.assertTrue(fight.lostHealthToTheBoss(), "the second flood missed")).thenSucceed());
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void highWaterSparesWhoeverGoesInAndThenOut(GameTestHelper helper) {
        Fight fight = new Fight(helper, "ruin_well");
        AtomicReference<Vec3> spot = fight.pin();
        fight.signature(AbilityKind.HIGH_WATER, wound -> fight.until(fight.until(wound.thenExecute(() -> {
            spot.set(fight.besideTheCircle(false));
            fight.bare();
        }), "no first flood", () -> !fight.ownMarks(GroundMark.Form.SHALLOWS).isEmpty()).thenExecute(() ->
                spot.set(fight.besideTheCircle(true))), "the water never drains",
                () -> fight.ownMarks(GroundMark.Form.SHALLOWS).isEmpty()).thenExecute(() ->
                helper.assertFalse(fight.lostHealthToTheBoss(), "caught: health after both floods"))
                .thenSucceed());
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void theBellDoesWhatItsVassalsDid(GameTestHelper helper) {
        Fight fight = new Fight(helper, "sunken_chapel");
        fight.signature(AbilityKind.LAST_LIGHT, wound -> fight.until(wound.thenExecute(() ->
                fight.boss.setHealth(fight.boss.getMaxHealth() / 2)), "no high water",
                () -> fight.winds(AbilityKind.HIGH_WATER)).thenSucceed());
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void theGatehouseDoesWhatItsVassalsDid(GameTestHelper helper) {
        Fight fight = new Fight(helper, "long_field");
        fight.signature(AbilityKind.REAPING, wound -> fight.until(fight.until(wound.thenExecute(() ->
                fight.boss.setHealth(fight.boss.getMaxHealth() / 2)), "no rockfall", () -> fight.winds(AbilityKind.ROCKFALL))
                .thenExecute(() -> fight.boss.setHealth(fight.boss.getMaxHealth() / 5)), "no false gates",
                () -> fight.winds(AbilityKind.DECOYS)).thenSucceed());
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void thePressStampsWhoeverStandsStill(GameTestHelper helper) {
        Fight fight = new Fight(helper, "works_welders");
        fight.signature(AbilityKind.PRESS, wound -> fight.until(wound.thenExecute(() -> {
            fight.clearTheAir();
            fight.immortal = false;
            fight.crawler.setHealth(fight.crawler.getMaxHealth());
        }), "nobody was stamped", () -> fight.hurtByBoss() && fight.crawler.getHealth() < fight.crawler.getMaxHealth() - 5)
                .thenSucceed());
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void thePressSparesWhoeverWalksOn(GameTestHelper helper) {
        Fight fight = new Fight(helper, "works_welders");
        AtomicInteger steps = new AtomicInteger();
        helper.onEachTick(() -> {
            if (fight.boss != null) {
                fight.stand(fight.origin.add(roundTheRoom(steps.getAndIncrement() * 0.2)));
            }
        });
        fight.signature(AbilityKind.PRESS, wound -> wound.thenExecute(() -> {
            fight.clearTheAir();
            fight.boss.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(0);
            fight.immortal = false;
            fight.crawler.setHealth(fight.crawler.getMaxHealth());
        }).thenIdle(90).thenExecute(() -> helper.assertValueEqual(fight.crawler.getHealth(), fight.crawler.getMaxHealth(),
                "health after three stamps")).thenSucceed());
    }

    private static Vec3 roundTheRoom(double walked) {
        double side = 11;
        double along = walked % (side * 4);
        if (along < side) {
            return new Vec3(2 + along, 1, 2);
        }
        if (along < side * 2) {
            return new Vec3(2 + side, 1, 2 + along - side);
        }
        if (along < side * 3) {
            return new Vec3(2 + side * 3 - along, 1, 2 + side);
        }
        return new Vec3(2, 1, 2 + side * 4 - along);
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void theMagnetHurlsWhoeverStaysInTheirOwnColour(GameTestHelper helper) {
        Fight fight = new Fight(helper, "works_magnets");
        fight.signature(AbilityKind.POLARITY, wound -> fight.until(wound.thenExecute(() -> {
            fight.clearTheAir();
            fight.immortal = false;
            fight.crawler.setHealth(fight.crawler.getMaxHealth());
        }), "nobody was hurled", () -> fight.hurtByBoss() && fight.crawler.getHealth() < fight.crawler.getMaxHealth() - 5)
                .thenSucceed());
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void theMagnetSparesWhoeverCrossesToTheOtherColour(GameTestHelper helper) {
        Fight fight = new Fight(helper, "works_magnets");
        AtomicReference<Vec3> spot = new AtomicReference<>();
        helper.onEachTick(() -> {
            if (spot.get() != null) {
                fight.crawler.teleportTo(spot.get().x, spot.get().y, spot.get().z);
            }
        });
        fight.signature(AbilityKind.POLARITY, wound -> fight.until(wound.thenExecute(() -> {
            spot.set(acrossTheLine(fight));
            fight.stand(spot.get());
            fight.clearTheAir();
            fight.boss.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(0);
            fight.immortal = false;
            fight.crawler.setHealth(fight.crawler.getMaxHealth());
        }), "the halves never go dark", () -> fight.marks(GroundMark.Form.RED_HALF).isEmpty()).thenExecute(() ->
                helper.assertValueEqual(fight.crawler.getHealth(), fight.crawler.getMaxHealth(), "health in the other colour"))
                .thenSucceed());
    }

    private static Vec3 acrossTheLine(Fight fight) {
        GroundMark.Form other = fight.marks(GroundMark.Form.RED_CHARGE).isEmpty() ? GroundMark.Form.RED_HALF : GroundMark.Form.BLUE_HALF;
        GroundMark half = fight.marks(other).getFirst();
        double turn = Math.toRadians(half.turn());
        Vec3 along = new Vec3(-Math.sin(turn), 0, Math.cos(turn));
        return Stream.of(0.2, 0.8).map(share -> half.position().add(along.scale(half.length() * share)))
                .map(at -> new Vec3(at.x, fight.origin.y + 1, at.z))
                .max(Comparator.comparingDouble(at -> at.distanceToSqr(fight.boss.position()))).orElseThrow();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void theStillDoesWhatItsVassalsDid(GameTestHelper helper) {
        Fight fight = new Fight(helper, "distillery");
        fight.signature(AbilityKind.CLUTCH, wound -> fight.until(wound.thenExecute(() ->
                fight.boss.setHealth(fight.boss.getMaxHealth() / 2)), "no press", () -> fight.winds(AbilityKind.PRESS)).thenSucceed());
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void theCrusherDoesWhatItsVassalsDid(GameTestHelper helper) {
        Fight fight = new Fight(helper, "scrapyard");
        fight.signature(AbilityKind.HOWL, wound -> fight.until(fight.until(wound.thenExecute(() ->
                fight.boss.setHealth(fight.boss.getMaxHealth() / 2)), "no dive", () -> fight.winds(AbilityKind.IMPALE))
                .thenExecute(() -> fight.boss.setHealth(fight.boss.getMaxHealth() / 5)), "no poles",
                () -> fight.winds(AbilityKind.POLARITY)).thenSucceed());
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void turningTheHeapDigsUpWhoeverStandsStill(GameTestHelper helper) {
        Fight fight = new Fight(helper, "hothouse_compost");
        AtomicReference<Vec3> spot = fight.pin();
        fight.signature(AbilityKind.TURNOVER, wound -> fight.until(wound.thenExecute(() -> {
            fight.disarm();
            spot.set(fight.crawler.position());
            fight.bare();
        }), "the fork missed", () -> fight.lostHealthToTheBoss()).thenSucceed());
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void turningTheHeapSparesWhoeverFollowsOnTheGreen(GameTestHelper helper) {
        Fight fight = new Fight(helper, "hothouse_compost");
        AtomicReference<Vec3> spot = fight.pin();
        AtomicBoolean digging = new AtomicBoolean();
        helper.onEachTick(() -> {
            if (digging.get()) {
                fight.ownMarks(GroundMark.Form.TILTH).stream().filter(mark -> !mark.isRemoved()).findFirst()
                        .ifPresent(square -> spot.set(fight.middleOfTheGreen(square)));
            }
        });
        fight.signature(AbilityKind.TURNOVER, wound -> fight.until(wound.thenExecute(() -> {
            fight.disarm();
            digging.set(true);
            fight.bare();
        }).thenIdle(2), "the digging never ends", () -> fight.ownMarks(GroundMark.Form.TILTH).isEmpty()).thenExecute(() ->
                helper.assertFalse(fight.scratched(), "caught: health behind the fork"))
                .thenSucceed());
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void deadEndCrushesWhoeverStaysInTheThorns(GameTestHelper helper) {
        Fight fight = new Fight(helper, "hothouse_topiary");
        AtomicReference<Vec3> spot = fight.pin();
        fight.signature(AbilityKind.DEAD_END, wound -> fight.until(wound.thenExecute(() -> {
            fight.disarm();
            spot.set(fight.fromTheHedge(fight.ownMarks(GroundMark.Form.THORNS).getFirst(), 0, 0));
            fight.bare();
        }), "nothing was crushed", () -> fight.lostHealthToTheBoss()).thenSucceed());
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void deadEndPricksWhoeverPushesThroughTheThorns(GameTestHelper helper) {
        Fight fight = new Fight(helper, "hothouse_topiary");
        AtomicReference<Vec3> spot = fight.pin();
        fight.signature(AbilityKind.DEAD_END, wound -> fight.until(wound.thenExecute(() -> {
            fight.disarm();
            GroundMark hedge = fight.ownMarks(GroundMark.Form.THORNS).getFirst();
            spot.set(fight.fromTheHedge(hedge, 180, hedge.halfWidth()));
            fight.bare();
        }), "the thorns never prick", () -> fight.scratched()).thenExecute(() ->
                helper.assertTrue(fight.winds(AbilityKind.DEAD_END), "the prick came only with the strike")).thenSucceed());
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void deadEndSparesWhoeverWalksOutThroughTheGap(GameTestHelper helper) {
        Fight fight = new Fight(helper, "hothouse_topiary");
        AtomicReference<Vec3> spot = fight.pin();
        AtomicReference<GroundMark> hedge = new AtomicReference<>();
        AtomicInteger steps = new AtomicInteger();
        helper.onEachTick(() -> {
            GroundMark ring = hedge.get();
            if (ring != null) {
                spot.set(fight.fromTheHedge(ring, 0, Math.min(steps.incrementAndGet() * 0.3, ring.halfWidth() + 1.2)));
            }
        });
        fight.signature(AbilityKind.DEAD_END, wound -> fight.until(wound.thenExecute(() -> {
            fight.disarm();
            hedge.set(fight.ownMarks(GroundMark.Form.THORNS).getFirst());
            fight.bare();
        }).thenIdle(2), "the hedge never withers", () -> fight.ownMarks(GroundMark.Form.THORNS).isEmpty()).thenExecute(() ->
                helper.assertFalse(fight.scratched(), "caught: health on the way out"))
                .thenSucceed());
    }

    private static Vec3 whereTheQuillsMeet(Fight fight) {
        GroundMark quill = fight.ownMarks(GroundMark.Form.LANE).getFirst();
        Vec3 point = quill.position().add(Vec3.directionFromRotation(0, quill.turn()).scale(quill.length()));
        return new Vec3(point.x, fight.origin.y + 1, point.z);
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void theQuillsHitWhoeverStaysWhereTheyMeet(GameTestHelper helper) {
        Fight fight = new Fight(helper, "finale_critics");
        AtomicReference<Vec3> spot = fight.pin();
        fight.signature(AbilityKind.FINALE_PANNED, wound -> fight.until(wound.thenExecute(() -> {
            fight.disarm();
            spot.set(whereTheQuillsMeet(fight));
            fight.bare();
        }), "no quill struck", () -> fight.lostHealthToTheBoss()).thenSucceed());
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void theQuillsSpareWhoeverStandsBetweenThemAndTheCriticIsLostForWords(GameTestHelper helper) {
        Fight fight = new Fight(helper, "finale_critics");
        AtomicReference<Vec3> spot = fight.pin();
        fight.signature(AbilityKind.FINALE_PANNED, wound -> fight.until(wound.thenExecute(() -> {
            fight.disarm();
            spot.set(fight.middleOfTheGreen(fight.ownMarks(GroundMark.Form.QUILL_GAP).getFirst()));
            fight.bare();
        }), "the critic is never speechless", () -> fight.is(BossLook.Mood.STAGGERED)).thenExecute(() ->
                helper.assertFalse(fight.scratched(), "panned between the quills"))
                .thenSucceed());
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void theSandbagsKnockOverWhoeverStandsStill(GameTestHelper helper) {
        Fight fight = new Fight(helper, "finale_understage");
        AtomicReference<Vec3> spot = fight.pin();
        fight.signature(AbilityKind.FINALE_COUNTERWEIGHTS, wound -> fight.until(wound.thenExecute(() -> {
            fight.disarm();
            spot.set(fight.origin.add(4.5, 1, 4.5));
            fight.bare();
        }), "no bag swung into them", () -> fight.lostHealthToTheBoss()).thenSucceed());
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void theSandbagsSpareWhoeverKeepsToTheGreenBehindThem(GameTestHelper helper) {
        Fight fight = new Fight(helper, "finale_understage");
        AtomicReference<Vec3> spot = fight.pin();
        AtomicBoolean following = new AtomicBoolean();
        helper.onEachTick(() -> {
            if (following.get()) {
                fight.ownMarks(GroundMark.Form.WAKE).stream().filter(mark -> !mark.isRemoved())
                        .max(Comparator.comparingDouble(GroundMark::length))
                        .ifPresent(wake -> spot.set(fight.middleOfTheGreen(wake)));
            }
        });
        fight.signature(AbilityKind.FINALE_COUNTERWEIGHTS, wound -> fight.until(wound.thenExecute(() -> {
            fight.disarm();
            following.set(true);
            fight.bare();
        }).thenIdle(2), "the bags never stop", () -> fight.ownMarks(GroundMark.Form.WAKE).isEmpty()).thenExecute(() ->
                helper.assertFalse(fight.scratched(), "a bag found the green"))
                .thenSucceed());
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void theGrandPatronDoesWhatTheVassalsDid(GameTestHelper helper) {
        Fight fight = new Fight(helper, "royal_box");
        fight.signature(AbilityKind.FINALE_PANNED, wound -> fight.until(wound.thenExecute(() ->
                fight.boss.setHealth(fight.boss.getMaxHealth() / 2)), "no chairs", () -> fight.winds(AbilityKind.FINALE_CHAIRS))
                .thenSucceed());
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void theFinalCurtainDoesWhatTheVassalsDid(GameTestHelper helper) {
        Fight fight = new Fight(helper, "trapdoor_rooms");
        fight.signature(AbilityKind.FINALE_COUNTERWEIGHTS, wound -> fight.until(fight.until(wound.thenExecute(() ->
                fight.boss.setHealth(fight.boss.getMaxHealth() / 2)), "no kegs",
                () -> fight.winds(AbilityKind.FINALE_POWDER_TRAIL))
                .thenExecute(() -> fight.boss.setHealth(fight.boss.getMaxHealth() / 5)), "no medley",
                () -> fight.winds(AbilityKind.FINALE_GREATEST_HITS)).thenSucceed());
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void theHeadGardenerDoesWhatTheVassalsDid(GameTestHelper helper) {
        Fight fight = new Fight(helper, "potting_shed");
        fight.signature(AbilityKind.HOTHOUSE_RUNNERS, wound -> fight.until(wound.thenExecute(() ->
                fight.boss.setHealth(fight.boss.getMaxHealth() / 2)), "no digging", () -> fight.winds(AbilityKind.TURNOVER))
                .thenSucceed());
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void theQueenDoesWhatTheVassalsDid(GameTestHelper helper) {
        Fight fight = new Fight(helper, "long_border");
        fight.signature(AbilityKind.DEAD_END, wound -> fight.until(fight.until(wound.thenExecute(() ->
                fight.boss.setHealth(fight.boss.getMaxHealth() / 2)), "no deep breath", () -> fight.winds(AbilityKind.HOTHOUSE_INHALE))
                .thenExecute(() -> fight.boss.setHealth(fight.boss.getMaxHealth() / 5)), "no bell jar",
                () -> fight.winds(AbilityKind.HOTHOUSE_BELL_JAR)).thenSucceed());
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void noHouseFrontRisesOnASideWhereTheSetHidesIt(GameTestHelper helper) {
        Fight fight = new Fight(helper, "backlot_stunts");
        for (int x = 0; x <= 14; x++) {
            for (int up = 1; up <= 7; up++) {
                fight.arena.set(x, up, 2, Blocks.STONE_BRICKS);
            }
        }
        AtomicBoolean seeking = new AtomicBoolean(true);
        helper.onEachTick(() -> {
            if (seeking.get()) {
                fight.stand(fight.origin.add(7, 1, 4.5));
            }
        });
        fight.signature(AbilityKind.BACKLOT_FACADE, wound -> wound.thenExecute(() -> {
            seeking.set(false);
            List<? extends GroundMark> fronts = fight.marks(GroundMark.Form.FACADE);
            helper.assertValueEqual(fronts.size(), 1, "fronts");
            helper.assertTrue(fronts.getFirst().getZ() - fight.origin.z > 2, "the front rises behind the set");
        }).thenSucceed());
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void aBossThatLeapsOntoAPropDoesNotStayUpThere(GameTestHelper helper) {
        landsOnAProp(helper, 4);
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void aBossWhoseLastStepOffAPropIsAShortOneDoesNotStayUpThere(GameTestHelper helper) {
        landsOnAProp(helper, 4.1);
    }

    private static void landsOnAProp(GameTestHelper helper, double prey) {
        Fight fight = new Fight(helper, "backlot_props");
        AtomicBoolean seeking = new AtomicBoolean(true);
        helper.onEachTick(() -> {
            if (seeking.get() && !fight.winds(AbilityKind.LEAP)) {
                fight.standNearBoss(6);
            }
        });
        fight.until(fight.until(fight.fighting(), "it never leaps", () -> fight.winds(AbilityKind.LEAP)).thenExecute(() -> {
            seeking.set(false);
            fight.boss.teleportTo(fight.origin.x + 9, fight.origin.y + 1, fight.origin.z + 7.5);
            fight.stand(fight.origin.add(prey, 1, 7.5));
            fight.arena.set(4, 1, 7, Blocks.STONE);
            fight.arena.set(4, 2, 7, Blocks.STONE);
        }), "it never lands on the prop", () -> fight.boss.onGround() && fight.boss.getY() > fight.origin.y + 2.5)
                .thenWaitUntil(() -> helper.assertTrue(fight.boss.isWindingUp(), "it never attacks again"))
                .thenExecute(() -> helper.assertTrue(fight.boss.getY() < fight.origin.y + 1.5,
                        "it winds up " + fight.boss.act().orElseThrow() + " " + (fight.boss.getY() - fight.origin.y - 1) + " above the floor"))
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void enoughBlowsBreakTheOverload(GameTestHelper helper) {
        Fight fight = new Fight(helper, "brass_constructs");
        fight.signature(AbilityKind.OVERLOAD, wound -> fight.until(wound.thenIdle(5).thenExecute(() -> {
            fight.hit(fight.boss, 16);
            fight.hit(fight.boss, 16);
        }), "the Overload went on", () -> fight.is(BossLook.Mood.STAGGERED)).thenSucceed());
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void theOverloadSparesWhoeverHidesBehindAPillar(GameTestHelper helper) {
        Fight fight = new Fight(helper, "brass_constructs");
        fight.signature(AbilityKind.OVERLOAD, wound -> wound.thenExecute(() -> {
            fight.immortal = false;
            for (int y = 1; y < 7; y++) {
                for (int z = 0; z < 15; z++) {
                    fight.arena.set(2, y, z, Blocks.STONE);
                }
            }
            fight.stand(fight.origin.add(0.5, 1, 7.5));
            fight.crawler.setHealth(fight.crawler.getMaxHealth());
        }).thenIdle(100).thenExecute(() ->
                helper.assertValueEqual(fight.crawler.getHealth(), fight.crawler.getMaxHealth(), "health behind the pillar")).thenSucceed());
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void theRampageEndsDazedAtTheWallWhenEverybodyDodged(GameTestHelper helper) {
        Fight fight = new Fight(helper, "sour_llamas");
        fight.signature(AbilityKind.RAMPAGE, wound -> fight.until(wound.thenIdle(5).thenExecute(() -> fight.stand(dodge(fight))),
                "the Overlord is not dazed", () -> fight.is(BossLook.Mood.STAGGERED)).thenSucceed());
    }

    private static Vec3 dodge(Fight fight) {
        Vec3 way = fight.boss.getLookAngle();
        Vec3 aside = new Vec3(-way.z, 0, way.x).normalize().scale(4);
        Vec3 one = fight.boss.position().add(aside);
        Vec3 inside = one.subtract(fight.origin);
        return inside.x > 0.5 && inside.x < 14 && inside.z > 0.5 && inside.z < 14 ? one : fight.boss.position().subtract(aside);
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void broodEggsHatchUnlessTheyAreBroken(GameTestHelper helper) {
        Fight fight = new Fight(helper, "mash_grubs");
        fight.signature(AbilityKind.CLUTCH, wound -> {
            GameTestSequence laid = fight.until(wound, "no eggs", () -> !eggs(fight).isEmpty())
                    .thenExecute(() -> fight.hit(eggs(fight).getFirst(), 20));
            fight.until(laid, "no Broodling", () -> fight.others().stream()
                    .anyMatch(other -> other.getType() == CreatureTypes.all().get("vatborn").get())).thenSucceed();
        });
    }

    private static List<CrawlCreature> eggs(Fight fight) {
        return fight.others().stream().filter(other -> other.getType() == CreatureTypes.all().get("brood_egg").get()).toList();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void theDingoKingIsGuardedWhileHisPackLives(GameTestHelper helper) {
        Fight fight = new Fight(helper, "dune_dingoes");
        fight.signature(AbilityKind.HOWL, wound -> {
            GameTestSequence guarded = fight.until(wound, "no guard", () -> fight.boss.bossLook().guarded()).thenExecute(() -> {
                float before = fight.boss.getHealth();
                fight.hit(fight.boss, 20);
                helper.assertTrue(before - fight.boss.getHealth() < 6, "the pack did not guard its king");
                fight.others().forEach(dingo -> fight.hit(dingo, 100));
            });
            fight.until(guarded, "still guarded", () -> !fight.boss.bossLook().guarded()).thenExecute(() -> {
                float before = fight.boss.getHealth();
                fight.hit(fight.boss, 20);
                helper.assertTrue(before - fight.boss.getHealth() > 15, "the king is guarded without a pack");
            }).thenSucceed();
        });
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void aDodgedHiveQueenSticksInTheFloor(GameTestHelper helper) {
        Fight fight = new Fight(helper, "rust_wasps");
        fight.signature(AbilityKind.IMPALE, wound -> fight.until(wound.thenIdle(38).thenExecute(() -> fight.stand(farCorner(fight))),
                "the Queen is not stuck", () -> fight.is(BossLook.Mood.STAGGERED))
                .thenIdle(10)
                .thenExecute(() -> helper.assertTrue(fight.arena.where(fight.boss).y < 1.6, "she hangs at " + fight.arena.where(fight.boss)))
                .thenSucceed());
    }

    private static Vec3 farCorner(Fight fight) {
        Vec3 at = fight.arena.where(fight.crawler);
        return fight.origin.add(at.x < 7.5 ? 13.5 : 1.5, 1, at.z < 7.5 ? 13.5 : 1.5);
    }

    private static List<CrawlCreature> decoys(Fight fight) {
        return fight.others().stream().filter(other -> other.bossLook().decoy()).toList();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void hittingTheRealKingEndsTheShellGame(GameTestHelper helper) {
        Fight fight = new Fight(helper, "ghost_bandits");
        fight.signature(AbilityKind.DECOYS, wound -> fight.until(fight.until(wound, "no decoys", () -> decoys(fight).size() >= 2)
                .thenExecute(() -> fight.hit(fight.boss, 5)), "the King is not dazed",
                () -> fight.is(BossLook.Mood.STAGGERED) && decoys(fight).isEmpty()).thenSucceed());
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void aStruckDecoyBurstsAndThrowsItsKnife(GameTestHelper helper) {
        Fight fight = new Fight(helper, "ghost_bandits");
        fight.signature(AbilityKind.DECOYS, wound -> fight.until(fight.until(wound, "no decoys", () -> decoys(fight).size() >= 2)
                .thenExecute(() -> fight.hit(decoys(fight).getFirst(), 5)), "no knife",
                () -> !fight.arena.all(CreatureTypes.MISSILE.get()).isEmpty()).thenSucceed());
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void rocksFallOnTheirCirclesOnly(GameTestHelper helper) {
        Fight fight = new Fight(helper, "wild_beasts");
        fight.signature(AbilityKind.ROCKFALL, wound -> fight.until(wound.thenExecute(() ->
                helper.assertTrue(fight.marks(GroundMark.Form.CIRCLE).size() >= 3, "too few circles")),
                "no rock hit", fight::hurtByBoss).thenSucceed());
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void theLastLightSparesOnlyWhoeverStandsInALamp(GameTestHelper helper) {
        Fight fight = new Fight(helper, "ash_cult");
        ServerPlayer other = fight.arena.companion(1.5, 1.5);
        other.getAttribute(Attributes.MAX_HEALTH).setBaseValue(TOUGH);
        fight.signature(AbilityKind.LAST_LIGHT, wound -> wound.thenExecute(() -> {
            fight.immortal = false;
            fight.crawler.setHealth(fight.crawler.getMaxHealth());
        }).thenExecuteFor(80, () -> {
            fight.stand(fight.marks(GroundMark.Form.REFUGE).getFirst().position());
            other.setHealth(other.getMaxHealth());
            Vec3 dark = darkSpot(fight);
            other.teleportTo(dark.x, dark.y, dark.z);
        }).thenIdle(20).thenExecute(() -> {
            helper.assertValueEqual(fight.crawler.getHealth(), fight.crawler.getMaxHealth(), "health in the lamp");
            helper.assertTrue(other.getHealth() < other.getMaxHealth(), "the dark did no harm");
        }).thenSucceed());
    }

    private static Optional<? extends GroundMark> claimOf(Fight fight, ServerPlayer crawler) {
        return fight.marks(GroundMark.Form.LUGGAGE_MINE).stream()
                .filter(mark -> (int) mark.turn() / LuggageTag.values().length == crawler.getId()).findFirst();
    }

    private static Vec3 someoneElsesCircle(Fight fight, GroundMark mine) {
        return fight.marks(GroundMark.Form.LUGGAGE).stream().map(GroundMark::position)
                .filter(at -> at.distanceTo(mine.position()) > 2).findFirst().orElseThrow();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void theTrunkTakesWhoeverStandsOnAnotherTag(GameTestHelper helper) {
        Fight fight = new Fight(helper, "night_lost");
        AtomicReference<Vec3> spot = new AtomicReference<>();
        helper.onEachTick(() -> {
            if (spot.get() != null && !fight.marks(GroundMark.Form.LUGGAGE).isEmpty()) {
                fight.stand(spot.get());
            }
        });
        helper.onEachTick(() -> {
            if (fight.boss != null) {
                fight.disarm();
            }
        });
        fight.signature(AbilityKind.BAGGAGE_CLAIM, wound -> fight.until(fight.until(wound, "no tag",
                () -> claimOf(fight, fight.crawler).isPresent()).thenExecute(() -> {
                    spot.set(someoneElsesCircle(fight, claimOf(fight, fight.crawler).orElseThrow()));
                    fight.stand(spot.get());
                    fight.clearTheAir();
                    fight.immortal = false;
                    fight.crawler.setHealth(fight.crawler.getMaxHealth());
                }), "nobody was claimed", () -> fight.hurtByBoss() && fight.crawler.getHealth() < fight.crawler.getMaxHealth() - 5)
                .thenSucceed());
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void theTrunkSparesEveryCrawlerOnTheirOwnTag(GameTestHelper helper) {
        Fight fight = new Fight(helper, "night_lost");
        ServerPlayer other = fight.arena.companion(2.5, 2.5);
        other.getAttribute(Attributes.MAX_HEALTH).setBaseValue(TOUGH);
        AtomicReference<Vec3> mine = new AtomicReference<>();
        AtomicReference<Vec3> theirs = new AtomicReference<>();
        helper.onEachTick(() -> {
            if (mine.get() != null) {
                fight.stand(mine.get());
                other.teleportTo(theirs.get().x, fight.origin.y + 1, theirs.get().z);
            }
        });
        helper.onEachTick(() -> {
            if (fight.boss != null) {
                fight.disarm();
            }
        });
        fight.signature(AbilityKind.BAGGAGE_CLAIM, wound -> fight.until(fight.until(wound, "not both are tagged",
                () -> claimOf(fight, fight.crawler).isPresent() && claimOf(fight, other).isPresent()).thenExecute(() -> {
                    mine.set(claimOf(fight, fight.crawler).orElseThrow().position());
                    theirs.set(claimOf(fight, other).orElseThrow().position());
                    helper.assertTrue(mine.get().distanceTo(theirs.get()) > 2, "two Crawlers share a tag");
                    fight.stand(mine.get());
                    other.teleportTo(theirs.get().x, fight.origin.y + 1, theirs.get().z);
                    fight.clearTheAir();
                    fight.immortal = false;
                    fight.crawler.setHealth(fight.crawler.getMaxHealth());
                    other.setHealth(other.getMaxHealth());
                }), "the Trunk is not dazed", () -> fight.is(BossLook.Mood.STAGGERED)).thenExecute(() -> {
                    helper.assertValueEqual(fight.crawler.getHealth(), fight.crawler.getMaxHealth(), "health on their own tag");
                    helper.assertValueEqual(other.getHealth(), other.getMaxHealth(), "the mate's health on their own tag");
                }).thenSucceed());
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void theBandShakesWhoeverKeepsTheirFeetOnTheFloor(GameTestHelper helper) {
        Fight fight = new Fight(helper, "night_buskers");
        AtomicBoolean grounded = new AtomicBoolean();
        helper.onEachTick(() -> {
            if (grounded.get()) {
                fight.stand(fight.origin.add(3.5, 1, 3.5));
                fight.crawler.setOnGround(true);
            }
        });
        helper.onEachTick(() -> {
            if (fight.boss != null) {
                fight.disarm();
            }
        });
        fight.signature(AbilityKind.FOUR_BEATS, wound -> fight.until(wound.thenExecute(() -> {
            grounded.set(true);
            fight.clearTheAir();
            fight.immortal = false;
            fight.crawler.setHealth(fight.crawler.getMaxHealth());
        }), "no beat was felt", () -> fight.hurtByBoss() && fight.crawler.getHealth() < fight.crawler.getMaxHealth() - 5)
                .thenSucceed());
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void theBandSparesWhoeverIsInTheAirOnTheBeat(GameTestHelper helper) {
        Fight fight = new Fight(helper, "night_buskers");
        AtomicBoolean jumping = new AtomicBoolean();
        helper.onEachTick(() -> {
            if (jumping.get() && !fight.is(BossLook.Mood.STAGGERED)) {
                fight.leap();
            }
        });
        helper.onEachTick(() -> {
            if (fight.boss != null) {
                fight.disarm();
            }
        });
        fight.signature(AbilityKind.FOUR_BEATS, wound -> fight.until(wound.thenExecute(() -> {
            jumping.set(true);
            fight.leap();
            fight.clearTheAir();
            fight.immortal = false;
            fight.crawler.setHealth(fight.crawler.getMaxHealth());
        }), "the Band is not dazed", () -> fight.is(BossLook.Mood.STAGGERED)).thenExecute(() ->
                helper.assertValueEqual(fight.crawler.getHealth(), fight.crawler.getMaxHealth(), "health in the air"))
                .thenSucceed());
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void theTimetableDoesWhatItsVassalsDid(GameTestHelper helper) {
        Fight fight = new Fight(helper, "night_concourse");
        fight.signature(AbilityKind.RAIL_EXPRESS, wound -> fight.until(wound.thenExecute(() ->
                fight.boss.setHealth(fight.boss.getMaxHealth() / 2)), "no baggage claim",
                () -> fight.winds(AbilityKind.BAGGAGE_CLAIM)).thenSucceed());
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void theLastCarriageDoesWhatItsVassalsDid(GameTestHelper helper) {
        Fight fight = new Fight(helper, "night_deep_line");
        fight.signature(AbilityKind.RAIL_BREACH, wound -> fight.until(fight.until(wound.thenExecute(() ->
                fight.boss.setHealth(fight.boss.getMaxHealth() / 2)), "no beats", () -> fight.winds(AbilityKind.FOUR_BEATS))
                .thenExecute(() -> fight.boss.setHealth(fight.boss.getMaxHealth() / 5)), "no turntable",
                () -> fight.winds(AbilityKind.RAIL_TURNTABLE)).thenSucceed());
    }

    private static void stillFacing(Fight fight) {
        fight.disarm();
        fight.clearTheAir();
        fight.immortal = false;
        fight.crawler.setHealth(fight.crawler.getMaxHealth());
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void theGrandClawTakesWhoeverStandsStillUnderTheCrossing(GameTestHelper helper) {
        underTheCrossing(helper, new Fight(helper, "arcade_claws"));
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void theGrandClawTakesAWaderUnderTheCrossing(GameTestHelper helper) {
        Fight fight = new Fight(helper, "arcade_claws");
        fight.flood();
        underTheCrossing(helper, fight);
    }

    private static void underTheCrossing(GameTestHelper helper, Fight fight) {
        fight.signature(AbilityKind.CROSSHAIR, wound -> fight.until(wound.thenExecute(() -> {
            stillFacing(fight);
            helper.onEachTick(() -> fight.stand(fight.origin.add(3.5, 1, 3.5)));
        }), "the claw did no harm", () -> fight.hurtByBoss() && fight.crawler.getHealth() <= fight.crawler.getMaxHealth() - 25)
                .thenSucceed());
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void theGrandClawSparesWhoeverStepsOffBothLines(GameTestHelper helper) {
        offBothLines(helper, new Fight(helper, "arcade_claws"));
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void theGrandClawSparesAWaderWhoStepsOffBothLines(GameTestHelper helper) {
        Fight fight = new Fight(helper, "arcade_claws");
        fight.flood();
        offBothLines(helper, fight);
    }

    private static void offBothLines(GameTestHelper helper, Fight fight) {
        AtomicReference<Vec3> spot = new AtomicReference<>();
        fight.signature(AbilityKind.CROSSHAIR, wound -> fight.until(fight.until(wound.thenExecute(() -> {
            stillFacing(fight);
            helper.onEachTick(() -> {
                if (spot.get() == null) {
                    fight.stand(fight.origin.add(3.5, 1, 3.5));
                } else {
                    fight.stand(spot.get());
                }
            });
        }), "no spot beside the crossing", () -> !fight.marks(GroundMark.Form.REFUGE).isEmpty())
                .thenExecute(() -> spot.set(fight.marks(GroundMark.Form.REFUGE).getFirst().position())),
                "the Claw is not dazed", () -> fight.is(BossLook.Mood.STAGGERED)).thenExecute(() ->
                        helper.assertValueEqual(fight.crawler.getHealth(), fight.crawler.getMaxHealth(), "health beside the lines"))
                .thenSucceed());
    }

    private static void standOnGreen(Fight fight) {
        fight.marks(GroundMark.Form.SAFE_LANE).stream().findFirst().ifPresent(lane -> fight.stand(along(lane, 4)));
    }

    private static Vec3 along(GroundMark lane, double away) {
        return lane.position().add(Vec3.directionFromRotation(0, lane.turn()).scale(away));
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void auntieEightCatchesWhoeverStaysWhereItWasGreen(GameTestHelper helper) {
        stayingWhereItWasGreen(helper, new Fight(helper, "arcade_ink"));
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void auntieEightCatchesAWaderWhoStaysWhereItWasGreen(GameTestHelper helper) {
        Fight fight = new Fight(helper, "arcade_ink");
        fight.flood();
        stayingWhereItWasGreen(helper, fight);
    }

    private static void stayingWhereItWasGreen(GameTestHelper helper, Fight fight) {
        AtomicReference<Vec3> spot = new AtomicReference<>();
        fight.signature(AbilityKind.EIGHT_ARMS, wound -> fight.until(fight.until(wound.thenExecute(() -> stillFacing(fight)),
                "no green arm", () -> !fight.marks(GroundMark.Form.SAFE_LANE).isEmpty()).thenExecute(() -> {
                    spot.set(along(fight.marks(GroundMark.Form.SAFE_LANE).getFirst(), 4));
                    helper.onEachTick(() -> fight.stand(spot.get()));
                }), "the second four arms did no harm",
                () -> fight.hurtByBoss() && fight.crawler.getHealth() <= fight.crawler.getMaxHealth() - 20)
                .thenSucceed());
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void auntieEightSparesWhoeverChangesOverToTheGreen(GameTestHelper helper) {
        changingOverToTheGreen(helper, new Fight(helper, "arcade_ink"));
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void auntieEightSparesAWaderWhoChangesOverToTheGreen(GameTestHelper helper) {
        Fight fight = new Fight(helper, "arcade_ink");
        fight.flood();
        changingOverToTheGreen(helper, fight);
    }

    private static void changingOverToTheGreen(GameTestHelper helper, Fight fight) {
        fight.signature(AbilityKind.EIGHT_ARMS, wound -> fight.until(wound.thenExecute(() -> {
            stillFacing(fight);
            standOnGreen(fight);
            helper.onEachTick(() -> standOnGreen(fight));
        }), "Auntie is not dazed", () -> fight.is(BossLook.Mood.STAGGERED)).thenExecute(() ->
                helper.assertValueEqual(fight.crawler.getHealth(), fight.crawler.getMaxHealth(), "health on the green"))
                .thenSucceed());
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void captainHighscoreDoesWhatHisVassalsDid(GameTestHelper helper) {
        Fight fight = new Fight(helper, "arcade_pier");
        fight.signature(AbilityKind.SWEEP, wound -> fight.until(wound.thenExecute(() ->
                fight.boss.setHealth(fight.boss.getMaxHealth() / 2)), "no crosshair",
                () -> fight.winds(AbilityKind.CROSSHAIR)).thenSucceed());
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void theEscalatorDoesWhatItsVassalsDid(GameTestHelper helper) {
        Fight fight = new Fight(helper, "arcade_flooded_mall");
        fight.signature(AbilityKind.CAROM, wound -> fight.until(fight.until(wound.thenExecute(() ->
                fight.boss.setHealth(fight.boss.getMaxHealth() / 2)), "no wave", () -> fight.winds(AbilityKind.BREAKER))
                .thenExecute(() -> fight.boss.setHealth(fight.boss.getMaxHealth() / 5)), "no arms",
                () -> fight.winds(AbilityKind.EIGHT_ARMS)).thenSucceed());
    }

    private static boolean covers(GroundMark lane, Vec3 at, double margin) {
        Vec3 way = Vec3.directionFromRotation(0, lane.turn());
        Vec3 to = at.subtract(lane.position());
        double along = to.x * way.x + to.z * way.z;
        return along > -margin && along < lane.length() + margin && Math.abs(to.x * way.z - to.z * way.x) < lane.halfWidth() + margin;
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void anExpressHitsWhoeverStaysOnItsTrack(GameTestHelper helper) {
        Fight fight = new Fight(helper, "night_shift");
        fight.signature(AbilityKind.RAIL_EXPRESS, wound -> fight.until(wound.thenExecute(() -> {
            GroundMark lane = fight.marks(GroundMark.Form.LANE).getFirst();
            Vec3 way = Vec3.directionFromRotation(0, lane.turn());
            fight.stand(lane.position().add(way.scale(lane.length() / 2)));
        }), "the express missed", fight::hurtByBoss).thenSucceed());
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void whoReadsTheTracksIsMissedAndTheStationmasterIsDazed(GameTestHelper helper) {
        Fight fight = new Fight(helper, "night_shift");
        helper.onEachTick(() -> {
            List<? extends GroundMark> lanes = fight.marks(GroundMark.Form.LANE);
            if (fight.boss.act().filter(AbilityKind.RAIL_EXPRESS::equals).isPresent() && !lanes.isEmpty()
                    && lanes.stream().anyMatch(lane -> covers(lane, fight.crawler.position(), 0.4))) {
                IntStream.range(0, 14 * 14).mapToObj(i -> fight.origin.add(i % 14 + 0.9, 1, i / 14 + 0.9))
                        .filter(spot -> lanes.stream().noneMatch(lane -> covers(lane, spot, 0.4)))
                        .min(Comparator.comparingDouble(spot -> spot.distanceTo(fight.crawler.position())))
                        .ifPresent(fight::stand);
            }
        });
        fight.signature(AbilityKind.RAIL_EXPRESS, wound -> fight.until(wound, "the Stationmaster is not dazed",
                () -> fight.is(BossLook.Mood.STAGGERED)).thenSucceed());
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void grandmotherComesUpUnderTheLastNoise(GameTestHelper helper) {
        Fight fight = new Fight(helper, "night_burrowers");
        fight.signature(AbilityKind.RAIL_BREACH, wound -> fight.until(fight.until(wound, "she does not dive",
                () -> ((BlindCreature) fight.boss).isUnderground()).thenExecute(() -> {
                    float before = fight.boss.getHealth();
                    fight.hit(fight.boss, 20);
                    helper.assertValueEqual(fight.boss.getHealth(), before, "health under the ground");
                    fight.stand(fight.marks(GroundMark.Form.CIRCLE).getFirst().position());
                }), "she missed", fight::hurtByBoss).thenSucceed());
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void whoLeavesEveryCircleDazesGrandmother(GameTestHelper helper) {
        Fight fight = new Fight(helper, "night_burrowers");
        helper.onEachTick(() -> {
            if (fight.boss.act().filter(AbilityKind.RAIL_BREACH::equals).isPresent()) {
                fight.marks(GroundMark.Form.CIRCLE).stream().filter(circle -> circle.distanceTo(fight.crawler) < 5).findFirst()
                        .ifPresent(circle -> fight.stand(farCorner(fight)));
            }
        });
        fight.signature(AbilityKind.RAIL_BREACH, wound -> fight.until(wound, "she is not dazed",
                () -> fight.is(BossLook.Mood.STAGGERED)).thenExecute(() ->
                        helper.assertTrue(fight.arena.level().noCollision(fight.boss), "she is stuck")).thenSucceed());
    }

    private static void standFiveAway(Fight fight, double above) {
        Vec3 inwards = fight.origin.add(7.5, 1, 7.5).subtract(fight.boss.position()).horizontal();
        Vec3 at = fight.boss.position().add((inwards.length() < 0.5 ? new Vec3(1, 0, 0) : inwards.normalize()).scale(5));
        fight.crawler.teleportTo(at.x, fight.origin.y + 1 + above, at.z);
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void theTurntableSweepsWhoeverStandsInItsWay(GameTestHelper helper) {
        Fight fight = new Fight(helper, "night_couplers");
        fight.signature(AbilityKind.RAIL_TURNTABLE, wound -> fight.until(wound, "both arms missed", () -> {
            standFiveAway(fight, 0);
            return fight.hurtByBoss();
        }).thenSucceed());
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void theTurntablePassesUnderWhoeverIsInTheAir(GameTestHelper helper) {
        Fight fight = new Fight(helper, "night_couplers");
        fight.signature(AbilityKind.RAIL_TURNTABLE, wound -> wound.thenExecute(() -> {
            fight.immortal = false;
            fight.crawler.setHealth(fight.crawler.getMaxHealth());
        }).thenExecuteFor(150, () -> {
            standFiveAway(fight, 0.9);
            helper.assertValueEqual(fight.crawler.getHealth(), fight.crawler.getMaxHealth(), "health above the arms");
        }).thenSucceed());
    }

    private static void dodgesEveryLane(GameTestHelper helper, Fight fight, AbilityKind kind) {
        helper.onEachTick(() -> {
            List<? extends GroundMark> lanes = fight.marks(GroundMark.Form.LANE);
            if (fight.boss.act().filter(kind::equals).isPresent() && lanes.stream().anyMatch(lane -> covers(lane, fight.crawler.position(), 0.4))) {
                IntStream.range(0, 27 * 27).mapToObj(i -> fight.origin.add(i % 27 / 2.0 + 0.9, 1, i / 27 / 2.0 + 0.9))
                        .filter(spot -> lanes.stream().noneMatch(lane -> covers(lane, spot, 0.4)))
                        .min(Comparator.comparingDouble(spot -> spot.distanceTo(fight.crawler.position())))
                        .ifPresent(fight::stand);
            }
        });
    }

    private static void standsInTheLane(Fight fight) {
        GroundMark lane = fight.marks(GroundMark.Form.LANE).getFirst();
        fight.stand(lane.position().add(Vec3.directionFromRotation(0, lane.turn()).scale(lane.length() / 2)));
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void theChopperHitsWhoeverStaysOnAMarkedTile(GameTestHelper helper) {
        Fight fight = new Fight(helper, "cold_cuts");
        fight.signature(AbilityKind.COLD_CHOPPING_BOARD, wound -> fight.until(wound.thenExecute(() -> {
            helper.assertValueEqual(fight.marks(GroundMark.Form.LANE).size(), 8, "marked tiles");
            standsInTheLane(fight);
        }), "every chop missed", fight::hurtByBoss).thenSucceed());
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void whoHopsToTheOtherTilesIsNeverChoppedAndTheChopperGetsStuck(GameTestHelper helper) {
        Fight fight = new Fight(helper, "cold_cuts");
        dodgesEveryLane(helper, fight, AbilityKind.COLD_CHOPPING_BOARD);
        fight.boss.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(0);
        fight.signature(AbilityKind.COLD_CHOPPING_BOARD, wound -> fight.until(wound.thenIdle(2).thenExecute(() -> {
            fight.immortal = false;
            fight.crawler.setHealth(fight.crawler.getMaxHealth());
        }), "the cleaver is not stuck", () -> fight.is(BossLook.Mood.STAGGERED)).thenExecute(() ->
                helper.assertValueEqual(fight.crawler.getHealth(), fight.crawler.getMaxHealth(), "health on the other tiles")).thenSucceed());
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void aParcelHitsItsAddresseeUnlessTheyMove(GameTestHelper helper) {
        Fight fight = new Fight(helper, "cold_returns");
        fight.signature(AbilityKind.COLD_MISDELIVERY, wound -> fight.until(wound.thenExecute(() -> fight.stand(farCorner(fight))),
                "every parcel missed", fight::hurtByBoss).thenSucceed());
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void aParcelReturnedToItsSenderDazesTheBoss(GameTestHelper helper) {
        Fight fight = new Fight(helper, "cold_returns");
        fight.signature(AbilityKind.COLD_MISDELIVERY, wound -> fight.until(wound, "it never gets its own parcel", () -> {
            if (fight.boss.act().filter(AbilityKind.COLD_MISDELIVERY::equals).isPresent()) {
                fight.standNearBoss(2);
            }
            return fight.is(BossLook.Mood.STAGGERED);
        }).thenSucceed());
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void theAvalancheRollsOverWhoeverStaysOnItsTrack(GameTestHelper helper) {
        Fight fight = new Fight(helper, "cold_haul");
        fight.signature(AbilityKind.COLD_AVALANCHE, wound -> fight.until(wound.thenExecute(() -> standsInTheLane(fight)),
                "the snowball missed", fight::hurtByBoss).thenSucceed());
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void anAvalancheThatHitsNobodyExhaustsTheMammoth(GameTestHelper helper) {
        Fight fight = new Fight(helper, "cold_haul");
        dodgesEveryLane(helper, fight, AbilityKind.COLD_AVALANCHE);
        fight.signature(AbilityKind.COLD_AVALANCHE, wound -> fight.until(wound, "the mammoth is not dazed",
                () -> fight.is(BossLook.Mood.STAGGERED)).thenSucceed());
    }

    private static Vec3 darkSpot(Fight fight) {
        List<Vec3> lamps = fight.marks(GroundMark.Form.REFUGE).stream().map(Entity::position).toList();
        return IntStream.range(0, 14 * 14)
                .mapToObj(i -> fight.origin.add(i % 14 + 1.5, 1, i / 14 + 1.5))
                .filter(spot -> fight.arena.level().noCollision(fight.crawler.getDimensions(Pose.STANDING).makeBoundingBox(spot)))
                .max(Comparator.comparingDouble(spot -> lamps.stream().mapToDouble(spot::distanceTo).min().orElse(0)))
                .orElseThrow();
    }

    private static Vec3 onFirstRoots(Fight fight, double along, double turn) {
        GroundMark lane = fight.marks(GroundMark.Form.LANE).stream()
                .max(Comparator.comparingDouble(mark -> room(fight, mark, turn))).orElseThrow();
        return lane.position().add(Vec3.directionFromRotation(0, lane.turn() + (float) turn).scale(along));
    }

    private static double room(Fight fight, GroundMark lane, double turn) {
        Vec3 end = fight.arena.where(lane).add(Vec3.directionFromRotation(0, lane.turn() + (float) turn).scale(5));
        return Math.min(Math.min(end.x, 15 - end.x), Math.min(end.z, 15 - end.z));
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void theRootsComeUpWhereTheFirstWaveLeftRoom(GameTestHelper helper) {
        Fight fight = new Fight(helper, "hothouse_hungry_beds");
        fight.signature(AbilityKind.HOTHOUSE_RUNNERS, wound -> wound.thenExecute(() -> {
            helper.assertValueEqual(fight.marks(GroundMark.Form.LANE).size(), 4, "roots at once");
            fight.immortal = false;
            fight.crawler.setHealth(fight.crawler.getMaxHealth());
            fight.stand(onFirstRoots(fight, 5, 45));
        }).thenWaitUntil(() -> helper.assertFalse(fight.boss.isWindingUp(), "no roots")).thenIdle(3).thenExecute(() ->
                helper.assertValueEqual(fight.crawler.getHealth(), fight.crawler.getMaxHealth(), "health between the first roots"))
                .thenIdle(24).thenExecute(() ->
                        helper.assertTrue(fight.hurtByBoss(), "the second wave spares who does not move")).thenSucceed());
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void theDeepBreathPullsAndThenBlowsAwayWhoeverIsNear(GameTestHelper helper) {
        Fight fight = new Fight(helper, "hothouse_damp_order");
        fight.signature(AbilityKind.HOTHOUSE_INHALE, wound -> fight.until(fight.until(wound.thenExecute(() -> fight.standNearBoss(4)),
                "nobody is pulled", () -> {
                    Vec3 way = fight.boss.position().subtract(fight.crawler.position()).horizontal().normalize();
                    return !fight.boss.isWindingUp() && MockCrawlers.timesMoved(fight.crawler, motion -> motion.horizontal().dot(way) > 0.03) > 10;
                }), "the breath hurts nobody", fight::hurtByBoss).thenSucceed());
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void theDeepBreathDoesNotReachBehindAPillar(GameTestHelper helper) {
        Fight fight = new Fight(helper, "hothouse_damp_order");
        fight.signature(AbilityKind.HOTHOUSE_INHALE, wound -> wound.thenExecute(() -> {
            fight.immortal = false;
            for (int y = 1; y < 7; y++) {
                for (int z = 0; z < 15; z++) {
                    fight.arena.set(2, y, z, Blocks.STONE);
                }
            }
            fight.stand(fight.origin.add(0.5, 1, 7.5));
            fight.crawler.setDeltaMovement(Vec3.ZERO);
            fight.crawler.setHealth(fight.crawler.getMaxHealth());
        }).thenExecuteFor(85, () -> helper.assertTrue(fight.crawler.getDeltaMovement().horizontalDistance() < 0.01, "pulled through a wall"))
                .thenExecute(() -> helper.assertValueEqual(fight.crawler.getHealth(), fight.crawler.getMaxHealth(), "health behind the pillar"))
                .thenSucceed());
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void theBellJarFallsWhereItsVictimStoodLast(GameTestHelper helper) {
        Fight fight = new Fight(helper, "hothouse_glass_keepers");
        fight.signature(AbilityKind.HOTHOUSE_BELL_JAR, wound -> fight.until(wound.thenExecute(() -> fight.standNearBoss(6)),
                "the jar missed", () -> !fight.marks(GroundMark.Form.JAR).isEmpty() && fight.hurtByBoss()).thenSucceed());
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void aCollectorUnderItsOwnBellJarIsDazed(GameTestHelper helper) {
        Fight fight = new Fight(helper, "hothouse_glass_keepers");
        helper.onEachTick(() -> {
            if (fight.winds(AbilityKind.HOTHOUSE_BELL_JAR)) {
                fight.standNearBoss(1.2);
            }
        });
        fight.signature(AbilityKind.HOTHOUSE_BELL_JAR, wound -> fight.until(wound, "the Collector is not dazed",
                () -> fight.is(BossLook.Mood.STAGGERED)).thenSucceed());
    }

    private static void holdBoss(Fight fight, Vec3 at) {
        fight.boss.setPos(at.x, fight.origin.y + 1, at.z);
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void aFallingHouseFrontCrushesWhoeverIsUnderIt(GameTestHelper helper) {
        Fight fight = new Fight(helper, "backlot_stunts");
        fight.signature(AbilityKind.BACKLOT_FACADE, wound -> {
            GroundMark[] front = {null};
            GameTestSequence raised = wound.thenWaitUntil(() -> helper.assertFalse(fight.marks(GroundMark.Form.FACADE).isEmpty(), "no front"))
                    .thenExecute(() -> {
                        front[0] = fight.marks(GroundMark.Form.FACADE).getFirst();
                        helper.assertValueEqual(fight.marks(GroundMark.Form.REFUGE).size(), 3, "windows");
                    });
            fight.until(raised.thenExecute(() -> fight.stand(front[0].position().add(Vec3.directionFromRotation(0, front[0].turn()).scale(1)))),
                    "it fell on nobody", fight::hurtByBoss).thenSucceed();
        });
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void whoeverStandsInAWindowIsSparedAndBrunoUnderHisOwnFrontIsDazed(GameTestHelper helper) {
        Fight fight = new Fight(helper, "backlot_stunts");
        GroundMark[] front = {null};
        fight.boss.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(0);
        helper.onEachTick(() -> {
            if (front[0] != null && fight.winds(AbilityKind.BACKLOT_FACADE)) {
                Vec3 ahead = Vec3.directionFromRotation(0, front[0].turn());
                fight.stand(front[0].position().add(ahead.scale(3.5)));
                holdBoss(fight, front[0].position().add(ahead.scale(1.5)));
            }
        });
        fight.signature(AbilityKind.BACKLOT_FACADE, wound -> {
            GameTestSequence raised = wound.thenWaitUntil(() -> helper.assertFalse(fight.marks(GroundMark.Form.FACADE).isEmpty(), "no front"))
                    .thenExecute(() -> {
                        front[0] = fight.marks(GroundMark.Form.FACADE).getFirst();
                        fight.immortal = false;
                    });
            fight.until(raised, "Bruno is not dazed", () -> fight.is(BossLook.Mood.STAGGERED))
                    .thenExecute(() -> helper.assertValueEqual(fight.crawler.getHealth(), fight.crawler.getMaxHealth(), "health in a window")).thenSucceed();
        });
    }

    private static Vec3 mirrored(Fight fight, Vec3 at) {
        return new Vec3(2 * (fight.origin.x + 7.5) - at.x, at.y, 2 * (fight.origin.z + 7.5) - at.z);
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void aStandInWalkedIntoItsMonsterDazesIt(GameTestHelper helper) {
        Fight fight = new Fight(helper, "backlot_props");
        helper.onEachTick(() -> {
            if (fight.boss.act().filter(AbilityKind.BACKLOT_STAND_IN::equals).isPresent()) {
                holdBoss(fight, fight.origin.add(3.5, 1, 3.5));
                fight.stand(mirrored(fight, fight.origin.add(4.5, 1, 4.5)));
            }
        });
        fight.signature(AbilityKind.BACKLOT_STAND_IN, wound -> {
            GameTestSequence doubled = fight.until(wound, "no stand-in", () -> !fight.others().isEmpty()).thenExecute(() -> {
                CrawlCreature dummy = fight.others().getFirst();
                float before = dummy.getHealth();
                fight.hit(dummy, 100);
                helper.assertValueEqual(dummy.getHealth(), before, "health of a stand-in");
            });
            fight.until(doubled, "Zipperback is not dazed", () -> fight.is(BossLook.Mood.STAGGERED)).thenExecute(() -> {
                helper.assertFalse(fight.hurtByBoss(), "hurt from afar");
                helper.assertTrue(fight.others().isEmpty(), "the stand-in stays");
            }).thenSucceed();
        });
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void aStandInHurtsWhoeverIsBesideItWhenItGoesOff(GameTestHelper helper) {
        Fight fight = new Fight(helper, "backlot_props");
        helper.onEachTick(() -> {
            if (fight.boss.act().filter(AbilityKind.BACKLOT_STAND_IN::equals).isPresent()) {
                fight.stand(fight.origin.add(7.5, 1, 7.5));
                holdBoss(fight, fight.origin.add(2, 1, 2));
            }
        });
        fight.signature(AbilityKind.BACKLOT_STAND_IN, wound -> fight.until(wound, "nobody hurt", fight::hurtByBoss).thenSucceed());
    }

    private static int quarter(Fight fight, Vec3 at) {
        return (at.x < fight.origin.x + 7.5 ? 0 : 1) + (at.z < fight.origin.z + 7.5 ? 0 : 2);
    }

    private static Vec3 corner(Fight fight, int quarter) {
        return fight.origin.add(quarter % 2 == 0 ? 2.5 : 12.5, 1, quarter < 2 ? 2.5 : 12.5);
    }

    private static void sitForTheAuteur(GameTestHelper helper, boolean inThePicture, Consumer<Fight> end) {
        Fight fight = new Fight(helper, "backlot_crew");
        List<Integer> shown = new ArrayList<>();
        helper.onEachTick(() -> {
            if (fight.winds(AbilityKind.BACKLOT_SHOT_LIST)) {
                fight.marks(GroundMark.Form.LANE).stream().map(frame -> quarter(fight, frame.position().add(0, 0, 1)))
                        .filter(quarter -> !shown.contains(quarter)).forEach(shown::add);
            }
        });
        fight.signature(AbilityKind.BACKLOT_SHOT_LIST, wound -> {
            GameTestSequence listed = fight.until(wound, "three shots", () -> shown.size() == 3).thenExecute(() -> {
                int spared = IntStream.range(0, 4).filter(quarter -> !shown.contains(quarter)).findFirst().orElseThrow();
                fight.stand(corner(fight, inThePicture ? shown.get(2) : spared));
            });
            listed.thenWaitUntil(() -> helper.assertTrue(fight.boss.act().filter(AbilityKind.BACKLOT_SHOT_LIST::equals).isEmpty(), "it never ends"))
                    .thenExecute(() -> end.accept(fight)).thenSucceed();
        });
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void whoeverIsInNoShotSpoilsTheListAndTheAuteurIsDazed(GameTestHelper helper) {
        sitForTheAuteur(helper, false, fight -> {
            helper.assertFalse(fight.hurtByBoss(), "hurt outside the picture");
            helper.assertTrue(fight.is(BossLook.Mood.STAGGERED), "the Auteur is not dazed");
        });
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void whoeverForgetsTheOrderOfTheShotsIsInOne(GameTestHelper helper) {
        sitForTheAuteur(helper, true, fight -> {
            helper.assertTrue(fight.hurtByBoss(), "not in the picture");
            helper.assertFalse(fight.is(BossLook.Mood.STAGGERED), "dazed after a good shot");
        });
    }

    private static boolean hasSwapped(Fight fight) {
        return fight.boss.act().filter(AbilityKind.BACKLOT_RECAST::equals).isPresent() && !fight.boss.isWindingUp();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void aRecastPutsItsVictimInItsOldPlaceAndThatBlowsUp(GameTestHelper helper) {
        Fight fight = new Fight(helper, "backlot_extras");
        Vec3[] old = {null};
        fight.signature(AbilityKind.BACKLOT_RECAST, wound -> {
            GameTestSequence marked = wound.thenWaitUntil(() -> helper.assertFalse(fight.ownMarks(GroundMark.Form.CIRCLE).isEmpty(), "no mark"))
                    .thenExecute(() -> {
                        stillFacing(fight);
                        old[0] = fight.ownMarks(GroundMark.Form.CIRCLE).getFirst().position();
                        fight.stand(fight.origin.add(2.5, 1, 2.5));
                    });
            fight.until(marked, "no swap", () -> hasSwapped(fight)).thenExecute(() -> {
                helper.assertTrue(fight.crawler.position().subtract(old[0]).horizontalDistance() < 0.5, "the Crawler is not in its old place");
                helper.assertTrue(fight.boss.position().subtract(fight.origin.add(2.5, 1, 2.5)).horizontalDistance() < 3, "the Boss is elsewhere");
            }).thenExecuteFor(PROMISED_TO_GET_AWAY, () ->
                    helper.assertValueEqual(fight.crawler.getHealth(), fight.crawler.getMaxHealth(), "health before the old place blows up"))
                    .thenWaitUntil(() -> helper.assertTrue(fight.hurtByBoss() && fight.crawler.getHealth() <= fight.crawler.getMaxHealth() - 25,
                    "the old place did no harm")).thenSucceed();
        });
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void whoeverRunsOutOfTheOldPlaceIsSparedAndTheCastIsDazed(GameTestHelper helper) {
        Fight fight = new Fight(helper, "backlot_extras");
        AtomicReference<Vec3> spot = new AtomicReference<>();
        fight.signature(AbilityKind.BACKLOT_RECAST, wound -> {
            GameTestSequence marked = wound.thenWaitUntil(() -> helper.assertFalse(fight.ownMarks(GroundMark.Form.REFUGE).isEmpty(), "no way out"))
                    .thenExecute(() -> {
                        stillFacing(fight);
                        spot.set(fight.ownMarks(GroundMark.Form.REFUGE).getFirst().position());
                        helper.onEachTick(() -> {
                            if (hasSwapped(fight)) {
                                fight.stand(spot.get());
                            }
                        });
                    });
            fight.until(marked, "the Cast is not dazed", () -> fight.is(BossLook.Mood.STAGGERED)).thenExecute(() ->
                    helper.assertValueEqual(fight.crawler.getHealth(), fight.crawler.getMaxHealth(), "health outside the blast"))
                    .thenSucceed();
        });
    }

    private static void standUnderTheArcs(GameTestHelper helper, boolean onALine) {
        Fight fight = new Fight(helper, "backlot_weather");
        AtomicReference<Vec3> spot = new AtomicReference<>();
        GroundMark.Form form = onALine ? GroundMark.Form.LANE : GroundMark.Form.REFUGE;
        fight.signature(AbilityKind.BACKLOT_ARC_WEB, wound -> {
            GameTestSequence marked = wound.thenWaitUntil(() -> helper.assertFalse(fight.ownMarks(form).isEmpty(), "no web"))
                    .thenExecute(() -> {
                        stillFacing(fight);
                        GroundMark mark = fight.ownMarks(form).getFirst();
                        spot.set(onALine ? along(mark, mark.length() / 2) : mark.position());
                        helper.onEachTick(() -> fight.stand(spot.get()));
                    });
            fight.until(marked, onALine ? "the arcs did no harm" : "Thunderhead is not dazed",
                    () -> onALine ? fight.hurtByBoss() && fight.crawler.getHealth() <= fight.crawler.getMaxHealth() - 25
                            : fight.is(BossLook.Mood.STAGGERED))
                    .thenExecute(() -> helper.assertTrue(onALine || fight.crawler.getHealth() == fight.crawler.getMaxHealth(), "hurt between the arcs"))
                    .thenSucceed();
        });
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void thunderheadsArcsCatchWhoeverStandsOnALine(GameTestHelper helper) {
        standUnderTheArcs(helper, true);
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void thunderheadsArcsSpareWhoeverStandsInAMesh(GameTestHelper helper) {
        standUnderTheArcs(helper, false);
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void theProducerDoesWhatHisVassalsDid(GameTestHelper helper) {
        Fight fight = new Fight(helper, "backlot_stage_one");
        fight.signature(AbilityKind.BACKLOT_FACADE, wound -> fight.until(wound.thenExecute(() ->
                fight.boss.setHealth(fight.boss.getMaxHealth() / 2)), "no arcs", () -> fight.winds(AbilityKind.BACKLOT_ARC_WEB))
                .thenSucceed());
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void theSequelDoesWhatItsVassalsDid(GameTestHelper helper) {
        Fight fight = new Fight(helper, "backlot_stage_two");
        fight.signature(AbilityKind.BACKLOT_STAND_IN, wound -> fight.until(fight.until(wound.thenExecute(() ->
                fight.boss.setHealth(fight.boss.getMaxHealth() / 2)), "no shots", () -> fight.winds(AbilityKind.BACKLOT_SHOT_LIST))
                .thenExecute(() -> fight.boss.setHealth(fight.boss.getMaxHealth() / 5)), "no recast",
                () -> fight.winds(AbilityKind.BACKLOT_RECAST)).thenSucceed());
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void aShotFromTheDoorwayDoesNotHurtABoss(GameTestHelper helper) {
        Fight fight = new Fight(helper, "marble_goblins");
        int x = fight.arena.origin().getX();
        int z = fight.arena.origin().getZ();
        fight.fighting().thenExecute(() -> {
            Territory.bindTo(fight.boss, new Lair(x + 3, z - 1, x + 16, z + 16));
            float before = fight.boss.getHealth();
            fight.stand(fight.origin.add(2.6, 1, 7.5));
            fight.hit(fight.boss, 7);
            helper.assertValueEqual(fight.boss.getHealth(), before, "health after a shot from the doorway");
            fight.stand(fight.origin.add(3.2, 1, 7.5));
            fight.hit(fight.boss, 7);
            helper.assertTrue(fight.boss.getHealth() < before, "no harm from inside the Lair");
        }).thenSucceed();
    }

    private static void wallIn(Fight fight, Consumer<BlockPos> place) {
        fight.stand(fight.origin.add(1.5, 1, 7.5));
        fight.boss.setPos(fight.origin.add(11, 1, 7.5));
        for (int y = 1; y < 4; y++) {
            for (int x = 0; x < 3; x++) {
                for (int z = 6; z < 9; z++) {
                    if (x != 1 || z != 7 || y == 3) {
                        place.accept(fight.arena.origin().offset(x, y, z));
                    }
                }
            }
        }
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void aBossBreaksTheWallsACrawlerPuts(GameTestHelper helper) {
        Fight fight = new Fight(helper, "marble_goblins");
        Map<BlockPos, BlockState> before = new HashMap<>();
        fight.fighting().thenExecute(() -> {
            fight.arena.set(4, 1, 7, Blocks.STONE);
            before.putAll(fight.arena.blocks());
            ItemStack stones = new ItemStack(Items.COBBLESTONE, 64);
            fight.crawler.setItemInHand(InteractionHand.MAIN_HAND, stones);
            wallIn(fight, at -> {
                fight.crawler.gameMode.useItemOn(fight.crawler, fight.arena.level(), stones, InteractionHand.MAIN_HAND,
                        new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false));
                helper.assertTrue(fight.arena.level().getBlockState(at).is(Blocks.COBBLESTONE), "nothing placed at " + at);
            });
        }).thenWaitUntil(() -> helper.assertTrue(fight.boss.hasLineOfSight(fight.crawler), "the Crawler is still hidden"))
                .thenExecute(() -> {
                    helper.assertTrue(fight.is(BossLook.Mood.FIGHTING), "the Boss is " + fight.boss.bossLook());
                    fight.arena.blocks().forEach((at, block) -> helper.assertTrue(block.is(Blocks.COBBLESTONE) || block.equals(before.get(at)),
                            "the Boss changed what no Crawler placed at " + at));
                })
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void aBossThatCannotGetAtAHiddenCrawlerStartsOver(GameTestHelper helper) {
        Fight fight = new Fight(helper, "marble_goblins");
        Map<BlockPos, BlockState> before = new HashMap<>();
        fight.until(fight.fighting().thenExecute(() -> {
            fight.hit(fight.boss, 20);
            wallIn(fight, at -> fight.arena.level().setBlockAndUpdate(at, Blocks.STONE.defaultBlockState()));
            before.putAll(fight.arena.blocks());
        }), "the fight goes on", () -> fight.is(BossLook.Mood.CALM))
                .thenExecute(() -> {
                    helper.assertValueEqual(fight.boss.getHealth(), fight.boss.getMaxHealth(), "health");
                    helper.assertTrue(before.equals(fight.arena.blocks()), "the Boss broke the Structure");
                })
                .thenExecuteFor(100, () -> helper.assertTrue(fight.is(BossLook.Mood.CALM), "it fights a Crawler it cannot see"))
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void aBossStaysWhenTheWorldTurnsPeaceful(GameTestHelper helper) {
        Fight fight = new Fight(helper, "marble_goblins");
        MinecraftServer server = fight.arena.level().getServer();
        Difficulty before = server.getWorldData().getDifficulty();
        fight.fighting().thenExecute(() -> server.setDifficulty(Difficulty.PEACEFUL, true))
                .thenIdle(10)
                .thenExecute(() -> {
                    server.setDifficulty(before, true);
                    helper.assertFalse(fight.boss.isRemoved(), "the Boss is gone");
                })
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void noVehicleTakesABossOutOfItsLair(GameTestHelper helper) {
        Fight fight = new Fight(helper, "ghost_bandits");
        Minecart cart = EntityTypes.MINECART.create(fight.arena.level(), EntitySpawnReason.COMMAND);
        fight.fighting().thenExecute(() -> {
            cart.setPos(fight.boss.position());
            fight.arena.level().addFreshEntity(cart);
            helper.assertFalse(fight.boss.startRiding(cart), "the Boss got in");
        }).thenExecuteFor(20, () -> helper.assertFalse(fight.boss.isPassenger(), "the Boss rides")).thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void aBlowBeforeTheDecoysStandDoesNotEndTheShellGame(GameTestHelper helper) {
        Fight fight = new Fight(helper, "ghost_bandits");
        fight.signature(AbilityKind.DECOYS, wound -> fight.until(wound.thenExecute(() -> fight.hit(fight.boss, 5)), "no decoys",
                () -> decoys(fight).size() >= 2 && !fight.is(BossLook.Mood.STAGGERED)).thenSucceed());
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void aDecoyFeedsNoPassive(GameTestHelper helper) {
        Fight fight = new Fight(helper, "ghost_bandits");
        MinecraftServer server = fight.arena.level().getServer();
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withEntity(fight.crawler), "crawl calling party_popper");
        Mob[] near = new Mob[1];
        fight.signature(AbilityKind.DECOYS, wound -> fight.until(wound, "no decoys", () -> decoys(fight).size() >= 2)
                .thenExecute(() -> {
                    CrawlCreature decoy = decoys(fight).getFirst();
                    Vec3 at = fight.arena.where(decoy);
                    Vec3 behind = at.subtract(fight.arena.where(fight.crawler)).horizontal().normalize().add(at);
                    near[0] = fight.arena.dummy(behind.x, behind.z);
                    decoy.hurtServer(fight.arena.level(), fight.arena.level().damageSources().source(Arms.BLAST_DAMAGE, fight.crawler), 5);
                    helper.assertTrue(decoy.isDeadOrDying(), "the decoy lives");
                })
                .thenIdle(20)
                .thenExecute(() -> helper.assertValueEqual(near[0].getHealth(), near[0].getMaxHealth(), "health beside the decoy"))
                .thenSucceed());
    }

    private static Vec3 untouched(Fight fight) {
        List<? extends GroundMark> lanes = fight.marks(GroundMark.Form.LANE);
        return IntStream.range(0, 14 * 14)
                .mapToObj(i -> fight.origin.add(i % 14 + 1, 1, i / 14 + 1))
                .max(Comparator.comparingDouble(spot -> lanes.stream().mapToDouble(lane -> besides(lane, spot)).min().orElse(0)))
                .orElseThrow();
    }

    private static double besides(GroundMark lane, Vec3 spot) {
        Vec3 way = Vec3.directionFromRotation(0, lane.turn());
        Vec3 there = spot.subtract(lane.position()).horizontal();
        double along = Math.clamp(there.dot(way), 0, lane.length());
        return there.distanceTo(way.scale(along)) - lane.halfWidth();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void theChainSweepsWhoeverStaysOnTheFloor(GameTestHelper helper) {
        Fight fight = new Fight(helper, "arcade_salvage_crew");
        fight.signature(AbilityKind.SWEEP, wound -> fight.until(wound.thenExecute(() -> {
            fight.standNearBoss(4);
            fight.crawler.setLastHurtByMob(null);
        }), "the chain missed", () -> fight.boss.act().filter(AbilityKind.SWEEP::equals).isPresent() && !fight.boss.isWindingUp()
                && fight.hurtByBoss()).thenSucceed());
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void theChainPassesUnderWhoeverIsOffTheFloorAndThrowsTheDiver(GameTestHelper helper) {
        Fight fight = new Fight(helper, "arcade_salvage_crew");
        helper.onEachTick(() -> {
            if (fight.boss.act().filter(AbilityKind.SWEEP::equals).isPresent()) {
                fight.crawler.teleportTo(fight.origin.x + 1.5, fight.origin.y + 1.8, fight.origin.z + 1.5);
            }
        });
        fight.signature(AbilityKind.SWEEP, wound -> fight.until(wound, "the diver is steady", () -> fight.is(BossLook.Mood.STAGGERED))
                .thenSucceed());
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void theCarouselRunsDownWhoeverStaysOnItsLine(GameTestHelper helper) {
        Fight fight = new Fight(helper, "arcade_shoplifters");
        fight.signature(AbilityKind.CAROM, wound -> fight.until(wound.thenExecute(() ->
                helper.assertTrue(fight.marks(GroundMark.Form.LANE).size() > 1, "the ride has no rebound")),
                "the carousel missed", fight::hurtByBoss).thenSucceed());
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void theCarouselIsDizzyWhenEverybodyStoodBesideItsLines(GameTestHelper helper) {
        Fight fight = new Fight(helper, "arcade_shoplifters");
        fight.signature(AbilityKind.CAROM, wound -> fight.until(wound.thenIdle(2).thenExecute(() -> fight.stand(untouched(fight))),
                "the carousel is steady", () -> fight.is(BossLook.Mood.STAGGERED)).thenSucceed());
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void theWaveSparesOnlyItsGaps(GameTestHelper helper) {
        Fight fight = new Fight(helper, "arcade_chorus");
        fight.signature(AbilityKind.BREAKER, wound -> fight.until(wound.thenIdle(2).thenExecute(() -> {
            fight.immortal = false;
            fight.stand(untouched(fight));
            fight.crawler.setHealth(fight.crawler.getMaxHealth());
        }), "the wave never breaks", () -> fight.boss.act().isEmpty())
                .thenExecute(() -> helper.assertValueEqual(fight.crawler.getHealth(), fight.crawler.getMaxHealth(), "health in the gap"))
                .thenExecute(() -> fight.immortal = true)
                .thenWaitUntil(() -> helper.assertTrue(fight.winds(AbilityKind.BREAKER), "no second wave"))
                .thenIdle(2)
                .thenExecute(() -> {
                    GroundMark lane = fight.marks(GroundMark.Form.LANE).getFirst();
                    fight.stand(lane.position().add(Vec3.directionFromRotation(0, lane.turn()).scale(7)));
                    fight.immortal = false;
                    fight.crawler.setHealth(fight.crawler.getMaxHealth());
                })
                .thenWaitUntil(() -> helper.assertTrue(fight.crawler.getHealth() < fight.crawler.getMaxHealth(), "the wave missed"))
                .thenSucceed());
    }

    private static Vec3 along(Fight fight, GroundMark lane, double distance) {
        return lane.position().add(Vec3.directionFromRotation(0, lane.turn()).scale(distance)).add(0, fight.origin.y + 1 - lane.getY(), 0);
    }

    private static void duringTheStrikeStandAt(Fight fight, AbilityKind kind, GroundMark.Form form, Function<GroundMark, Vec3> where) {
        fight.helper.onEachTick(() -> {
            if (fight.boss.act().filter(kind::equals).isPresent() && !fight.boss.isWindingUp()) {
                fight.ownMarks(form).stream().findFirst().ifPresent(mark -> fight.stand(where.apply(mark)));
            }
        });
    }

    private static Fight harmlessFight(GameTestHelper helper, String faction) {
        Fight fight = new Fight(helper, faction);
        harmlessButForItsSignature(fight);
        return fight;
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void aShatteringStatueHitsWhoeverStandsStraightOfIt(GameTestHelper helper) {
        Fight fight = harmlessFight(helper, "cold_sculptors");
        duringTheStrikeStandAt(fight, AbilityKind.STATUE_GARDEN, GroundMark.Form.LANE, lane -> along(fight, lane, lane.length() / 2));
        fight.signature(AbilityKind.STATUE_GARDEN, wound -> fight.until(wound.thenExecute(mortal(fight)), "every shard missed",
                fight::hurtByBoss).thenSucceed());
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void whoStandsDiagonalFromEachStatueIsSparedAndTheSculptorIsDazed(GameTestHelper helper) {
        Fight fight = harmlessFight(helper, "cold_sculptors");
        duringTheStrikeStandAt(fight, AbilityKind.STATUE_GARDEN, GroundMark.Form.REFUGE, GroundMark::position);
        fight.signature(AbilityKind.STATUE_GARDEN, wound -> fight.until(wound.thenExecute(() -> {
            fight.clearTheAir();
            mortal(fight).run();
        }), "the Sculptor is not dazed", () -> fight.is(BossLook.Mood.STAGGERED))
                .thenExecute(() -> unhurt(helper, fight, "on the diagonal")).thenSucceed());
    }

    private static Vec3 middleOfTheBrink(Fight fight, GroundMark brink) {
        return along(fight, brink, brink.length() / 2);
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void theTiltedFloorHurtsWhoeverEndsUpAtItsRedEdge(GameTestHelper helper) {
        Fight fight = harmlessFight(helper, "cold_stock");
        duringTheStrikeStandAt(fight, AbilityKind.TILT, GroundMark.Form.BRINK, brink -> middleOfTheBrink(fight, brink));
        fight.signature(AbilityKind.TILT, wound -> fight.until(wound.thenExecute(mortal(fight)), "the edge did no harm",
                fight::hurtByBoss).thenSucceed());
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void whoKeepsUphillIsSparedAndTheDirectorIsDazed(GameTestHelper helper) {
        Fight fight = harmlessFight(helper, "cold_stock");
        duringTheStrikeStandAt(fight, AbilityKind.TILT, GroundMark.Form.BRINK, brink -> {
            Vec3 middle = middleOfTheBrink(fight, brink);
            return new Vec3(2 * (fight.origin.x + 7.5) - middle.x, middle.y, 2 * (fight.origin.z + 7.5) - middle.z);
        });
        fight.signature(AbilityKind.TILT, wound -> fight.until(wound.thenExecute(() -> {
            fight.clearTheAir();
            mortal(fight).run();
        }), "the Director is not dazed", () -> fight.is(BossLook.Mood.STAGGERED))
                .thenExecute(() -> unhurt(helper, fight, "uphill")).thenSucceed());
    }

    private static List<? extends FinaleProp> props(Fight fight, String look) {
        return fight.arena.level().getEntities(CreatureTypes.FINALE_PROP.get(), prop -> prop.look().equals(look));
    }

    private static void harmlessButForItsSignature(Fight fight) {
        fight.boss.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(0);
    }

    private static Runnable mortal(Fight fight) {
        return () -> {
            fight.immortal = false;
            fight.crawler.setHealth(fight.crawler.getMaxHealth());
        };
    }

    private static void unhurt(GameTestHelper helper, Fight fight, String how) {
        helper.assertValueEqual(fight.crawler.getHealth(), fight.crawler.getMaxHealth(), "health " + how);
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void whoHasNoChairWhenTheMusicStopsIsHurt(GameTestHelper helper) {
        Fight fight = new Fight(helper, "finale_court");
        harmlessButForItsSignature(fight);
        helper.onEachTick(() -> {
            if (fight.boss.act().filter(AbilityKind.FINALE_CHAIRS::equals).isPresent()) {
                fight.standNearBoss(1);
            }
        });
        fight.signature(AbilityKind.FINALE_CHAIRS, wound -> fight.until(wound, "nobody is hurt", fight::hurtByBoss).thenSucceed());
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void whoAlwaysFindsAChairAndThenTheThroneDazesTheDuke(GameTestHelper helper) {
        Fight fight = new Fight(helper, "finale_court");
        harmlessButForItsSignature(fight);
        helper.onEachTick(() -> {
            List<? extends GroundMark> chairs = fight.marks(GroundMark.Form.REFUGE);
            List<? extends FinaleProp> thrones = props(fight, "throne");
            if (!chairs.isEmpty()) {
                fight.stand(thrones.isEmpty() ? chairs.getFirst().position() : thrones.getFirst().position());
            }
        });
        fight.signature(AbilityKind.FINALE_CHAIRS, wound -> fight.until(wound.thenIdle(20).thenExecute(mortal(fight)),
                "the Duke is not dazed", () -> fight.is(BossLook.Mood.STAGGERED))
                .thenExecute(() -> unhurt(helper, fight, "on the chairs"))
                .thenIdle(60).thenExecute(() -> helper.assertTrue(fight.is(BossLook.Mood.STAGGERED), "a lost throne is soon forgotten")).thenSucceed());
    }

    private static Vec3 besideAKeg(Fight fight) {
        List<Vec3> kegs = fight.ownMarks(GroundMark.Form.CIRCLE).stream().map(Entity::position).toList();
        Vec3 keg = kegs.getFirst();
        return IntStream.range(0, 15).boxed()
                .flatMap(x -> IntStream.range(0, 15).mapToObj(z -> fight.origin.add(x + 0.5, 1, z + 0.5)))
                .filter(at -> at.subtract(keg).horizontalDistance() < 3.5)
                .filter(at -> kegs.stream().allMatch(end -> awayFromTheLine(at, fight.boss.position(), end) > 1.6))
                .min(Comparator.comparingDouble(at -> at.subtract(keg).horizontalDistance())).orElseThrow();
    }

    private static double awayFromTheLine(Vec3 at, Vec3 from, Vec3 to) {
        Vec3 way = to.subtract(from).multiply(1, 0, 1);
        Vec3 off = at.subtract(from).multiply(1, 0, 1);
        double along = Math.clamp(off.dot(way) / way.lengthSqr(), 0, 1);
        return off.subtract(way.scale(along)).length();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void aKegWhoseSparkArrivesHurtsWhoeverIsNear(GameTestHelper helper) {
        Fight fight = new Fight(helper, "finale_fire");
        harmlessButForItsSignature(fight);
        fight.signature(AbilityKind.FINALE_POWDER_TRAIL, wound -> fight.until(wound.thenExecute(() -> {
            helper.assertValueEqual(fight.marks(GroundMark.Form.FUSE).size(), 3, "fuses");
            fight.stand(besideAKeg(fight));
        }), "no keg goes off", fight::hurtByBoss).thenSucceed());
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void stampingOutEverySparkDazesMadameFlashpoint(GameTestHelper helper) {
        Fight fight = new Fight(helper, "finale_fire");
        harmlessButForItsSignature(fight);
        helper.onEachTick(() -> props(fight, "spark").stream().findFirst().ifPresent(spark -> fight.stand(spark.position())));
        fight.signature(AbilityKind.FINALE_POWDER_TRAIL, wound -> fight.until(wound, "she is not dazed",
                () -> fight.is(BossLook.Mood.STAGGERED))
                .thenExecute(() -> helper.assertTrue(fight.marks(GroundMark.Form.CIRCLE).isEmpty(), "a keg is still marked")).thenSucceed());
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void whoIgnoresTheMedleyIsHit(GameTestHelper helper) {
        Fight fight = new Fight(helper, "finale_champions");
        harmlessButForItsSignature(fight);
        helper.onEachTick(() -> fight.crawler.setOnGround(true));
        fight.signature(AbilityKind.FINALE_GREATEST_HITS, wound -> fight.until(wound.thenExecute(() -> fight.standNearBoss(3)),
                "every number missed", fight::hurtByBoss).thenSucceed());
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void whoAnswersEveryNumberOfTheMedleyIsNeverHitAndTiresTheChampion(GameTestHelper helper) {
        Fight fight = new Fight(helper, "finale_champions");
        harmlessButForItsSignature(fight);
        helper.onEachTick(() -> {
            if (!fight.marks(GroundMark.Form.HOP).isEmpty()) {
                fight.leap();
            } else if (!fight.marks(GroundMark.Form.CIRCLE).isEmpty()) {
                fight.standNearBoss(6.5);
            } else if (!fight.marks(GroundMark.Form.RING).isEmpty()) {
                fight.standNearBoss(3);
            }
        });
        fight.signature(AbilityKind.FINALE_GREATEST_HITS, wound -> fight.until(wound.thenIdle(20).thenExecute(mortal(fight)),
                "the champion is not tired", () -> fight.is(BossLook.Mood.STAGGERED))
                .thenExecute(() -> unhurt(helper, fight, "with the right answers")).thenSucceed());
    }
}
