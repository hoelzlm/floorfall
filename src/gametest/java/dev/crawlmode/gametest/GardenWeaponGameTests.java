package dev.crawlmode.gametest;

import dev.crawlmode.engine.boss.Bosses;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;

final class GardenWeaponGameTests {
    private static final float DOWN_AT_A_MONSTER = 15;

    private GardenWeaponGameTests() {}

    private static ServerPlayer crawler(GameTestHelper helper, String weapon) {
        ArmsBench.wall(helper);
        ServerPlayer crawler = ArmsBench.crawlerHolding(helper, weapon);
        ArmsBench.turn(crawler, crawler.getYRot(), DOWN_AT_A_MONSTER);
        return crawler;
    }

    private static Mob toughMonster(GameTestHelper helper, int x, int z) {
        return ArmsBench.tough(ArmsBench.monster(helper, x, z));
    }

    @CrawlGameTest
    static void grassrootsMovementHoldsEverybodyInItsLineAndStopsAtAWall(GameTestHelper helper) {
        ServerPlayer crawler = crawler(helper, "grassroots_movement");
        ServerPlayer companion = ArmsBench.companion(helper, 5.5, 4.5);
        List<Mob> inLine = List.of(toughMonster(helper, 4, 4), toughMonster(helper, 7, 4));
        List<Mob> spared = List.of(toughMonster(helper, 5, 7), toughMonster(helper, 10, 4));
        ArmsBench.use(crawler);
        ArmsBench.assertHurt(helper, inLine);
        inLine.forEach(monster -> helper.assertTrue(monster.hasEffect(MobEffects.SLOWNESS), "the roots let go"));
        spared.forEach(monster -> helper.assertValueEqual(ArmsBench.lost(monster), 0.0F, "harm aside or behind the wall"));
        ArmsBench.assertUnhurt(helper, companion);
        helper.succeed();
    }

    @CrawlGameTest
    static void glassCeilingHoldsAMonsterAndBurstsAmongTheOthers(GameTestHelper helper) {
        ServerPlayer crawler = crawler(helper, "glass_ceiling");
        ServerPlayer companion = ArmsBench.companion(helper, 4.5, 5.5);
        BlockPos.betweenClosed(6, 1, 2, 6, 4, 6).forEach(pos -> helper.setBlock(pos, Blocks.GLASS));
        Mob specimen = toughMonster(helper, 4, 4);
        Mob neighbour = toughMonster(helper, 4, 6);
        Mob behindTheWall = toughMonster(helper, 7, 4);
        ArmsBench.use(crawler);
        helper.assertTrue(specimen.hasEffect(MobEffects.SLOWNESS), "the jar holds nobody");
        helper.assertValueEqual(ArmsBench.lost(specimen), 0.0F, "harm before the jar bursts");
        helper.startSequence().thenWaitUntil(() -> ArmsBench.assertHurt(helper, List.of(specimen, neighbour)))
                .thenExecute(() -> {
                    helper.assertValueEqual(ArmsBench.lost(behindTheWall), 0.0F, "harm behind the wall");
                    ArmsBench.assertUnhurt(helper, companion);
                }).thenSucceed();
    }

    @CrawlGameTest
    static void aBossBreaksAGlassCeilingAtOnce(GameTestHelper helper) {
        ServerPlayer crawler = crawler(helper, "glass_ceiling");
        Mob boss = toughMonster(helper, 5, 4);
        boss.addTag(Bosses.MOB_TAG + "test");
        ArmsBench.use(crawler);
        ArmsBench.assertHurt(helper, List.of(boss));
        helper.assertFalse(boss.hasEffect(MobEffects.SLOWNESS), "a Boss is held");
        helper.succeed();
    }
}
