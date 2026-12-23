package dev.crawlmode.adapter;

import dev.crawlmode.engine.faction.MobDef;
import dev.crawlmode.engine.faction.PlannedSpawn;
import dev.crawlmode.engine.faction.Rank;
import dev.crawlmode.gametest.CrawlGameTest;
import dev.crawlmode.gametest.Enchanted;
import dev.crawlmode.gametest.MockCrawlers;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

final class UpstartGameTests {
    private UpstartGameTests() {}

    private static Mob monster(GameTestHelper helper, Rank rank, int z) {
        BlockPos pos = helper.absolutePos(new BlockPos(4, 1, z));
        Mob mob = FactionMobs.spawn(helper.getLevel(), new PlannedSpawn(
                new MobDef("test", rank, "minecraft:husk", "Test", 100, 1, 1, Map.of(), List.of()), pos.getX(), pos.getY(), pos.getZ()));
        mob.setNoAi(true);
        return mob;
    }

    @CrawlGameTest
    static void upstartHitsElitesAndShamansHarderThanGrunts(GameTestHelper helper) {
        ServerPlayer crawler = MockCrawlers.join(helper);
        ItemStack sword = Enchanted.with(helper, Items.IRON_SWORD, "upstart", 2);
        float grunt = Enchanted.damageOfHit(crawler, sword, monster(helper, Rank.GRUNT, 2));
        float elite = Enchanted.damageOfHit(crawler, sword, monster(helper, Rank.ELITE, 4));
        float shaman = Enchanted.damageOfHit(crawler, sword, monster(helper, Rank.SHAMAN, 6));
        float plain = Enchanted.damageOfHit(crawler, new ItemStack(Items.IRON_SWORD), monster(helper, Rank.ELITE, 7));
        helper.assertValueEqual(grunt, plain, "damage to a Grunt");
        helper.assertTrue(elite > plain + 3, "an Elite took " + elite + " instead of more than " + plain);
        helper.assertValueEqual(shaman, elite, "damage to a Shaman");
        helper.succeed();
    }
}
