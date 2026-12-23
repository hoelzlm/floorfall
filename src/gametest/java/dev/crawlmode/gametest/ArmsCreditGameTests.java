package dev.crawlmode.gametest;

import dev.crawlmode.engine.faction.Rank;
import dev.crawlmode.network.CharacterSheetPayload;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;

final class ArmsCreditGameTests {
    private static final int LONG_ENOUGH = 6000;
    private static final float DOWN = 40;

    private ArmsCreditGameTests() {}

    private static void killWith(GameTestHelper helper, String id, float health) {
        ServerPlayer crawler = MockCrawlers.join(helper);
        Crawls.apocalypse(helper.getLevel().getServer());
        Direction open = Direction.Plane.HORIZONTAL.stream()
                .filter(direction -> crawler.level().getBlockState(crawler.blockPosition().relative(direction)).isAir()
                        && crawler.level().getBlockState(crawler.blockPosition().relative(direction).above()).isAir())
                .findFirst().orElseThrow();
        crawler.setYRot(open.toYRot());
        crawler.setYHeadRot(open.toYRot());
        crawler.setXRot(DOWN);
        crawler.setItemInHand(InteractionHand.MAIN_HAND, ArmsBench.stack(id));
        Mob shaman = EntityTypes.HUSK.spawn(crawler.level(), crawler.blockPosition().relative(open), EntitySpawnReason.EVENT);
        shaman.setNoAi(true);
        shaman.setHealth(health);
        shaman.addTag(Rank.SHAMAN.tag());
        ArmsBench.use(crawler);
        helper.succeedWhen(() -> {
            helper.assertTrue(shaman.isDeadOrDying(), "the monster is alive");
            helper.assertTrue(MockCrawlers.received(crawler, CharacterSheetPayload.class).getLast().sheet().orElseThrow().experience() > 0,
                    "the kill was not credited");
        });
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG_ENOUGH)
    static void aBlastKillIsCreditedToItsThrower(GameTestHelper helper) {
        killWith(helper, "short_fuse", 1);
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG_ENOUGH)
    static void burningToDeathIsCreditedToWhoThrewTheJug(GameTestHelper helper) {
        killWith(helper, "firewater_jug", 5);
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG_ENOUGH)
    static void aThrownWeaponKillIsCreditedToItsCrawler(GameTestHelper helper) {
        killWith(helper, "small_change", 1);
    }
}
