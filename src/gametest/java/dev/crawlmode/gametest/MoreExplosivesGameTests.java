package dev.crawlmode.gametest;

import dev.crawlmode.arms.Arms;
import dev.crawlmode.arms.ThrownExplosive;
import dev.crawlmode.engine.arms.Arsenal;
import dev.crawlmode.engine.arms.Explosive;
import dev.crawlmode.engine.arms.Payload;
import dev.crawlmode.npc.CrawlNpc;
import dev.crawlmode.npc.NpcTypes;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

final class MoreExplosivesGameTests {
    private static final List<Explosive> EXPLOSIVES = Arsenal.shipped().explosives();
    private static final float EAST = -90;
    private static final float WEST = 90;
    private static final float DOWN_AT_THE_FLOOR = 50;
    private static final int TICKS_EACH = 110;
    private static final int LONG_LIMIT = 2400;

    private MoreExplosivesGameTests() {}

    private static void enclose(GameTestHelper helper) {
        BlockPos.betweenClosed(0, 1, 0, 8, 4, 8).forEach(pos -> {
            if (pos.getX() == 0 || pos.getX() == 8 || pos.getZ() == 0 || pos.getZ() == 8) {
                helper.setBlock(pos, Blocks.GLASS);
            }
        });
    }

    private static ServerPlayer thrower(GameTestHelper helper, String id, float pitch) {
        enclose(helper);
        ServerPlayer thrower = ArmsBench.crawlerHolding(helper, id);
        ArmsBench.turn(thrower, EAST, pitch);
        return thrower;
    }

    private static Mob tough(GameTestHelper helper, int x, int z) {
        return ArmsBench.tough(ArmsBench.monster(helper, x, z));
    }

    private static List<? extends Entity> thrown(GameTestHelper helper) {
        return helper.getEntities(Arms.THROWN_EXPLOSIVE.get());
    }

    private static void assertNothingLeft(GameTestHelper helper) {
        helper.assertTrue(thrown(helper).isEmpty(), "still waiting to go off");
    }

    @CrawlGameTest
    static void plusOneRidesOnTheMonsterItHits(GameTestHelper helper) {
        ServerPlayer thrower = thrower(helper, "plus_one", 5);
        Mob carrier = tough(helper, 5, 4);
        Mob friend = tough(helper, 7, 7);
        ArmsBench.use(thrower);
        thrower.snapTo(helper.absoluteVec(new Vec3(1.5, 1, 1.5)));
        helper.startSequence()
                .thenIdle(25)
                .thenExecute(() -> {
                    helper.assertValueEqual(ArmsBench.lost(carrier), 0.0F, "harm before the fuse ends");
                    carrier.snapTo(helper.absoluteVec(new Vec3(6.5, 1, 7.2)));
                })
                .thenWaitUntil(() -> ArmsBench.assertHurt(helper, List.of(carrier, friend)))
                .thenExecute(() -> ArmsBench.assertUnhurt(helper, thrower))
                .thenSucceed();
    }

