package dev.crawlmode.adapter;

import dev.crawlmode.engine.faction.MobDef;
import dev.crawlmode.engine.faction.PlannedSpawn;
import dev.crawlmode.engine.faction.Rank;
import dev.crawlmode.engine.settings.Difficulty;
import dev.crawlmode.gametest.CrawlGameTest;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;

final class DifficultyGameTests {
    private DifficultyGameTests() {}

    private static Mob monster(GameTestHelper helper) {
        BlockPos pos = helper.absolutePos(new BlockPos(4, 1, 4));
        Mob mob = FactionMobs.spawn(helper.getLevel(), new PlannedSpawn(
                new MobDef("test", Rank.GRUNT, "minecraft:husk", "Test", 100, 10, 1, Map.of(), List.of()), pos.getX(), pos.getY(), pos.getZ()));
        mob.setNoAi(true);
        return mob;
    }

    @CrawlGameTest
    static void aHardMonsterHasMoreHealthOnlyOnce(GameTestHelper helper) {
        Mob mob = monster(helper);
        mob.getAttribute(Attributes.MAX_HEALTH).removeModifiers();
        mob.setHealth(50);
        DifficultyAdapter.toughen(mob, Difficulty.HARD);
        DifficultyAdapter.toughen(mob, Difficulty.HARD);
        helper.assertValueEqual(Math.round(mob.getMaxHealth()), 140, "most health");
        helper.assertValueEqual(Math.round(mob.getHealth()), 70, "health of a half-dead monster");
        helper.succeed();
    }

    @CrawlGameTest
    static void onlyMonstersOfTheCrawlHitHarder(GameTestHelper helper) {
        DamageSource ours = helper.getLevel().damageSources().mobAttack(monster(helper));
        DamageSource wild = helper.getLevel().damageSources().mobAttack(helper.spawn(EntityTypes.HUSK, new BlockPos(6, 1, 4)));
        helper.assertValueEqual(DifficultyAdapter.dealt(ours, 10, Difficulty.BRUTAL), 17.5F, "damage of a Faction monster");
        helper.assertValueEqual(DifficultyAdapter.dealt(wild, 10, Difficulty.BRUTAL), 10F, "damage of a wild monster");
        helper.assertValueEqual(DifficultyAdapter.dealt(helper.getLevel().damageSources().lava(), 10, Difficulty.BRUTAL), 10F, "damage of lava");
        helper.succeed();
    }
}
