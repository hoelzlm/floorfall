package dev.crawlmode.gametest;

import dev.crawlmode.magic.Spells;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownLingeringPotion;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownSplashPotion;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;

final class NoHarmGameTests {
    private static final int SETTLED = 40;
    private static final int LONG = 6000;
    private static final int ROOM = 5;
    private static final float BLOW = 6;

    private NoHarmGameTests() {}

    private record Scene(GameTestHelper helper, ServerLevel level, BlockPos floor, ServerPlayer carl, ServerPlayer mate) {
        void unharmed() {
            helper.assertFalse(mate.isSpectator() || mate.isDeadOrDying(), "the other Crawler is out of the Crawl");
            helper.assertValueEqual(mate.getHealth(), mate.getMaxHealth(), "health of the other Crawler");
        }

        void harmed(ServerPlayer crawler) {
            helper.assertTrue(crawler.getHealth() < crawler.getMaxHealth(), "nobody was hurt at all");
        }

        void unmoved() {
            helper.assertValueEqual(MockCrawlers.timesMoved(mate, movement -> movement.horizontalDistance() > 0.01), 0L,
                    "times the other Crawler was knocked about");
        }

        void place(ServerPlayer by, ItemStack stack, BlockPos on) {
            by.setItemInHand(InteractionHand.MAIN_HAND, stack);
            by.gameMode.useItemOn(by, level, by.getMainHandItem(), InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(on).add(0, 0.5, 0), Direction.UP, on, false));
        }
    }

    private static Scene clearRoom(GameTestHelper helper, ServerPlayer carl, ServerPlayer mate) {
        ServerLevel level = carl.level();
        BlockPos feet = carl.blockPosition();
        BlockPos.betweenClosed(feet.offset(-ROOM, -1, -ROOM), feet.offset(ROOM, -1, ROOM))
                .forEach(pos -> level.setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState()));
        BlockPos.betweenClosed(feet.offset(-ROOM, 0, -ROOM), feet.offset(ROOM, 3, ROOM))
                .forEach(pos -> level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState()));
        stand(carl, feet, -90);
        stand(mate, feet.east(2), 90);
        return new Scene(helper, level, feet.below(), carl, mate);
    }

    private static void stand(ServerPlayer crawler, BlockPos at, float yaw) {
        crawler.teleportTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
        crawler.setYRot(yaw);
        crawler.setYHeadRot(yaw);
        crawler.setXRot(0);
        crawler.setHealth(crawler.getMaxHealth());
        crawler.damageCooldownTime = 0;
    }

    private static void at(GameTestHelper helper, BiConsumer<Scene, Integer> act) {
        ServerPlayer carl = MockCrawlers.join(helper);
        ServerPlayer mate = MockCrawlers.join(helper);
        Crawls.apocalypse(helper.getLevel().getServer());
        Scene[] scene = new Scene[1];
        int[] since = new int[1];
        helper.onEachTick(() -> {
            int tick = (int) helper.getTick();
            if (scene[0] != null) {
                act.accept(scene[0], tick - since[0]);
            } else if (tick >= SETTLED && carl.level().isPositionEntityTicking(carl.blockPosition().offset(ROOM, 0, ROOM))
                    && carl.level().isPositionEntityTicking(carl.blockPosition().offset(-ROOM, 0, -ROOM))) {
                since[0] = tick;
                scene[0] = clearRoom(helper, carl, mate);
            }
        });
    }

    private static <T extends Entity> T spawn(Scene scene, EntityType<T> type, BlockPos at) {
        return type.spawn(scene.level(), at, EntitySpawnReason.EVENT);
    }

    private static Mob husk(Scene scene, BlockPos at) {
        Mob husk = spawn(scene, EntityTypes.HUSK, at);
        husk.setNoAi(true);
        return husk;
    }

    @CrawlGameTest
    static void beforeTheApocalypseABlowStillHurts(GameTestHelper helper) {
        ServerPlayer carl = MockCrawlers.join(helper);
        ServerPlayer mate = MockCrawlers.join(helper);
        helper.runAtTickTime(SETTLED, () -> {
            mate.hurtServer(mate.level(), carl.damageSources().playerAttack(carl), BLOW);
            helper.assertTrue(mate.getHealth() < mate.getMaxHealth(), "the server's own rule does not hold in the lobby");
            helper.succeed();
        });
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void aBlowAndItsSweepDoNothingAndCostNothing(GameTestHelper helper) {
        at(helper, (scene, tick) -> {
            if (tick == 30) {
                scene.carl().setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
                scene.carl().setSprinting(true);
                scene.carl().attack(scene.mate());
                scene.unharmed();
                scene.helper().assertValueEqual(scene.carl().getMainHandItem().getDamageValue(), 0, "wear of the sword");
            } else if (tick == 60) {
                scene.unmoved();
                scene.carl().setSprinting(false);
                Mob husk = husk(scene, scene.floor().above().east(1).south());
                scene.carl().setOnGround(true);
                scene.carl().attack(husk);
                scene.helper().assertTrue(husk.getHealth() < husk.getMaxHealth(), "the monster was not hit");
                scene.unharmed();
                husk.discard();
                scene.helper().succeed();
            }
        });
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void aSignatureWeaponSparesTheOtherCrawlerAndItself(GameTestHelper helper) {
        at(helper, (scene, tick) -> {
            if (tick == 30) {
                scene.carl().setItemInHand(InteractionHand.MAIN_HAND, ArmsBench.stack("small_change"));
                ArmsBench.use(scene.carl());
                scene.carl().getCooldowns().removeCooldown(scene.carl().getCooldowns().getCooldownGroup(scene.carl().getMainHandItem()));
                int wear = scene.carl().getMainHandItem().getDamageValue();
                scene.carl().attack(scene.mate());
                scene.helper().assertValueEqual(scene.carl().getMainHandItem().getDamageValue(), wear, "wear from hitting a Crawler");
            } else if (tick == 60) {
                scene.unharmed();
                scene.unmoved();
                scene.helper().succeed();
            }
        });
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void anArrowOfAnotherCrawlerDoesNotHit(GameTestHelper helper) {
        Arrow[] shot = new Arrow[1];
        at(helper, (scene, tick) -> {
            if (tick == 30) {
                Vec3 from = scene.carl().getEyePosition().add(0.6, -0.5, 0);
                shot[0] = new Arrow(scene.level(), from.x, from.y, from.z, new ItemStack(Items.ARROW), null);
                shot[0].setOwner(scene.carl());
                shot[0].shoot(1, 0, 0, 2, 0);
                shot[0].setRemainingFireTicks(100);
                scene.level().addFreshEntity(shot[0]);
            } else if (tick == 45) {
                scene.unharmed();
                scene.unmoved();
                scene.helper().assertFalse(scene.mate().isOnFire(), "a flaming arrow set the other Crawler alight");
                scene.helper().assertTrue(shot[0].tickCount > 0, "the arrow never flew");
                scene.helper().assertTrue(shot[0].getX() < scene.mate().getX(), "the arrow never turned back");
                scene.helper().succeed();
            }
        });
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void aFishingLineDoesNotCatchAnotherCrawler(GameTestHelper helper) {
        at(helper, (scene, tick) -> {
            if (tick == 10) {
                FishingHook hook = new FishingHook(scene.carl(), scene.level(), 0, 0);
                var impact = NeoForge.EVENT_BUS.post(new ProjectileImpactEvent(hook, new EntityHitResult(scene.mate())));
                scene.helper().assertTrue(impact.isCanceled(), "the hook caught the other Crawler");
                scene.helper().succeed();
            }
        });
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void thornsOfAnotherCrawlerDoNotPrick(GameTestHelper helper) {
        at(helper, (scene, tick) -> {
            if (tick == 10) {
                scene.mate().hurtServer(scene.level(), scene.carl().damageSources().thorns(scene.carl()), BLOW);
                scene.unharmed();
                scene.helper().succeed();
            }
        });
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void aPetOfAnotherCrawlerDoesNotBite(GameTestHelper helper) {
        at(helper, (scene, tick) -> {
            if (tick == 10) {
                var wolf = spawn(scene, EntityTypes.WOLF, scene.floor().above().east(1));
                wolf.setNoAi(true);
                wolf.tame(scene.carl());
                wolf.doHurtTarget(scene.level(), scene.mate());
                scene.unharmed();
                scene.mate().hurtServer(scene.level(), scene.carl().damageSources().mobAttack(wolf), BLOW);
                scene.unharmed();
                wolf.discard();
            } else if (tick == 30) {
                scene.unmoved();
                scene.helper().succeed();
            }
        });
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void aHiredMonsterAndItsArrowsDoNoHarm(GameTestHelper helper) {
        at(helper, (scene, tick) -> {
            if (tick == 10) {
                Mob worker = husk(scene, scene.floor().above().east(1));
                Spells.hire(scene.carl(), worker, 0xFFFFFF, 200, 1);
                worker.doHurtTarget(scene.level(), scene.mate());
                scene.mate().hurtServer(scene.level(), scene.level().damageSources().explosion(worker, worker), BLOW);
                Arrow arrow = new Arrow(scene.level(), worker, new ItemStack(Items.ARROW), null);
                scene.mate().hurtServer(scene.level(), scene.level().damageSources().arrow(arrow, worker), BLOW);
                scene.mate().addEffect(new MobEffectInstance(MobEffects.POISON, 100), worker);
                scene.unharmed();
                scene.helper().assertFalse(scene.mate().hasEffect(MobEffects.POISON), "the hired monster poisoned a Crawler");
                worker.discard();
                Mob stranger = husk(scene, scene.floor().above().east(1));
                stranger.doHurtTarget(scene.level(), scene.mate());
                scene.harmed(scene.mate());
                stranger.discard();
                scene.helper().succeed();
            }
        });
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void fireLitByAnotherCrawlerDoesNotBurn(GameTestHelper helper) {
        at(helper, (scene, tick) -> {
            if (tick == 10) {
                scene.place(scene.carl(), new ItemStack(Items.FLINT_AND_STEEL), scene.floor().east(2));
                scene.helper().assertTrue(scene.level().getBlockState(scene.floor().east(2).above()).is(Blocks.FIRE), "no fire was lit");
            } else if (tick == 60) {
                scene.unharmed();
                scene.helper().assertFalse(scene.mate().isOnFire(), "the other Crawler is still alight");
                scene.level().setBlockAndUpdate(scene.floor().east(3).above(), Blocks.FIRE.defaultBlockState());
                stand(scene.mate(), scene.floor().above().east(3), 90);
            } else if (tick == 90) {
                scene.unharmed();
                stand(scene.carl(), scene.floor().above().east(3), -90);
            } else if (tick == 120) {
                scene.harmed(scene.carl());
                scene.helper().succeed();
            }
        });
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void lavaPouredByAnotherCrawlerDoesNotBurnEvenDownstream(GameTestHelper helper) {
        at(helper, (scene, tick) -> {
            if (tick == 10) {
                stand(scene.mate(), scene.floor().above().east(4), 90);
                scene.carl().setXRot(50);
                scene.carl().setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.LAVA_BUCKET));
                ArmsBench.use(scene.carl());
                scene.helper().assertTrue(scene.carl().getMainHandItem().is(Items.BUCKET), "the bucket was not poured");
                scene.carl().clearFire();
            } else if (tick == 150) {
                BlockPos flowed = scene.floor().above().east(3);
                scene.helper().assertTrue(scene.level().getFluidState(flowed).is(FluidTags.LAVA)
                        && !scene.level().getFluidState(flowed).isSource(), "the lava did not flow there");
                stand(scene.mate(), flowed, 90);
            } else if (tick == 190) {
                scene.unharmed();
                scene.helper().assertFalse(scene.mate().isOnFire(), "the other Crawler is alight");
                scene.helper().succeed();
            }
        });
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void tntPlacedByACrawlerHurtsOnlyThatCrawlerAndMovesNobodyElse(GameTestHelper helper) {
        at(helper, (scene, tick) -> {
            if (tick == 10) {
                stand(scene.carl(), scene.floor().above().east(1), -90);
                scene.place(scene.carl(), new ItemStack(Items.TNT), scene.floor().east(1).south());
                stand(scene.carl(), scene.floor().above().west(4), -90);
                BlockPos placed = scene.floor().east(1).south().above();
                scene.helper().assertTrue(scene.level().getBlockState(placed).is(Blocks.TNT), "no TNT was placed");
                scene.level().setBlockAndUpdate(placed, Blocks.AIR.defaultBlockState());
                PrimedTnt tnt = new PrimedTnt(scene.level(), placed.getX() + 0.5, placed.getY(), placed.getZ() + 0.5, null);
                tnt.setFuse(10);
                scene.level().addFreshEntity(tnt);
            } else if (tick == 40) {
                scene.unharmed();
                scene.unmoved();
                scene.harmed(scene.carl());
                scene.helper().succeed();
            }
        });
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void tntLitByACrawlerSparesTheOthers(GameTestHelper helper) {
        at(helper, (scene, tick) -> {
            if (tick == 10) {
                stand(scene.carl(), scene.floor().above().west(4), -90);
                BlockPos at = scene.floor().east(1).above();
                PrimedTnt tnt = new PrimedTnt(scene.level(), at.getX() + 0.5, at.getY(), at.getZ() + 0.5, scene.carl());
                tnt.setFuse(10);
                scene.level().addFreshEntity(tnt);
            } else if (tick == 40) {
                scene.unharmed();
                scene.unmoved();
                scene.harmed(scene.carl());
                scene.helper().succeed();
            }
        });
    }

    private static ItemStack potion(Item item, Holder<Potion> of) {
        return PotionContents.createItemStack(item, of);
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void harmfulSplashPotionsFailAndHealingOnesWork(GameTestHelper helper) {
        at(helper, (scene, tick) -> {
            Vec3 above = scene.mate().position().add(0, 2.2, 0);
            if (tick == 10 || tick == 30 || tick == 50) {
                var of = tick == 10 ? Potions.HARMING : tick == 30 ? Potions.POISON : Potions.HEALING;
                if (tick == 50) {
                    scene.mate().setHealth(5);
                }
                ThrownSplashPotion splash = new ThrownSplashPotion(scene.level(), scene.carl(), potion(Items.SPLASH_POTION, of));
                splash.snapTo(above.x, above.y, above.z);
                splash.setDeltaMovement(0, -0.5, 0);
                scene.level().addFreshEntity(splash);
            } else if (tick == 29) {
                scene.unharmed();
            } else if (tick == 49) {
                scene.helper().assertFalse(scene.mate().hasEffect(MobEffects.POISON), "poisoned by another Crawler");
            } else if (tick == 70) {
                scene.helper().assertTrue(scene.mate().getHealth() > 5, "a Crawler's healing no longer heals another");
                scene.helper().succeed();
            }
        });
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void aLingeringCloudStaysHarmlessAfterItsThrowerLeft(GameTestHelper helper) {
        at(helper, (scene, tick) -> {
            if (tick == 10) {
                Vec3 above = scene.mate().position().add(0, 2.2, 0);
                ThrownLingeringPotion thrown = new ThrownLingeringPotion(scene.level(), scene.carl(),
                        potion(Items.LINGERING_POTION, Potions.STRONG_HARMING));
                thrown.snapTo(above.x, above.y, above.z);
                thrown.setDeltaMovement(0, -0.5, 0);
                scene.level().addFreshEntity(thrown);
            } else if (tick == 16) {
                scene.helper().assertFalse(scene.level().getEntitiesOfClass(AreaEffectCloud.class,
                        scene.mate().getBoundingBox().inflate(3)).isEmpty(), "there is no cloud");
                MockCrawlers.leave(scene.carl());
            } else if (tick == 70) {
                scene.unharmed();
                scene.helper().succeed();
            }
        });
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void aMaceSmashShovesNoBystandingCrawler(GameTestHelper helper) {
        at(helper, (scene, tick) -> {
            if (tick == 30) {
                scene.carl().setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.MACE));
                Mob husk = husk(scene, scene.floor().above().east(1));
                husk.setHealth(husk.getMaxHealth());
                scene.carl().setOnGround(false);
                scene.carl().fallDistance = 4;
                scene.carl().attack(husk);
                scene.helper().assertTrue(husk.getHealth() < husk.getMaxHealth(), "the smash missed the monster");
                husk.discard();
            } else if (tick == 32) {
                scene.helper().assertTrue(scene.mate().getDeltaMovement().horizontalDistance() < 0.01
                        && scene.mate().getDeltaMovement().y < 0.1, "shoved by the smash: " + scene.mate().getDeltaMovement());
                scene.unharmed();
                scene.helper().succeed();
            }
        });
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void lightningCalledByACrawlerStrikesNoOtherCrawler(GameTestHelper helper) {
        at(helper, (scene, tick) -> {
            if (tick == 10) {
                LightningBolt bolt = new LightningBolt(EntityTypes.LIGHTNING_BOLT, scene.level());
                bolt.snapTo(scene.mate().position());
                bolt.setCause(scene.carl());
                scene.level().addFreshEntity(bolt);
            } else if (tick == 30) {
                scene.unharmed();
                scene.helper().succeed();
            }
        });
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void anAnvilDroppedByACrawlerDoesNotCrush(GameTestHelper helper) {
        at(helper, (scene, tick) -> {
            if (tick == 10) {
                BlockPos column = scene.floor().east(2);
                scene.level().setBlockAndUpdate(column.above(4), Blocks.STONE.defaultBlockState());
                scene.place(scene.carl(), new ItemStack(Items.ANVIL), column.above(4));
            } else if (tick == 11) {
                scene.level().setBlockAndUpdate(scene.floor().east(2).above(4), Blocks.AIR.defaultBlockState());
            } else if (tick == 60) {
                scene.helper().assertTrue(scene.level().getBlockState(scene.floor().east(2).above())
                        .is(BlockTags.ANVIL), "the anvil did not fall");
                scene.unharmed();
                scene.helper().succeed();
            }
        });
    }
}
