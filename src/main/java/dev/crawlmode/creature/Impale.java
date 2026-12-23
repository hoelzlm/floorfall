package dev.crawlmode.creature;

import dev.crawlmode.engine.boss.SignatureRules;
import dev.crawlmode.engine.faction.Ability;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.Vec3;

final class Impale extends Signature {
    private static final double HIGHEST = 6;
    private static final double HEADROOM = 0.3;
    private static final double CLIMB = 0.18;
    private static final double DRIFT = 0.12;
    private static final double STANDS_OFF = 4;

    private GroundMark shadow;
    private Vec3 spot = Vec3.ZERO;
    private double perch;
    private boolean landed;

    Impale(BossDriver boss, Ability ability) {
        super(boss, ability);
    }

    @Override
    void windUp(ServerLevel level, int tick) {
        if (tick == 0) {
            Vec3 above = mob.position().add(0, mob.getBbHeight(), 0);
            double ceiling = level.clip(new ClipContext(above, above.add(0, HIGHEST, 0), ClipContext.Block.COLLIDER,
                    ClipContext.Fluid.NONE, mob)).getLocation().y;
            perch = Math.min(boss.floorHeight() + HIGHEST, ceiling) - mob.getBbHeight() - HEADROOM;
            shadow = mark(GroundMark.circle(level, GroundMark.Form.CIRCLE, boss.onFloor(aim()), ability.radius(), ability.windup() + 4));
        }
        if (tick < SignatureRules.impaleLocksAt(ability)) {
            spot = boss.onFloor(aim());
            shadow.setPos(spot);
        } else if (tick == SignatureRules.impaleLocksAt(ability)) {
            mob.playSound(SoundEvents.TRIDENT_RETURN, 2, 0.6F);
        }
        Vec3 way = spot.subtract(mob.position()).multiply(1, 0, 1);
        double nearer = way.length() > STANDS_OFF ? DRIFT : 0;
        double climb = Math.clamp(perch - mob.getY(), -CLIMB, CLIMB);
        mob.setDeltaMovement(way.normalize().scale(nearer).add(0, climb, 0));
        boss.faceTowards(spot);
    }

    @Override
    void strike(ServerLevel level) {
        sustain(level, 0);
    }

    @Override
    void sustain(ServerLevel level, int tick) {
        if (landed) {
            return;
        }
        Vec3 way = spot.subtract(mob.position());
        if (way.length() <= ability.speed() || tick >= ability.active() - 1) {
            land(level);
        } else {
            mob.setDeltaMovement(way.normalize().scale(ability.speed()));
            burst(level, mob.position(), 3, 0.3);
        }
    }

    private void land(ServerLevel level) {
        landed = true;
        mob.setDeltaMovement(0, -ability.speed(), 0);
        boolean missed = true;
        for (LivingEntity victim : foes(level)) {
            if (isWithin(victim, spot, ability.radius()) && hurt(level, victim)) {
                missed = false;
            }
        }
        level.sendParticles(ParticleTypes.DUST_PLUME, spot.x, spot.y + 0.2, spot.z, 30, ability.radius() / 2, 0.1, ability.radius() / 2, 0.1);
        mob.playSound(SoundEvents.MACE_SMASH_GROUND, 2, 0.9F);
        if (missed) {
            if (mob instanceof FlyingCreature flyer) {
                flyer.ground(ability.specials().stun());
            }
            boss.stagger(ability.specials().stun());
        } else {
            boss.cutShort();
        }
    }
}
