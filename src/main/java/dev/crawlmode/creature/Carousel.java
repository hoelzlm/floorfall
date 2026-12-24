package dev.crawlmode.creature;

import dev.crawlmode.engine.boss.Carom;
import dev.crawlmode.engine.boss.Lane;
import dev.crawlmode.engine.faction.Ability;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

final class Carousel extends Signature {
    private static final double PUSH = 1.4;
    private static final double REACH = 0.3;
    private static final double LANES_APART = 0.012;
    private static final double SKIMS_AT = 0.05;

    private final Set<UUID> struck = new HashSet<>();
    private Carom carom;
    private int lanesDone;

    Carousel(BossDriver boss, Ability ability) {
        super(boss, ability);
    }

    @Override
    void windUp(ServerLevel level, int tick) {
        if (tick == 0) {
            Vec3 at = aim();
            Lane first = Lane.towards(mob.getX(), mob.getZ(), at.x, at.z, ability.speed() * ability.active(), mob.getBbWidth() / 2 + REACH);
            carom = Carom.slide((x, z) -> isInside(bodyAt(x, z)) && level.noCollision(mob, bodyAt(x, z)), first, ability.specials().count());
            for (Lane lane : carom.lanes()) {
                double above = boss.floorHeight() + LANES_APART * carom.lanes().indexOf(lane);
                mark(GroundMark.lane(level, lane, above, ability.windup() + ability.active()));
            }
        }
        if (!carom.lanes().isEmpty()) {
            boss.face(carom.lanes().getFirst().yaw());
        }
        mob.playSound(SoundEvents.NOTE_BLOCK_CHIME.value(), 1, 0.6F + (tick * 7 % 12) / 12F);
    }

    private boolean isInside(AABB body) {
        AABB lair = boss.lairBox();
        return body.minX >= lair.minX && body.maxX <= lair.maxX && body.minZ >= lair.minZ && body.maxZ <= lair.maxZ;
    }

    private AABB bodyAt(double x, double z) {
        double half = mob.getBbWidth() / 2;
        double floor = boss.floorHeight() + SKIMS_AT;
        return new AABB(x - half, floor, z - half, x + half, floor + mob.getBbHeight(), z + half);
    }

    @Override
    void strike(ServerLevel level) {
        slide(level, 0);
    }

    @Override
    void sustain(ServerLevel level, int tick) {
        slide(level, tick);
        if (carom.lanes().isEmpty() || tick * ability.speed() >= carom.length() || tick >= ability.active() - 1) {
            mob.setDeltaMovement(Vec3.ZERO);
            mob.playSound(SoundEvents.ANVIL_LAND, 1.5F, 0.6F);
            if (struck.isEmpty()) {
                boss.stagger(ability.specials().stun());
            } else {
                boss.cutShort();
            }
        }
    }

    private void slide(ServerLevel level, int tick) {
        if (carom.lanes().isEmpty()) {
            return;
        }
        double way = tick * ability.speed();
        Carom.Point next = carom.at(way + ability.speed());
        double lift = boss.floorHeight() + SKIMS_AT - mob.getY();
        mob.setDeltaMovement(next.x() - mob.getX(), lift, next.z() - mob.getZ());
        boss.face(next.yaw());
        burst(level, mob.position().add(0, 0.2, 0), 4, 0.6);
        int lanes = lanesPassed(way);
        if (lanes > lanesDone) {
            lanesDone = lanes;
            mob.playSound(SoundEvents.SLIME_BLOCK_FALL, 2, 0.6F);
            mob.playSound(SoundEvents.NOTE_BLOCK_BELL.value(), 2, 0.8F + 0.2F * lanes);
        }
        for (LivingEntity victim : AbilityStrikes.foesIn(level, mob, mob.getBoundingBox().inflate(REACH, 0.5, REACH))) {
            if (struck.add(victim.getUUID())) {
                AbilityStrikes.push(level, mob, ability, victim, ability.damage(), PUSH);
            }
        }
    }

    private int lanesPassed(double way) {
        int passed = 0;
        double left = way;
        for (Lane lane : carom.lanes()) {
            left -= lane.length();
            if (left < 0) {
                return passed;
            }
            passed++;
        }
        return passed;
    }
}
