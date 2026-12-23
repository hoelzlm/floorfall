package dev.crawlmode.creature;

import dev.crawlmode.engine.faction.Ability;
import dev.crawlmode.engine.faction.Leap;
import dev.crawlmode.engine.faction.Ripple;
import dev.crawlmode.engine.faction.Scatter;
import dev.crawlmode.engine.space.Vector;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ServerExplosion;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

final class RuinActs {
    private static final double POUNCE_REACH = 0.3;
    private static final double HIGHEST_POUNCE = 1.2;
    private static final double TOSS_ARC = 0.4;
    private static final double TOSS_PUSH = 0.35;
    private static final double WHIRL_PUSH = 0.35;
    private static final double ERUPTION_HEIGHT = 2.5;
    private static final double GROUND_BELOW = 6;
    private static final int RING_EVERY = 2;

    private final Mob mob;
    private final Set<UUID> struck = new HashSet<>();
    private int elapsed;
    private Vec3 place = Vec3.ZERO;
    private Vec3 heading = Vec3.ZERO;
    private Leap leap;

    RuinActs(Mob mob) {
        this.mob = mob;
    }

    void strike(ServerLevel level, Ability ability) {
        elapsed = 0;
        struck.clear();
        LivingEntity target = mob.getTarget();
        switch (ability.kind()) {
            case FADE -> {
                if (mob instanceof GhostCreature ghost) {
                    ghost.fade(ability.active());
                    AbilityStrikes.particles(level, ability, mob.getBoundingBox().getCenter(), 14, 0.3, 0.03);
                }
            }
            case SCATTER -> {
                if (target != null) {
                    fire(level, ability, target);
                }
            }
            case GRASP -> {
                if (target != null) {
                    AbilityMissile.launch(level, mob, ability, AbilityDriver.muzzle(mob), aimAt(target).scale(ability.speed()));
                }
            }
            case POUNCE -> {
                Vec3 way = target == null ? mob.getLookAngle() : target.position().subtract(mob.position());
                heading = way.multiply(1, 0, 1).normalize();
                leap = Leap.to(way.horizontalDistance(), Math.min(way.y, HIGHEST_POUNCE), ability.speed(), ability.active());
                fly(level, ability);
            }
            case TOSS -> toss(level, ability);
            case ERUPT -> {
                place = groundUnder(level, target == null ? mob : target);
                ring(level, ability, place, ability.radius());
            }
            case WHIRL -> whirl(level, ability);
            case RIPPLE -> place = mob.position();
            case SHOOT, LOB, CHARGE, SLAM, JET, DETONATE, HEAL, RALLY,
                    HATCH, BROOD, LEAP, DIVE, VOLLEY, SWARM, PUDDLE, LASSO -> {}
        }
    }

    void sustain(ServerLevel level, Ability ability) {
        elapsed++;
        switch (ability.kind()) {
            case POUNCE -> fly(level, ability);
            case ERUPT -> smoulder(level, ability);
            case WHIRL -> whirl(level, ability);
            case RIPPLE -> spread(level, ability);
            case FADE, SCATTER, GRASP, TOSS, SHOOT, LOB, CHARGE, SLAM, JET, DETONATE, HEAL, RALLY,
                    HATCH, BROOD, LEAP, DIVE, VOLLEY, SWARM, PUDDLE, LASSO -> {}
        }
    }

