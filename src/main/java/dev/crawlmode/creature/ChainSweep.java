package dev.crawlmode.creature;

import dev.crawlmode.engine.boss.Lane;
import dev.crawlmode.engine.boss.Sweep;
import dev.crawlmode.engine.faction.Ability;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

final class ChainSweep extends Signature {
    private static final double HALF_WIDTH = 0.55;
    private static final double PUSH = 1;
    private static final int RATTLES_EVERY = 10;

    private final Set<UUID> struck = new HashSet<>();
    private Sweep sweep;
    private GroundMark chain;

    ChainSweep(BossDriver boss, Ability ability) {
        super(boss, ability);
    }

    @Override
    void windUp(ServerLevel level, int tick) {
        if (tick == 0) {
            Vec3 at = aim();
            double yaw = Lane.towards(mob.getX(), mob.getZ(), at.x, at.z, 1, 1).yaw() + 30;
            sweep = new Sweep(yaw, ability.radius(), HALF_WIDTH, ability.active());
            chain = mark(GroundMark.lane(level, sweep.laneAt(0, mob.getX(), mob.getZ()), boss.floorHeight(), ability.windup()));
        }
        if (tick % RATTLES_EVERY == 0) {
            mob.playSound(SoundEvents.CHAIN_HIT, 2, 0.5F + 0.02F * tick);
        }
        chain.aim(sweep.laneAt(0, mob.getX(), mob.getZ()), boss.floorHeight());
        boss.face(sweep.yawAt(0));
        links(level, 0);
    }

    @Override
    void strike(ServerLevel level) {
        chain.discard();
        chain = mark(GroundMark.lane(level, sweep.laneAt(0, mob.getX(), mob.getZ()), boss.floorHeight(), ability.active()));
        turn(level, 0);
    }

    @Override
    void sustain(ServerLevel level, int tick) {
        turn(level, tick);
        if (tick >= ability.active() - 1) {
            mob.playSound(SoundEvents.CHAIN_FALL, 2, 0.6F);
            if (struck.isEmpty()) {
                boss.stagger(ability.specials().stun());
            }
        }
    }

    private void turn(ServerLevel level, int tick) {
        mob.setDeltaMovement(0, mob.getDeltaMovement().y, 0);
        boss.face(sweep.yawAt(tick));
        chain.aim(sweep.laneAt(tick, mob.getX(), mob.getZ()), boss.floorHeight());
        links(level, tick);
        for (LivingEntity victim : foes(level)) {
            Vec3 away = victim.position().subtract(mob.position());
            if (sweep.hits(tick, away.x, away.z, victim.getY() - boss.floorHeight()) && mob.hasLineOfSight(victim) && struck.add(victim.getUUID())) {
                AbilityStrikes.push(level, mob, ability, victim, ability.damage(), PUSH);
            }
        }
        if (tick % RATTLES_EVERY == 0) {
            mob.playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 2, 0.5F);
        }
    }

    private void links(ServerLevel level, int tick) {
        Lane lane = sweep.laneAt(tick, mob.getX(), mob.getZ());
        for (double away = 1.5; away <= lane.length(); away += 1.5) {
            burst(level, new Vec3(lane.x() + lane.towardsX() * away, boss.floorHeight() + 0.25, lane.z() + lane.towardsZ() * away), 1, 0.05);
        }
    }
}