    @CrawlGameTest
    static void rollingStockRunsMonstersOverAndExplodesAtTheWall(GameTestHelper helper) {
        ServerPlayer thrower = thrower(helper, "rolling_stock", 30);
        Mob first = tough(helper, 4, 4);
        ArmsBench.use(thrower);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(ArmsBench.lost(first) > 4 && ArmsBench.lost(first) < 7, "harm of being run over"))
                .thenExecute(() -> helper.assertFalse(thrown(helper).isEmpty(), "it stopped at the first monster"))
                .thenWaitUntil(() -> assertNothingLeft(helper))
                .thenExecute(() -> ArmsBench.assertWallStands(helper))
                .thenSucceed();
    }

    @CrawlGameTest
    static void extendedFamilyGoesOffSeveralTimes(GameTestHelper helper) {
        ServerPlayer thrower = thrower(helper, "extended_family", DOWN_AT_THE_FLOOR);
        List<Mob> monsters = List.of(tough(helper, 5, 4), tough(helper, 5, 5), tough(helper, 4, 3));
        ArmsBench.use(thrower);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertValueEqual(thrown(helper).size(), 6, "little ones"))
                .thenWaitUntil(() -> assertNothingLeft(helper))
                .thenExecute(() -> helper.assertTrue(monsters.stream().anyMatch(monster -> ArmsBench.lost(monster) > 7),
                        "no monster was hit twice"))
                .thenSucceed();
    }

    @CrawlGameTest
    static void onMyCueWaitsUntilTheThrowerCrouches(GameTestHelper helper) {
        ServerPlayer thrower = thrower(helper, "on_my_cue", DOWN_AT_THE_FLOOR);
        thrower.setShiftKeyDown(true);
        Mob monster = tough(helper, 5, 4);
        ArmsBench.use(thrower);
        helper.startSequence()
                .thenIdle(40)
                .thenExecute(() -> {
                    helper.assertValueEqual(ArmsBench.lost(monster), 0.0F, "harm before the cue, crouching since the throw");
                    thrower.setShiftKeyDown(false);
                })
                .thenIdle(3)
                .thenExecute(() -> thrower.setShiftKeyDown(true))
                .thenWaitUntil(() -> ArmsBench.assertHurt(helper, List.of(monster)))
                .thenExecute(() -> assertNothingLeft(helper))
                .thenSucceed();
    }

    @CrawlGameTest
    static void onlyThreeWaitForACueAtOnce(GameTestHelper helper) {
        ServerPlayer thrower = thrower(helper, "on_my_cue", DOWN_AT_THE_FLOOR);
        for (int i = 0; i < 4; i++) {
            thrower.setItemInHand(InteractionHand.MAIN_HAND, ArmsBench.stack("on_my_cue"));
            thrower.getCooldowns().removeCooldown(thrower.getCooldowns().getCooldownGroup(thrower.getMainHandItem()));
            ArmsBench.use(thrower);
        }
        helper.assertValueEqual(thrown(helper).size(), 3, "charges out");
        helper.assertFalse(thrower.getMainHandItem().isEmpty(), "the refused one was spent");
        helper.succeed();
    }

    private static GameTestSequence flash(GameTestHelper helper, ServerPlayer thrower, Mob monster, float facing) {
        monster.setTarget(thrower);
        ArmsBench.use(thrower);
        ArmsBench.turn(thrower, facing, 0);
        return helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(monster.hasEffect(Arms.DAZZLED), "the monster is not dazzled"))
                .thenExecute(() -> {
                    monster.setTarget(thrower);
                    helper.assertTrue(monster.getTarget() == null, "a dazzled monster found its target");
                });
    }

    @CrawlGameTest
    static void flashPhotographyBlindsAThrowerWhoWatches(GameTestHelper helper) {
        ServerPlayer thrower = thrower(helper, "flash_photography", DOWN_AT_THE_FLOOR);
        flash(helper, thrower, tough(helper, 6, 4), EAST)
                .thenExecute(() -> helper.assertTrue(thrower.hasEffect(MobEffects.BLINDNESS), "looking at it does nothing"))
                .thenSucceed();
    }

    @CrawlGameTest
    static void flashPhotographySparesAThrowerWhoLooksAway(GameTestHelper helper) {
        ServerPlayer thrower = thrower(helper, "flash_photography", DOWN_AT_THE_FLOOR);
        flash(helper, thrower, tough(helper, 6, 4), WEST)
                .thenExecute(() -> helper.assertFalse(thrower.hasEffect(MobEffects.BLINDNESS), "blind without looking"))
                .thenSucceed();
    }

    @CrawlGameTest
    static void groupTherapyHealsCrawlersByTheMonstersItHurts(GameTestHelper helper) {
        ServerPlayer thrower = thrower(helper, "group_therapy", DOWN_AT_THE_FLOOR);
        ServerPlayer companion = ArmsBench.companion(helper, 4.5, 2.5);
        List<Mob> monsters = List.of(tough(helper, 5, 4), tough(helper, 5, 5));
        thrower.setHealth(5);
        companion.setHealth(5);
        ArmsBench.use(thrower);
        helper.startSequence()
                .thenWaitUntil(() -> ArmsBench.assertHurt(helper, monsters))
                .thenExecute(() -> {
                    helper.assertTrue(thrower.getHealth() >= 9, "health of the thrower " + thrower.getHealth());
                    helper.assertTrue(companion.getHealth() >= 9, "health of the companion " + companion.getHealth());
                })
                .thenSucceed();
    }

    @CrawlGameTest
    static void aHealingBombInsideAMonsterGoesOffOnce(GameTestHelper helper) {
        ServerPlayer thrower = thrower(helper, "group_therapy", DOWN_AT_THE_FLOOR);
        Mob monster = tough(helper, 5, 4);
        thrower.setHealth(5);
        ThrownExplosive bomb = helper.spawn(Arms.THROWN_EXPLOSIVE.get(), new BlockPos(5, 1, 4));
        bomb.setItem(ArmsBench.stack("group_therapy"));
        bomb.setOwner(thrower);
        bomb.snapTo(monster.getBoundingBox().getCenter());
        helper.startSequence()
                .thenWaitUntil(() -> ArmsBench.assertHurt(helper, List.of(monster)))
                .thenIdle(5)
                .thenExecute(() -> {
                    helper.assertValueEqual(thrower.getHealth(), 7.0F, "health after one monster");
                    assertNothingLeft(helper);
                })
                .thenSucceed();
    }

    @CrawlGameTest
    static void propDepartmentMakesBlowsSofter(GameTestHelper helper) {
        ServerPlayer thrower = thrower(helper, "prop_department", DOWN_AT_THE_FLOOR);
        Mob monster = tough(helper, 5, 4);
        ArmsBench.use(thrower);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(monster.hasEffect(Arms.RUBBER_PROPS), "still armed"))
                .thenExecute(() -> {
                    thrower.setHealth(20);
                    ArmsBench.strikeBack(thrower, monster, 10);
                    helper.assertValueEqual(thrower.getHealth(), 16.0F, "health after a blow of 10 with rubber");
                })
                .thenSucceed();
    }

    @CrawlGameTest
    static void gasLeakWaitsForAnythingThatBurns(GameTestHelper helper) {
        ServerPlayer thrower = thrower(helper, "gas_leak", DOWN_AT_THE_FLOOR);
        Mob monster = tough(helper, 5, 4);
        ArmsBench.use(thrower);
        helper.startSequence()
                .thenIdle(50)
                .thenExecute(() -> {
                    helper.assertValueEqual(ArmsBench.lost(monster), 0.0F, "harm of the gas alone");
                    monster.igniteForSeconds(3);
                })
                .thenWaitUntil(() -> helper.assertTrue(ArmsBench.lost(monster) > 14, "the gas did not go off"))
                .thenSucceed();
    }

    @CrawlGameTest
    static void gasLeakIsSetOffByAnotherExplosive(GameTestHelper helper) {
        ServerPlayer thrower = thrower(helper, "gas_leak", DOWN_AT_THE_FLOOR);
        ArmsBench.use(thrower);
        helper.startSequence()
                .thenIdle(30)
                .thenExecute(() -> {
                    helper.assertValueEqual(thrown(helper).size(), 1, "clouds");
                    thrower.setItemInHand(InteractionHand.MAIN_HAND, ArmsBench.stack("firewater_jug"));
                    ArmsBench.use(thrower);
                })
                .thenWaitUntil(() -> helper.assertTrue(thrower.getHealth() < 12, "the gas did not go off"))
                .thenSucceed();
    }

    @CrawlGameTest
    static void eagerInternRunsAfterAMonsterToTheSide(GameTestHelper helper) {
        ServerPlayer thrower = thrower(helper, "eager_intern", 65);
        Mob monster = tough(helper, 3, 7);
        Vec3 spot = monster.position();
        ArmsBench.use(thrower);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(thrown(helper).stream().anyMatch(bomb -> bomb.position().distanceTo(spot) < 2),
                        "it does not run"))
                .thenWaitUntil(() -> helper.assertTrue(ArmsBench.lost(monster) > 12, "it did not explode at its feet"))
                .thenSucceed();
    }

    private static GameTestSequence withEveryExplosive(GameTestHelper helper, ServerPlayer thrower, Runnable before, Runnable after) {
        GameTestSequence sequence = helper.startSequence();
        for (Explosive explosive : EXPLOSIVES) {
            sequence = sequence.thenExecute(() -> {
                thrower.snapTo(helper.absoluteVec(new Vec3(1.8, 1, 4.5)));
                thrower.setDeltaMovement(Vec3.ZERO);
                thrower.setHealth(thrower.getMaxHealth());
                ArmsBench.turn(thrower, EAST, 40);
                before.run();
                thrower.setItemInHand(InteractionHand.MAIN_HAND, ArmsBench.stack(explosive.id()));
                ArmsBench.use(thrower);
            }).thenIdle(TICKS_EACH / 2).thenExecute(() -> thrower.setShiftKeyDown(explosive.payload() instanceof Payload.Cue))
                    .thenIdle(TICKS_EACH / 2).thenExecute(() -> {
                        thrower.setShiftKeyDown(false);
                        try {
                            after.run();
                        } catch (RuntimeException e) {
                            throw helper.assertionException(explosive.id() + ": " + e.getMessage());
                        }
                        thrown(helper).forEach(Entity::discard);
                    });
        }
        return sequence;
    }

    @CrawlGameTest(maxTicks = LONG_LIMIT)
    static void noExplosiveHurtsOtherCrawlersPetsOrVillagers(GameTestHelper helper) {
        enclose(helper);
        ServerPlayer thrower = MockCrawlers.join(helper);
        ServerPlayer companion = ArmsBench.companion(helper, 3.6, 4.5);
        Wolf pet = EntityTypes.WOLF.create(thrower.level(), EntitySpawnReason.COMMAND);
        pet.tame(thrower);
        pet.setNoAi(true);
        CrawlNpc npc = NpcTypes.all().get(NpcTypes.NPCS.guide().id()).get().create(thrower.level(), EntitySpawnReason.EVENT);
        npc.setNoAi(true);
        thrower.level().addFreshEntity(pet);
        thrower.level().addFreshEntity(npc);
        Mob[] monster = new Mob[1];
        withEveryExplosive(helper, thrower, () -> {
            companion.snapTo(helper.absoluteVec(new Vec3(3.6, 1, 5.5)));
            pet.snapTo(helper.absoluteVec(new Vec3(4.5, 1, 6)));
            npc.snapTo(helper.absoluteVec(new Vec3(4.5, 1, 2.6)));
            monster[0] = tough(helper, 5, 4);
        }, () -> {
            for (LivingEntity friend : List.of(companion, pet, npc)) {
                helper.assertValueEqual(friend.getHealth(), friend.getMaxHealth(), "health of " + friend.getName().getString());
                helper.assertTrue(friend.getActiveEffects().isEmpty(), "an effect on " + friend.getName().getString());
            }
            monster[0].discard();
        }).thenSucceed();
    }

    @CrawlGameTest(maxTicks = LONG_LIMIT)
    static void noExplosiveReachesThroughAWallOrBreaksIt(GameTestHelper helper) {
        enclose(helper);
        BlockPos.betweenClosed(4, 1, 1, 4, 4, 7).forEach(pos -> helper.setBlock(pos, Blocks.GLASS));
        ServerPlayer thrower = MockCrawlers.join(helper);
        List<Mob> monsters = List.of(tough(helper, 5, 4), tough(helper, 6, 5));
        withEveryExplosive(helper, thrower, () -> {}, () -> {
            for (Mob monster : monsters) {
                helper.assertValueEqual(ArmsBench.lost(monster), 0.0F, "harm through the wall");
                helper.assertTrue(monster.getActiveEffects().isEmpty(), "an effect through the wall");
            }
            BlockPos.betweenClosed(4, 1, 1, 4, 4, 7).forEach(pos -> helper.assertBlockPresent(Blocks.GLASS, pos));
        }).thenSucceed();
    }
}
