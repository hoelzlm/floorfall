package dev.crawlmode.creature;

import dev.crawlmode.engine.faction.Ability;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

final class Overload extends Signature {
    private static final int TICKS_EVERY = 10;
    private static final double PUSH = 1.4;

    Overload(BossDriver boss, Ability ability) {
        super(boss, ability);
    }

    @Override
    void windUp(ServerLevel level, int tick) {
        if (tick == 0) {
            mark(GroundMark.circle(level, GroundMark.Form.CIRCLE, boss.onFloor(mob.position()), ability.radius(), ability.windup()));
        }
        float wound = (float) tick / ability.windup();
        if (tick % TICKS_EVERY == 0) {
            mob.playSound(SoundEvents.COPPER_BULB_TURN_ON, 1.5F, 0.6F + wound);
        }
        Vec3 heart = mob.getBoundingBox().getCenter();
        burst(level, heart, 1 + (int) (wound * 8), 0.8 + wound);
    }

    @Override
    void strike(ServerLevel level) {
        for (LivingEntity victim : foes(level)) {
            if (isWithin(victim, mob.position(), ability.radius()) && mob.getSensing().hasLineOfSight(victim)) {
                AbilityStrikes.push(level, mob, ability, victim, ability.damage(), PUSH);
            }
        }
        Vec3 heart = mob.getBoundingBox().getCenter();
        level.sendParticles(ParticleTypes.EXPLOSION, heart.x, heart.y, heart.z, 12, 3, 1, 3, 0);
        burst(level, heart, 120, 3);
        mob.playSound(SoundEvents.GENERIC_EXPLODE.value(), 2, 0.8F);
    }
}
