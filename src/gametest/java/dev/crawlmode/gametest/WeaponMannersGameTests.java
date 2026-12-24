package dev.crawlmode.gametest;

import dev.crawlmode.engine.arms.Arsenal;
import dev.crawlmode.engine.arms.SignatureWeapon;
import dev.crawlmode.npc.CrawlNpc;
import dev.crawlmode.npc.NpcTypes;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

final class WeaponMannersGameTests {
    private static final List<SignatureWeapon> WEAPONS = Arsenal.shipped().weapons();
    private static final int TICKS_EACH = 45;
    private static final int LONG_LIMIT = 2400;
    private static final float DOWN_AT_A_MONSTER = 10;

    private WeaponMannersGameTests() {}

    private static void enclose(GameTestHelper helper) {
        for (BlockPos pos : BlockPos.betweenClosed(0, 1, 0, 8, 4, 8)) {
            if (pos.getX() == 0 || pos.getX() == 8 || pos.getZ() == 0 || pos.getZ() == 8) {
                helper.setBlock(pos, Blocks.GLASS);
            }
        }
    }

    private static GameTestSequence withEveryWeapon(GameTestHelper helper, ServerPlayer crawler, Runnable before, Runnable after) {
        Vec3 spot = crawler.position();
        GameTestSequence sequence = helper.startSequence();
        for (SignatureWeapon weapon : WEAPONS) {
            sequence = sequence.thenExecute(() -> {
                crawler.teleportTo(spot.x, spot.y, spot.z);
                crawler.setDeltaMovement(Vec3.ZERO);
                crawler.removeAllEffects();
                ArmsBench.turn(crawler, -90, DOWN_AT_A_MONSTER);
                before.run();
                crawler.setItemInHand(InteractionHand.MAIN_HAND, ArmsBench.stack(weapon.id()));
                ArmsBench.use(crawler);
            }).thenIdle(TICKS_EACH).thenExecute(crawler::releaseUsingItem).thenIdle(3).thenExecute(() -> {
                try {
                    after.run();
                } catch (RuntimeException e) {
                    throw helper.assertionException(weapon.id() + ": " + e.getMessage());
                }
            });
        }
        return sequence;
    }

    @CrawlGameTest(maxTicks = LONG_LIMIT)
    static void noWeaponHurtsCrawlersPetsOrVillagers(GameTestHelper helper) {
        enclose(helper);
        ServerPlayer crawler = MockCrawlers.join(helper);
        ServerPlayer companion = ArmsBench.companion(helper, 3.6, 4.5);
        Wolf pet = EntityTypes.WOLF.create(crawler.level(), EntitySpawnReason.COMMAND);
        pet.tame(crawler);
        pet.setNoAi(true);
        CrawlNpc npc = NpcTypes.all().get(NpcTypes.NPCS.guide().id()).get().create(crawler.level(), EntitySpawnReason.EVENT);
        npc.setNoAi(true);
        List<LivingEntity> friends = List.of(companion, pet, npc);
        crawler.level().addFreshEntity(pet);
        crawler.level().addFreshEntity(npc);
        Mob[] monsters = new Mob[2];
        withEveryWeapon(helper, crawler, () -> {
            companion.snapTo(helper.absoluteVec(new Vec3(3.6, 1, 4.5)));
            pet.snapTo(helper.absoluteVec(new Vec3(4.5, 1, 5)));
            npc.snapTo(helper.absoluteVec(new Vec3(4.5, 1, 3.6)));
            monsters[0] = ArmsBench.tough(ArmsBench.monster(helper, 5, 4));
            monsters[1] = ArmsBench.tough(ArmsBench.monster(helper, 6, 5));
        }, () -> {
            for (LivingEntity friend : friends) {
                helper.assertValueEqual(friend.getHealth(), friend.getMaxHealth(), "health of " + friend.getName().getString());
                helper.assertFalse(friend.hasEffect(MobEffects.GLOWING) || friend.hasEffect(MobEffects.SLOWNESS), "a friend is marked");
            }
            List.of(monsters).forEach(Mob::discard);
        }).thenSucceed();
    }

    @CrawlGameTest(maxTicks = LONG_LIMIT)
    static void noWeaponReachesThroughAWallOrBreaksIt(GameTestHelper helper) {
        enclose(helper);
        BlockPos.betweenClosed(4, 1, 1, 4, 4, 7).forEach(pos -> helper.setBlock(pos, Blocks.GLASS));
        ServerPlayer crawler = MockCrawlers.join(helper);
        List<Mob> monsters = List.of(ArmsBench.tough(ArmsBench.monster(helper, 5, 4)), ArmsBench.tough(ArmsBench.monster(helper, 6, 5)));
        withEveryWeapon(helper, crawler, () -> {}, () -> {
            monsters.forEach(monster -> helper.assertValueEqual(ArmsBench.lost(monster), 0.0F, "harm through the wall"));
            BlockPos.betweenClosed(4, 1, 1, 4, 4, 7).forEach(pos -> helper.assertBlockPresent(Blocks.GLASS, pos));
            helper.assertTrue(helper.relativeVec(crawler.position()).x < 4, "the Crawler went through the wall");
        }).thenSucceed();
    }
}