    static void fling(LivingEntity victim, Vec3 velocity) {
        victim.setDeltaMovement(velocity.scale(1 - victim.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE)));
        victim.needsSync = true;
    }

    private Vec3 aimAt(LivingEntity target) {
        return target.getBoundingBox().getCenter().subtract(AbilityDriver.muzzle(mob)).normalize();
    }

    private void fire(ServerLevel level, Ability ability, LivingEntity target) {
        Vec3 aim = aimAt(target).scale(ability.speed());
        for (Vector pellet : Scatter.around(new Vector(aim.x, aim.y, aim.z))) {
            AbilityMissile.launch(level, mob, ability, AbilityDriver.muzzle(mob), new Vec3(pellet.x(), pellet.y(), pellet.z()));
        }
        AbilityStrikes.particles(level, ability, AbilityDriver.muzzle(mob).add(aim), 16, 0.25, 0.05);
    }

    private void fly(ServerLevel level, Ability ability) {
        if (elapsed >= leap.ticks() || !struck.isEmpty()) {
            return;
        }
        mob.getNavigation().stop();
        mob.setDeltaMovement(heading.x * leap.forward(), leap.riseAt(elapsed), heading.z * leap.forward());
        mob.resetFallDistance();
        for (LivingEntity victim : AbilityStrikes.foesIn(level, mob, mob.getBoundingBox().inflate(POUNCE_REACH))) {
            if (struck.add(victim.getUUID())) {
                push(level, ability, victim, ability.damage(), 0.6);
                mob.setDeltaMovement(heading.scale(-0.15));
            }
        }
        if (elapsed == 0) {
            AbilityStrikes.particles(level, ability, mob.position(), 10, 0.3, 0.05);
        }
    }

    private void toss(ServerLevel level, Ability ability) {
        Vec3 ahead = Vec3.directionFromRotation(0, mob.getYHeadRot());
        for (LivingEntity victim : AbilityStrikes.foesIn(level, mob, mob.getBoundingBox().inflate(ability.maxRange()))) {
            Vec3 way = victim.position().subtract(mob.position()).multiply(1, 0, 1).normalize();
            if (mob.distanceTo(victim) <= ability.maxRange() && way.dot(ahead) >= TOSS_ARC
                    && AbilityStrikes.hurt(level, mob, victim, level.damageSources().mobAttack(mob), ability, ability.damage())) {
                fling(victim, way.scale(TOSS_PUSH).add(0, ability.speed(), 0));
            }
        }
        AbilityStrikes.particles(level, ability, mob.position().add(ahead.scale(mob.getBbWidth())), 14, 0.4, 0.06);
    }

    private void smoulder(ServerLevel level, Ability ability) {
        if (elapsed % RING_EVERY == 0) {
            ring(level, ability, place, ability.radius());
        }
        if (elapsed == ability.active() - 1) {
            erupt(level, ability);
        }
    }

    private void erupt(ServerLevel level, Ability ability) {
        AABB column = new AABB(place, place).inflate(ability.radius(), 0, ability.radius()).expandTowards(0, ERUPTION_HEIGHT, 0);
        for (LivingEntity victim : AbilityStrikes.foesIn(level, mob, column)) {
            double distance = victim.position().subtract(place).horizontalDistance();
            if (ServerExplosion.getSeenPercent(place.add(0, 0.2, 0), victim) > 0
                    && AbilityStrikes.hurt(level, mob, victim, level.damageSources().mobAttack(mob), ability, ability.damageAt(distance))
                    && ability.speed() > 0) {
                fling(victim, victim.getDeltaMovement().multiply(1, 0, 1).add(0, ability.speed(), 0));
            }
        }
        for (double height = 0.2; height < ERUPTION_HEIGHT; height += 0.4) {
            AbilityStrikes.particles(level, ability, place.add(0, height, 0), 14, ability.radius() / 3, 0.05);
        }
    }

    private void whirl(ServerLevel level, Ability ability) {
        for (LivingEntity victim : AbilityStrikes.foesIn(level, mob, mob.getBoundingBox().inflate(ability.radius(), 0, ability.radius()))) {
            if (mob.distanceTo(victim) <= ability.radius() && mob.getSensing().hasLineOfSight(victim)) {
                push(level, ability, victim, ability.damage(), WHIRL_PUSH);
            }
        }
        for (int lamp = 0; lamp < 3; lamp++) {
            double turn = elapsed * 0.7 + lamp * 0.25;
            Vec3 at = mob.position().add(Math.cos(turn) * ability.radius(), 0.9, Math.sin(turn) * ability.radius());
            AbilityStrikes.particles(level, ability, at, 2, 0.08, 0.01);
        }
    }

    private void spread(ServerLevel level, Ability ability) {
        Ripple ripple = new Ripple(ability.radius(), ability.active());
        AABB ground = new AABB(place, place).inflate(ability.radius(), 1, ability.radius());
        for (LivingEntity victim : AbilityStrikes.foesIn(level, mob, ground)) {
            Vec3 way = victim.position().subtract(place);
            if (ripple.hits(elapsed, way.horizontalDistance(), way.y) && mob.getSensing().hasLineOfSight(victim)
                    && struck.add(victim.getUUID())) {
                push(level, ability, victim, ability.damage(), WHIRL_PUSH);
            }
        }
        ring(level, ability, place, ripple.radiusAt(elapsed));
    }

    private void push(ServerLevel level, Ability ability, LivingEntity victim, double damage, double strength) {
        if (AbilityStrikes.hurt(level, mob, victim, level.damageSources().mobAttack(mob), ability, damage)) {
            victim.knockback(strength, mob.getX() - victim.getX(), mob.getZ() - victim.getZ(),
                    level.damageSources().mobAttack(mob), (float) damage);
        }
    }

    private static void ring(ServerLevel level, Ability ability, Vec3 centre, double radius) {
        int points = (int) Math.max(8, radius * 9);
        for (int i = 0; i < points; i++) {
            double turn = 2 * Math.PI * i / points;
            AbilityStrikes.particles(level, ability, centre.add(Math.cos(turn) * radius, 0.15, Math.sin(turn) * radius), 1, 0.02, 0);
        }
    }

    private static Vec3 groundUnder(ServerLevel level, LivingEntity entity) {
        Vec3 from = entity.position().add(0, 0.1, 0);
        return level.clip(new ClipContext(from, from.subtract(0, GROUND_BELOW, 0), ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, entity)).getLocation();
    }
}
