package dev.crawlmode.creature;

import dev.crawlmode.combat.Targets;
import dev.crawlmode.engine.boss.Lair;
import dev.crawlmode.engine.boss.Lane;
import dev.crawlmode.engine.cold.SnowSpiral;
import dev.crawlmode.engine.faction.Ability;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

final class Avalanche extends Signature {
    private static final int SIDES_AHEAD = 3;
    private static final int LETS_UP_FOR = 25;
    private static final int RUMBLES_EVERY = 6;
    private static final double PUSH = 0.9;
    private static final double CLIMBS_UP_TO = 4.5;
    private static final double CLIMBS = 0.6;
    private static final double LOWEST_CORE = 0.6;

    private final Map<UUID, Integer> struck = new HashMap<>();
    private SnowSpiral spiral;
    private ColdProp ball;
    private int marked;

    Avalanche(BossDriver boss, Ability ability) {
        super(boss, ability);
    }

    @Override
    void windUp(ServerLevel level, int tick) {
        if (tick == 0) {
            Lair lair = Territory.lairOf(mob).orElseThrow();
            spiral = SnowSpiral.around((lair.minX() + lair.maxX()) / 2.0, (lair.minZ() + lair.maxZ()) / 2.0, mob.getRandom().nextInt(4),
                    mob.getRandom().nextBoolean(), ability.radius(), ability.speed());
            marked = 0;
            announceUpTo(level, SIDES_AHEAD, -ability.windup());
            ball = ColdProp.show(level, ColdProp.Form.SNOWBALL, spot(0), radius(0), yaw(0));
        }
        ball.moveTo(spot(0), radius(0) * (tick + 1) / ability.windup(), yaw(0));
        rumble(tick);
    }

    private void announceUpTo(ServerLevel level, int side, int now) {
        for (; marked < spiral.sides().size() && marked <= side; marked++) {
            Lane lane = spiral.sides().get(marked);
            int passed = marked + 1 < spiral.sides().size() ? spiral.reachesAt(marked + 1) : spiral.ticks();
            mark(GroundMark.lane(level, lane, boss.floorHeight(), passed - now));
        }
    }

    private Vec3 spot(int tick) {
        SnowSpiral.Spot at = spiral.at(tick);
        return new Vec3(at.x(), boss.floorHeight(), at.z());
    }

    private Vec3 overObstacles(ServerLevel level, Vec3 at) {
        double top = AbilityStrikes.groundBelow(level, mob, at.add(0, CLIMBS_UP_TO, 0), CLIMBS_UP_TO + 1).y;
        return new Vec3(at.x, Mth.approach((float) ball.getY(), (float) top, (float) CLIMBS), at.z);
    }

    private double radius(int tick) {
        return spiral.sides().get(spiral.at(tick).side()).halfWidth();
    }

    private double yaw(int tick) {
        return spiral.sides().get(spiral.at(tick).side()).yaw();
    }

    private void rumble(int tick) {
        if (tick % RUMBLES_EVERY == 0) {
            mob.playSound(SoundEvents.SNOW_BREAK, 3, 0.5F);
            mob.playSound(SoundEvents.RAVAGER_STEP, 2, 0.5F);
        }
    }

    @Override
    void strike(ServerLevel level) {
        sustain(level, 0);
    }

    @Override
    void sustain(ServerLevel level, int tick) {
        if (ball == null) {
            return;
        }
        Vec3 at = overObstacles(level, spot(tick));
        Lane lane = spiral.sides().get(spiral.at(tick).side());
        announceUpTo(level, spiral.at(tick).side() + SIDES_AHEAD, tick);
        ball.moveTo(at, radius(tick), yaw(tick));
        level.sendParticles(ParticleTypes.ITEM_SNOWBALL, at.x, at.y + 0.2, at.z, 4, 0.7, 0.1, 0.7, 0);
        rumble(tick);
        Vec3 core = at.add(0, Math.max(LOWEST_CORE, radius(tick) / 2), 0);
        for (LivingEntity victim : foes(level)) {
            if (isWithin(victim, at, radius(tick)) && Targets.isOpen(level, core, victim) && tick - struck.getOrDefault(victim.getUUID(), -LETS_UP_FOR) >= LETS_UP_FOR) {
                struck.put(victim.getUUID(), tick);
                if (hurt(level, victim)) {
                    RuinActs.fling(victim, new Vec3(lane.towardsX() * PUSH, 0.35, lane.towardsZ() * PUSH));
                }
            }
        }
        if (tick >= spiral.ticks()) {
            level.sendParticles(ParticleTypes.ITEM_SNOWBALL, at.x, at.y + 1, at.z, 120, 1, 1, 1, 0.2);
            mob.playSound(SoundEvents.GENERIC_EXPLODE.value(), 1, 1.4F);
            ball.discard();
            ball = null;
            if (struck.isEmpty()) {
                boss.stagger(ability.specials().stun());
            } else {
                boss.cutShort();
            }
        }
    }

    @Override
    void end(ServerLevel level) {
        super.end(level);
        if (ball != null) {
            ball.discard();
        }
    }
}
