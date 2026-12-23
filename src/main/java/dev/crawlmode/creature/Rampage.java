package dev.crawlmode.creature;

import dev.crawlmode.engine.boss.Lane;
import dev.crawlmode.engine.faction.Ability;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

final class Rampage extends Signature {
    private static final double REACH = 0.5;
    private static final double PUSH = 1.5;
    private static final double STOPPED_SHARE = 0.3;
    private static final int GETS_GOING = 2;
    private static final double CLEARANCE = 0.3;

    private final Set<UUID> trampled = new HashSet<>();
    private Lane lane;
    private Vec3 before = Vec3.ZERO;

    Rampage(BossDriver boss, Ability ability) {
        super(boss, ability);
    }

    @Override
    void windUp(ServerLevel level, int tick) {
        if (tick == 0) {
            Vec3 at = aim();
            lane = Lane.towards(mob.getX(), mob.getZ(), at.x, at.z, ability.maxRange(), mob.getBbWidth() / 2 + CLEARANCE);
            mark(GroundMark.lane(level, lane, boss.floorHeight(), ability.windup() + ability.active() / 2));
        }
        boss.face(lane.yaw());
    }

    @Override
    void strike(ServerLevel level) {
        before = mob.position();
        run(level);
    }

    @Override
    void sustain(ServerLevel level, int tick) {
        double covered = mob.position().subtract(before).horizontalDistance();
        before = mob.position();
        if (tick > GETS_GOING && covered < ability.speed() * STOPPED_SHARE) {
            crash(level);
        } else {
            run(level);
        }
    }

    private void run(ServerLevel level) {
        boss.face(lane.yaw());
        mob.setDeltaMovement(lane.towardsX() * ability.speed(), mob.getDeltaMovement().y, lane.towardsZ() * ability.speed());
        burst(level, mob.position().add(0, 0.2, 0), 4, 0.5);
        for (LivingEntity victim : AbilityStrikes.foesIn(level, mob, mob.getBoundingBox().inflate(REACH, 0, REACH))) {
            if (trampled.add(victim.getUUID())) {
                AbilityStrikes.push(level, mob, ability, victim, ability.damage(), PUSH);
            }
        }
    }

    private void crash(ServerLevel level) {
        mob.setDeltaMovement(Vec3.ZERO);
        mob.playSound(SoundEvents.MACE_SMASH_GROUND, 2, 0.6F);
        burst(level, mob.getEyePosition().add(lane.towardsX(), -0.5, lane.towardsZ()), 30, 0.6);
        if (trampled.isEmpty()) {
            boss.stagger(ability.specials().stun());
        } else {
            boss.cutShort();
        }
    }
}
