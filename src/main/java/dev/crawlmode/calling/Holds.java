package dev.crawlmode.calling;

import dev.crawlmode.CrawlMode;
import dev.crawlmode.arms.Arms;
import dev.crawlmode.combat.Monsters;
import dev.crawlmode.engine.Clock;
import dev.crawlmode.engine.calling.Passive;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

final class Holds {
    private static final int FREE_BETWEEN = 80;
    private static final String FREE_UNTIL = "held_again_at";

    private Holds() {}

    static boolean hold(LivingEntity monster, double seconds) {
        int ticks = Clock.ticks(Monsters.isBoss(monster) ? seconds * Passive.BOSS_SHARE : seconds);
        if (ticks <= 0 || !isDue(monster, FREE_UNTIL)) {
            return false;
        }
        rest(monster, FREE_UNTIL, ticks + FREE_BETWEEN);
        monster.addEffect(new MobEffectInstance(Arms.DAZZLED, ticks));
        return true;
    }

    static void release(LivingEntity monster) {
        monster.removeEffect(Arms.DAZZLED);
    }

    static boolean isDue(Entity entity, String what) {
        return entity.level().getGameTime() >= entity.getPersistentData().getLongOr(key(what), 0);
    }

    static boolean isRunning(Entity entity, String what) {
        return !isDue(entity, what);
    }

    static void rest(Entity entity, String what, int ticks) {
        entity.getPersistentData().putLong(key(what), entity.level().getGameTime() + ticks);
    }

    static void end(Entity entity, String what) {
        entity.getPersistentData().remove(key(what));
    }

    private static String key(String what) {
        return CrawlMode.MOD_ID + ":" + what;
    }
}
