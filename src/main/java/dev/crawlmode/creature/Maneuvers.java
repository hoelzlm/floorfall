package dev.crawlmode.creature;

import dev.crawlmode.engine.faction.Ability;
import dev.crawlmode.engine.faction.AbilityKind;
import dev.crawlmode.engine.faction.Leap;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

final class Maneuvers {
    private static final double SHORT_OF_THE_TARGET = 0.6;
    private static final double HIGHEST_STEP = 1.5;
    private static final double DEEPEST_DROP = -3;
    private static final double LANDING_PUSH = 0.6;
    private static final double DIVE_REACH = 0.35;
    private static final double DIVE_PUSH = 0.5;
    private static final double SKIMS_ABOVE = 0.4;
    private static final double GEYSER_HEIGHT = 2.5;
    private static final double GEYSER_LIFT = 0.8;
    private static final int RING_POINTS = 20;

    private final Mob mob;
    private final Set<UUID> struck = new HashSet<>();
    private Leap leap = new Leap(0, 0, 1);
    private Vec3 heading = Vec3.ZERO;
    private Vec3 mark = Vec3.ZERO;
    private double lowest;
    private int step;

    Maneuvers(Mob mob) {
        this.mob = mob;
    }

    void windUp(ServerLevel level, Ability ability, boolean first) {
        if (ability.kind() != AbilityKind.ERUPT) {
            return;
        }
        if (first) {
            mark = AbilityStrikes.groundBelow(level, mob, mob.getTarget() == null ? mob.position() : mob.getTarget().position());
        }
        if (mob.tickCount % 2 == 0) {
            for (int point = 0; point < RING_POINTS; point++) {
                double turn = Math.PI * 2 * point / RING_POINTS;
                AbilityStrikes.particles(level, ability,
                        mark.add(Math.cos(turn) * ability.radius(), 0.15, Math.sin(turn) * ability.radius()), 1, 0.02, 0);
            }
        }
    }

    void strike(ServerLevel level, Ability ability) {
        step = 0;
        struck.clear();
        LivingEntity target = mob.getTarget();
        Vec3 aim = target == null ? mob.position().add(mob.getLookAngle().scale(ability.maxRange() / 2)) : target.position();
        switch (ability.kind()) {
            case LEAP -> {
                Vec3 path = aim.subtract(mob.position());
                Vec3 flat = path.multiply(1, 0, 1);
                leap = new Leap(Math.max(0, flat.length() - SHORT_OF_THE_TARGET),
                        Math.clamp(path.y, DEEPEST_DROP, HIGHEST_STEP), ability.active());
                heading = flat.normalize();
                sustain(level, ability);
            }
            case DIVE -> {
                Vec3 centre = target == null ? aim : target.getBoundingBox().getCenter();
                heading = centre.subtract(mob.getBoundingBox().getCenter()).normalize();
                lowest = aim.y + SKIMS_ABOVE;
                sustain(level, ability);
            }
            case ERUPT -> erupt(level, ability);
            default -> throw new IllegalArgumentException(ability.kind() + " is no maneuver");
        }
    }

    void sustain(ServerLevel level, Ability ability) {
        mob.getNavigation().stop();
        if (ability.kind() == AbilityKind.LEAP) {
            leap(level, ability);
        } else {
            dive(level, ability);
        }
        step++;
    }

    private void leap(ServerLevel level, Ability ability) {
        boolean lands = step == ability.active() - 1;
        if (lands) {
            for (LivingEntity victim : AbilityStrikes.foesIn(level, mob, mob.getBoundingBox().inflate(ability.radius(), 0.5, ability.radius()))) {
                AbilityStrikes.push(level, mob, ability, victim, ability.damage(), LANDING_PUSH);
            }
            AbilityStrikes.particles(level, ability, mob.position().add(0, 0.1, 0), 16, ability.radius() / 2, 0.05);
        }
        mob.setDeltaMovement(heading.x * leap.forward(), leap.up(step), heading.z * leap.forward());
        mob.resetFallDistance();
        faceHeading();
    }

    private void dive(ServerLevel level, Ability ability) {
        double drop = mob.getY() <= lowest ? Math.max(0, heading.y) : heading.y;
        mob.setDeltaMovement(heading.x * ability.speed(), drop * ability.speed(), heading.z * ability.speed());
        faceHeading();
        AbilityStrikes.particles(level, ability, mob.getBoundingBox().getCenter(), 1, 0.1, 0.01);
        for (LivingEntity victim : AbilityStrikes.foesIn(level, mob, mob.getBoundingBox().inflate(DIVE_REACH))) {
            if (struck.add(victim.getUUID())) {
                AbilityStrikes.push(level, mob, ability, victim, ability.damage(), DIVE_PUSH);
            }
        }
    }

    private void erupt(ServerLevel level, Ability ability) {
        AABB column = new AABB(mark, mark).inflate(ability.radius(), 0, ability.radius()).expandTowards(0, GEYSER_HEIGHT, 0);
        for (LivingEntity victim : AbilityStrikes.foesIn(level, mob, column)) {
            double away = victim.position().subtract(mark).horizontalDistance();
            double damage = ability.damageAt(away);
            if (damage > 0 && AbilityStrikes.hurt(level, mob, victim, level.damageSources().indirectMagic(mob, mob), ability, damage)) {
                victim.setDeltaMovement(victim.getDeltaMovement().multiply(1, 0, 1).add(0, GEYSER_LIFT, 0));
                victim.needsSync = true;
            }
        }
        for (double up = 0; up < GEYSER_HEIGHT; up += 0.5) {
            AbilityStrikes.particles(level, ability, mark.add(0, up, 0), 14, ability.radius() / 3, 0.06);
        }
    }

    private void faceHeading() {
        mob.setYRot((float) Math.toDegrees(Math.atan2(-heading.x, heading.z)));
        mob.yBodyRot = mob.getYRot();
        mob.yHeadRot = mob.getYRot();
    }
}
