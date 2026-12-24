package dev.crawlmode.creature;

import dev.crawlmode.engine.faction.Ability;
import dev.crawlmode.engine.faction.AbilityKind;
import dev.crawlmode.engine.faction.Facing;
import dev.crawlmode.engine.space.Vector;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

final class ArcadeActs {
    private static final int TUGS_EVERY = 5;
    private static final double DRAG_PUSH = 0.9;
    private static final float GUARD_TURN = 4;
    private static final double GUARD_ADVANCE = 0.09;
    private static final double GUARD_STOPS_AT = 1.4;
    private static final int PINCHES_EVERY = 14;
    private static final double HOLD_STRENGTH = 0.45;
    private static final int HOLD_SLOWNESS = 5;
    private static final double SPARKS_ON_LAND = 2.2;
    private static final double BITES_WITHIN = 1.8;
    private static final int NOTES_EVERY = 8;

    private final Mob mob;
    private int elapsed;
    private float guardYaw;
    private LivingEntity held;

    ArcadeActs(Mob mob) {
        this.mob = mob;
    }

    static boolean wardsOff(CrawlCreature creature, DamageSource source) {
        Vec3 from = source.getSourcePosition();
        return creature.act().filter(AbilityKind.GUARD::equals).isPresent() && !creature.isWindingUp() && from != null
                && Facing.shields(creature.getYRot(), from.x - creature.getX(), from.z - creature.getZ());
    }

    void windUp(ServerLevel level, Ability ability, boolean first) {
        elapsed = first ? 0 : elapsed + 1;
        if (ability.kind() == AbilityKind.CRESCENDO && elapsed % NOTES_EVERY == 0) {
            float share = (float) elapsed / ability.windup();
            mob.playSound(SoundEvents.NOTE_BLOCK_FLUTE.value(), 1.5F, 0.6F + 1.3F * share);
            level.sendParticles(ParticleTypes.NOTE, mob.getX(), mob.getEyeY() + 0.6, mob.getZ(), 0, share, 0, 0, 1);
        }
    }

    void strike(ServerLevel level, Ability ability) {
        elapsed = 0;
        guardYaw = mob.getYRot();
        LivingEntity target = mob.getTarget();
        switch (ability.kind()) {
            case BUBBLE, BOUNCE -> {
                if (target != null) {
                    Vec3 from = AbilityDriver.muzzle(mob);
                    AbilityMissile.launch(level, mob, ability, from,
                            target.getBoundingBox().getCenter().subtract(from).normalize().scale(ability.speed()));
                }
            }
            case CLAMP -> held = target != null && mob.distanceTo(target) <= ability.maxRange() && mob.hasLineOfSight(target) ? target : null;
            case CONDUCT -> conduct(level, ability);
            case CRESCENDO -> sing(level, ability);
            default -> {}
        }
        sustain(level, ability, true);
    }

    void sustain(ServerLevel level, Ability ability) {
        elapsed++;
        sustain(level, ability, elapsed < ability.active() - 1);
    }

    private void sustain(ServerLevel level, Ability ability, boolean goesOn) {
        switch (ability.kind()) {
            case DRAG -> drag(level, ability, goesOn);
            case GUARD -> guard();
            case CLAMP -> clamp(level, ability);
            case LURE -> lure(level, ability, goesOn);
            default -> {}
        }
    }

    private List<LivingEntity> inSight(ServerLevel level, double reach) {
        return AbilityStrikes.foesIn(level, mob, mob.getBoundingBox().inflate(reach)).stream()
                .filter(foe -> mob.distanceTo(foe) <= reach && mob.hasLineOfSight(foe)).toList();
    }

    private void tug(LivingEntity victim, double strength) {
        Vec3 way = mob.position().subtract(victim.position()).multiply(1, 0, 1);
        if (way.length() > mob.getBbWidth() / 2 + 0.6) {
            RuinActs.fling(victim, way.normalize().scale(strength).add(0, Math.min(0, victim.getDeltaMovement().y), 0));
        }
    }

    private void drag(ServerLevel level, Ability ability, boolean goesOn) {
        mob.getNavigation().stop();
        List<LivingEntity> caught = inSight(level, ability.maxRange());
        if (goesOn) {
            for (LivingEntity victim : caught) {
                if (elapsed % TUGS_EVERY == 0) {
                    tug(victim, ability.speed());
                }
                Vec3 at = victim.position().lerp(mob.position(), (elapsed % TUGS_EVERY) / (double) TUGS_EVERY);
                AbilityStrikes.particles(level, ability, at.add(0, 0.6, 0), 3, 0.2, 0.02);
            }
            return;
        }
        for (LivingEntity victim : inSight(level, ability.radius() + mob.getBbWidth() / 2)) {
            AbilityStrikes.push(level, mob, ability, victim, ability.damage(), DRAG_PUSH);
        }
        AbilityStrikes.particles(level, ability, mob.position().add(0, 0.3, 0), 50, ability.radius() / 2, 0.1);
        mob.playSound(SoundEvents.ANVIL_LAND, 0.9F, 0.5F);
    }

