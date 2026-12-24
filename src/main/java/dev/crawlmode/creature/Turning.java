package dev.crawlmode.creature;

import dev.crawlmode.engine.boss.Lane;
import dev.crawlmode.engine.faction.Ability;
import dev.crawlmode.engine.rail.Turntable;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

final class Turning extends Signature {
    private static final double PUSH = 0.7;
    private static final int LETS_UP_FOR = 25;
    private static final int CLANKS_EVERY = 8;

    private final Map<UUID, Integer> struck = new HashMap<>();
    private final GroundMark[] arms = new GroundMark[2];
    private Turntable table;

    Turning(BossDriver boss, Ability ability) {
        super(boss, ability);
    }

    @Override
    void windUp(ServerLevel level, int tick) {
        if (tick == 0) {
            Vec3 at = aim();
            double start = Lane.towards(mob.getX(), mob.getZ(), at.x, at.z, 1, 1).yaw() + 90;
            table = new Turntable(start, mob.getRandom().nextBoolean() ? 1 : -1, ability.speed(), ability.radius(), ability.maxRange());
            for (int i = 0; i < arms.length; i++) {
                arms[i] = mark(GroundMark.lane(level, arm(0, i), boss.floorHeight(), ability.windup() + ability.active()));
            }
        }
        boss.face(table.yaw(0) - 90);
        hint(level, tick);
    }

    @Override
    void strike(ServerLevel level) {
        sustain(level, 0);
    }

    @Override
    void sustain(ServerLevel level, int tick) {
        mob.setDeltaMovement(0, mob.getDeltaMovement().y, 0);
        boss.face(table.yaw(tick) - 90);
        for (int i = 0; i < arms.length; i++) {
            Lane arm = arm(tick, i);
            arms[i].aim(arm, boss.floorHeight());
            for (double along = 1; along < arm.length(); along += 1.2) {
                burst(level, new Vec3(arm.x() + arm.towardsX() * along, boss.floorHeight() + 0.35, arm.z() + arm.towardsZ() * along), 1, 0.12);
            }
        }
        for (LivingEntity victim : foes(level)) {
            if (table.sweeps(tick, victim.getX() - mob.getX(), victim.getZ() - mob.getZ(), victim.getY() - boss.floorHeight())
                    && tick - struck.getOrDefault(victim.getUUID(), -LETS_UP_FOR) >= LETS_UP_FOR && mob.getSensing().hasLineOfSight(victim)) {
                struck.put(victim.getUUID(), tick);
                AbilityStrikes.push(level, mob, ability, victim, ability.damage(), PUSH);
            }
        }
        if (tick % CLANKS_EVERY == 0) {
            mob.playSound(SoundEvents.PISTON_CONTRACT, 2, 0.5F);
        }
    }

    private Lane arm(int tick, int which) {
        Vec3 way = Vec3.directionFromRotation(0, (float) table.yaw(tick) + 180 * which);
        return new Lane(mob.getX(), mob.getZ(), way.x, way.z, table.reach(), table.halfWidth());
    }

    private void hint(ServerLevel level, int tick) {
        int ahead = tick % 20 * 2;
        for (int i = 0; i < arms.length; i++) {
            Lane arm = arm(ahead, i);
            double out = table.reach() * 0.6;
            burst(level, new Vec3(arm.x() + arm.towardsX() * out, boss.floorHeight() + 0.3, arm.z() + arm.towardsZ() * out), 3, 0.15);
        }
        if (tick % CLANKS_EVERY == 0) {
            mob.playSound(SoundEvents.PISTON_EXTEND, 2, 0.5F);
        }
    }
}
