package dev.crawlmode.arms;

import dev.crawlmode.combat.Show;
import dev.crawlmode.combat.Targets;
import dev.crawlmode.engine.Clock;
import dev.crawlmode.engine.arms.FinaleAbility;
import dev.crawlmode.engine.arms.FinaleAbility.Dance;
import dev.crawlmode.engine.arms.FinaleAbility.Medley;
import dev.crawlmode.engine.arms.FinaleAbility.Trail;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

final class FinaleArms {
    private static final double KNEE_HIGH = 0.3;
    private static final double RINGS_APART = 1.5;
    private static final double DEEPEST = 12;
    private static final double SHORTEST_TRAIL = 2;
    private static final double OFF_THE_WALL = 0.4;
    private static final double GRAINS_APART = 0.7;

    private FinaleArms() {}

    static boolean perform(FinaleAbility ability, ServerLevel level, ServerPlayer crawler) {
        return switch (ability) {
            case Medley medley -> ColdArms.start(crawler, level, tick -> play(medley, level, crawler, tick));
            case Dance dance -> dance(dance, level, crawler);
            case Trail trail -> light(trail, level, crawler);
        };
    }

    private static boolean play(Medley medley, ServerLevel level, ServerPlayer crawler, int tick) {
        int number = tick / Medley.TICKS_BETWEEN;
        if (tick % Medley.TICKS_BETWEEN != 0) {
            return true;
        }
        Vec3 stage = crawler.position().add(0, KNEE_HIGH, 0);
        for (LivingEntity monster : Targets.monstersInTheOpen(level, crawler.getBoundingBox().getCenter(), medley.reach())) {
            Vec3 way = monster.position().subtract(crawler.position());
            if (medley.strikes(number, way.horizontalDistance())) {
                monster.damageCooldownTime = 0;
                WeaponAbilities.strike(level, monster, crawler, crawler, medley.damage(number));
                if (medley.isLast(number)) {
                    Targets.push(monster, way, Medley.BOW);
                }
            }
        }
        for (double away = number == 1 ? medley.near() + 1 : 1; away <= (number == 0 ? medley.near() : medley.reach()); away += RINGS_APART) {
            Show.ring(level, medley.isLast(number) ? ParticleTypes.FIREWORK : number == 0 ? ParticleTypes.CRIT : ParticleTypes.WAX_ON, stage, away);
        }
        Show.sound(crawler, medley.isLast(number) ? SoundEvents.FIREWORK_ROCKET_LARGE_BLAST : SoundEvents.MACE_SMASH_GROUND_HEAVY, 1.2F, 0.9F + 0.2F * number);
        return !medley.isLast(number);
    }

    private static boolean dance(Dance dance, ServerLevel level, ServerPlayer crawler) {
        int[] hits = {0};
        int beats = Clock.ticks(dance.seconds()) / Dance.BEAT;
        return ColdArms.start(crawler, level, tick -> {
            if (tick % Dance.BEAT != 0) {
                return true;
            }
            Vec3 heart = crawler.getBoundingBox().getCenter();
            boolean hit = false;
            for (LivingEntity monster : Targets.monstersInTheOpen(level, heart, dance.reach())) {
                monster.damageCooldownTime = 0;
                hit |= WeaponAbilities.strike(level, monster, crawler, crawler, dance.damage(hits[0]));
                Vec3 way = monster.position().subtract(crawler.position());
                Targets.push(monster, new Vec3(-way.z, 0, way.x), Dance.SHOVE);
            }
            hits[0] += hit ? 1 : 0;
            for (int quarter = 0; quarter < 4; quarter++) {
                Vec3 edge = Vec3.directionFromRotation(0, crawler.getYRot() + quarter * 90 + tick * 9).scale(dance.reach() * 0.6);
                Show.puff(level, ParticleTypes.SWEEP_ATTACK, heart.add(edge), 1, 0, 0);
            }
            Show.ring(level, ParticleTypes.WAX_ON, crawler.position().add(0, KNEE_HIGH, 0), dance.reach());
            Show.sound(crawler, SoundEvents.NOTE_BLOCK_HARP.value(), 1.5F, tick / Dance.BEAT % 3 == 0 ? 0.8F : 1.2F);
            return tick / Dance.BEAT + 1 < beats;
        });
    }

    private static boolean light(Trail trail, ServerLevel level, ServerPlayer crawler) {
        Vec3 eye = crawler.getEyePosition();
        Vec3 look = crawler.getLookAngle();
        Vec3 hit = Targets.untilBlocked(crawler, eye, eye.add(look.scale(trail.reach())));
        Vec3 aimed = WeaponAbilities.aimedAt(crawler, level, trail.reach()).map(Targets::middle).orElse(hit.subtract(look.scale(OFF_THE_WALL)));
        Vec3 end = Targets.untilBlocked(crawler, aimed, aimed.subtract(0, DEEPEST, 0)).add(0, KNEE_HIGH, 0);
        Vec3 from = crawler.position().add(0, KNEE_HIGH, 0);
        double way = end.distanceTo(from);
        if (way < SHORTEST_TRAIL) {
            return false;
        }
        int burns = trail.burnsFor(way);
        for (double laid = 0; laid < way; laid += GRAINS_APART) {
            Show.puff(level, ParticleTypes.ASH, from.lerp(end, laid / way), 2, 0.05, 0);
        }
        Show.ring(level, ParticleTypes.SMALL_FLAME, end, trail.radius());
        Show.sound(crawler, SoundEvents.FLINTANDSTEEL_USE, 1.2F, 0.8F);
        return ColdArms.start(crawler, level, tick -> {
            Vec3 spark = from.lerp(end, Math.min(1, (double) tick / burns));
            Show.puff(level, ParticleTypes.FLAME, spark, 3, 0.08, 0.02);
            Show.puff(level, ParticleTypes.CAMPFIRE_COSY_SMOKE, spark, 1, 0.05, 0.005);
            if (tick < burns) {
                return true;
            }
            for (LivingEntity monster : Targets.monstersInTheOpen(level, end.add(0, KNEE_HIGH, 0), trail.radius())) {
                WeaponAbilities.strike(level, monster, crawler, crawler, trail.power());
                Targets.push(monster, monster.position().subtract(end), Trail.SHOVE);
            }
            Show.puff(level, ParticleTypes.EXPLOSION, end, 4, trail.radius() / 3, 0);
            Show.puff(level, ParticleTypes.LAVA, end, 16, 0.5, 0);
            Show.sound(level, end, SoundEvents.GENERIC_EXPLODE.value(), 1.5F, 1);
            return false;
        });
    }
}