    private void guard() {
        mob.getNavigation().stop();
        LivingEntity target = mob.getTarget();
        if (target != null) {
            Vec3 way = target.position().subtract(mob.position());
            float wanted = (float) Math.toDegrees(Math.atan2(-way.x, way.z));
            guardYaw = Mth.approachDegrees(guardYaw, wanted, GUARD_TURN);
            if (way.horizontalDistance() > GUARD_STOPS_AT) {
                Vec3 ahead = Vec3.directionFromRotation(0, guardYaw).scale(GUARD_ADVANCE);
                mob.setDeltaMovement(ahead.x, mob.getDeltaMovement().y, ahead.z);
            }
        }
        mob.setYRot(guardYaw);
        mob.yBodyRot = guardYaw;
        mob.yHeadRot = guardYaw;
    }

    private void clamp(ServerLevel level, Ability ability) {
        mob.getNavigation().stop();
        if (held == null || !held.isAlive() || mob.distanceTo(held) > ability.maxRange() + 2) {
            held = null;
            return;
        }
        BossDriver.turn(mob, held.position());
        Vec3 claw = mob.position().add(Vec3.directionFromRotation(0, mob.getYRot()).scale(mob.getBbWidth() / 2 + held.getBbWidth() / 2));
        Vec3 way = claw.subtract(held.position()).multiply(1, 0, 1);
        RuinActs.fling(held, way.scale(HOLD_STRENGTH).add(0, Math.min(0, held.getDeltaMovement().y), 0));
        held.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 6, HOLD_SLOWNESS, false, false), mob);
        if (elapsed % PINCHES_EVERY == 0) {
            AbilityStrikes.hurt(level, mob, held, level.damageSources().mobAttack(mob), ability, ability.damage());
            AbilityStrikes.particles(level, ability, held.getBoundingBox().getCenter(), 6, 0.3, 0.05);
        }
    }

    private void conduct(ServerLevel level, Ability ability) {
        for (LivingEntity victim : inSight(level, ability.radius())) {
            boolean wet = victim.isInWater();
            if (wet || mob.distanceTo(victim) <= SPARKS_ON_LAND) {
                AbilityStrikes.hurt(level, mob, victim, level.damageSources().mobAttack(mob), ability, ability.damage());
                AbilityStrikes.particles(level, ability, victim.getBoundingBox().getCenter(), 14, 0.4, 0.2);
            }
        }
        for (double away = 1; away <= ability.radius(); away++) {
            for (int i = 0; i < away * 4; i++) {
                double turn = i * Math.PI / (away * 2);
                Vec3 at = mob.position().add(Math.cos(turn) * away, 0.1, Math.sin(turn) * away);
                if (away <= SPARKS_ON_LAND || !level.getFluidState(BlockPos.containing(at.add(0, -0.3, 0))).isEmpty()) {
                    AbilityStrikes.particles(level, ability, at, 1, 0.1, 0.05);
                }
            }
        }
    }

    private void lure(ServerLevel level, Ability ability, boolean goesOn) {
        mob.getNavigation().stop();
        for (LivingEntity victim : inSight(level, ability.maxRange())) {
            boolean close = mob.distanceTo(victim) <= mob.getBbWidth() / 2 + BITES_WITHIN;
            if (!goesOn && close) {
                AbilityStrikes.push(level, mob, ability, victim, ability.damage(), 0.5);
                mob.playSound(SoundEvents.EVOKER_FANGS_ATTACK, 1, 0.7F);
            } else if (goesOn && elapsed % TUGS_EVERY == 0 && meetsItsGaze(victim)) {
                tug(victim, ability.speed());
                AbilityStrikes.particles(level, ability, victim.getEyePosition().add(victim.getLookAngle()), 4, 0.2, 0.02);
            }
        }
        if (elapsed % NOTES_EVERY == 0) {
            AbilityStrikes.particles(level, ability, mob.getEyePosition().add(mob.getLookAngle().scale(0.8)), 5, 0.25, 0.02);
        }
    }

    private boolean meetsItsGaze(LivingEntity victim) {
        Vec3 gaze = victim.getLookAngle();
        Vec3 way = mob.getEyePosition().subtract(victim.getEyePosition());
        return Facing.looksAt(new Vector(gaze.x, gaze.y, gaze.z), new Vector(way.x, way.y, way.z));
    }

    private void sing(ServerLevel level, Ability ability) {
        for (LivingEntity victim : inSight(level, ability.radius())) {
            AbilityStrikes.push(level, mob, ability, victim, ability.damage(), DRAG_PUSH);
        }
        level.sendParticles(ParticleTypes.SONIC_BOOM, mob.getX(), mob.getEyeY(), mob.getZ(), 1, 0, 0, 0, 0);
        AbilityStrikes.particles(level, ability, mob.getEyePosition(), 40, ability.radius() / 4, 0.1);
        mob.playSound(SoundEvents.WARDEN_SONIC_BOOM, 1.2F, 1.6F);
    }
}
