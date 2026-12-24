package dev.crawlmode.creature;

import dev.crawlmode.engine.faction.Ability;
import dev.crawlmode.engine.garden.Breath;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

final class DeepBreath extends Signature {
    private static final double GROUND_DRAG = 0.546;
    private static final double AIR_DRAG = 0.91;
    private static final double FALL_DRAG = 0.98;
    private static final double BLOWN = 1.4;
    private static final int GASPS_EVERY = 10;
    private static final double DRAWN_FROM = 7;

    DeepBreath(BossDriver boss, Ability ability) {
        super(boss, ability);
    }

    @Override
    void windUp(ServerLevel level, int tick) {
        if (tick == 0) {
            mark(GroundMark.circle(level, GroundMark.Form.CIRCLE, boss.onFloor(mob.position()), ability.radius(),
                    ability.windup() + ability.active()));
        }
        draught(level);
    }

    @Override
    void strike(ServerLevel level) {
        mob.playSound(SoundEvents.WIND_CHARGE_BURST.value(), 2, 0.5F);
    }

    @Override
    void sustain(ServerLevel level, int tick) {
        if (tick >= ability.active() - 1) {
            blow(level);
            return;
        }
        if (tick % GASPS_EVERY == 0) {
            mob.playSound(SoundEvents.BREEZE_INHALE, 2, 0.6F);
        }
        draught(level);
        for (LivingEntity victim : foes(level)) {
            Vec3 way = mob.position().subtract(victim.position()).multiply(1, 0, 1);
            if (way.length() > mob.getBbWidth() && mob.getSensing().hasLineOfSight(victim)) {
                Vec3 before = victim.getKnownMovement();
                Vec3 pull = way.normalize().scale(Breath.pull(way.length()));
                Vec3 kept = before.multiply(1, 0, 1).scale(victim.onGround() ? GROUND_DRAG : AIR_DRAG);
                victim.setDeltaMovement(kept.add(pull).add(0, victim.onGround() ? 0 : before.y * FALL_DRAG - victim.getGravity(), 0));
                victim.syncVelocity = true;
            }
        }
    }

    private void draught(ServerLevel level) {
        double turn = mob.getRandom().nextDouble() * 2 * Math.PI;
        for (int i = 0; i < 3; i++) {
            Vec3 out = new Vec3(Math.cos(turn + i * 2.1), 0, Math.sin(turn + i * 2.1));
            Vec3 at = mob.position().add(out.scale(DRAWN_FROM)).add(0, 1 + i * 0.5, 0);
            level.sendParticles(ParticleTypes.CLOUD, at.x, at.y, at.z, 0, -out.x, 0, -out.z, 0.45);
            burst(level, mob.position().add(out.scale(DRAWN_FROM / 2)).add(0, 1.2, 0), 1, 0.3);
        }
    }

    private void blow(ServerLevel level) {
        for (LivingEntity victim : foes(level)) {
            if (isWithin(victim, mob.position(), ability.radius()) && mob.getSensing().hasLineOfSight(victim)) {
                AbilityStrikes.push(level, mob, ability, victim, ability.damage(), BLOWN);
            }
        }
        burst(level, mob.position().add(0, 1.2, 0), 150, ability.radius() / 2.2);
        mob.playSound(SoundEvents.PUFFER_FISH_BLOW_OUT, 2, 0.5F);
        mob.playSound(SoundEvents.GENERIC_EXPLODE.value(), 1.2F, 1.4F);
    }
}
