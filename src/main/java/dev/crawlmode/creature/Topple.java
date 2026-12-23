package dev.crawlmode.creature;

import dev.crawlmode.engine.boss.Lane;
import dev.crawlmode.engine.faction.Ability;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

final class Topple extends Signature {
    private static final double PUSH = 1.1;

    private Lane lane;

    Topple(BossDriver boss, Ability ability) {
        super(boss, ability);
    }

    @Override
    void windUp(ServerLevel level, int tick) {
        if (tick == 0) {
            Vec3 at = aim();
            lane = Lane.towards(mob.getX(), mob.getZ(), at.x, at.z, ability.maxRange(), ability.radius());
            mark(GroundMark.lane(level, lane, boss.floorHeight(), ability.windup()));
        }
        boss.face(lane.yaw());
    }

    @Override
    void strike(ServerLevel level) {
        for (LivingEntity victim : foes(level)) {
            if (lane.covers(victim.getX(), victim.getZ(), victim.getBbWidth() / 3) && mob.getSensing().hasLineOfSight(victim)) {
                AbilityStrikes.push(level, mob, ability, victim, ability.damage(), PUSH);
            }
        }
        for (double along = mob.getBbWidth() / 2; along <= lane.length(); along += 0.8) {
            Vec3 at = new Vec3(lane.x() + lane.towardsX() * along, boss.floorHeight() + 0.2, lane.z() + lane.towardsZ() * along);
            burst(level, at, 8, lane.halfWidth() / 2);
            level.sendParticles(ParticleTypes.DUST_PLUME, at.x, at.y, at.z, 4, 0.5, 0.1, 0.5, 0.05);
        }
        mob.playSound(SoundEvents.MACE_SMASH_GROUND_HEAVY, 2, 0.7F);
    }
}
