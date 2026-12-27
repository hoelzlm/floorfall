package dev.crawlmode.creature;

import dev.crawlmode.engine.arcade.Crosshair;
import dev.crawlmode.engine.boss.Lane;
import dev.crawlmode.engine.faction.Ability;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

final class ClawDrop extends Signature {
    private static final Component NOTICE = Component.translatable("crawlmode.boss.crosshair");
    private static final double SHARE_OF_THE_BODY = 0.33;
    private static final double CROSSING_RADIUS = 1.4;
    private static final double REFUGE_RADIUS = 0.9;
    private static final double BETWEEN_SPARKS = 0.7;
    private static final int CLICKS_EVERY = 5;

    private Crosshair claw;
    private Crosshair.Point at;
    private GroundMark eastward;
    private GroundMark southward;
    private boolean struck;

    ClawDrop(BossDriver boss, Ability ability) {
        super(boss, ability);
    }

    @Override
    void windUp(ServerLevel level, int tick) {
        if (tick == 0) {
            claw = Crosshair.of(ability, boss.lair());
            at = new Crosshair.Point(mob.getX(), mob.getZ());
            tell(level, NOTICE);
            eastward = mark(GroundMark.lane(level, claw.eastward(at), boss.floorHeight(), ability.windup()));
            southward = mark(GroundMark.lane(level, claw.southward(at), boss.floorHeight(), ability.windup()));
        }
        if (claw.glides(tick)) {
            Vec3 victim = aim();
            at = claw.follow(at, new Crosshair.Point(victim.x, victim.z));
            eastward.aim(claw.eastward(at), boss.floorHeight());
            southward.aim(claw.southward(at), boss.floorHeight());
            if (tick % CLICKS_EVERY == 0) {
                level.playSound(null, at.x(), boss.floorHeight() + 1, at.z(), SoundEvents.NOTE_BLOCK_HAT.value(), mob.getSoundSource(), 2, 1.4F);
            }
        } else if (!claw.glides(tick - 1)) {
            stop(level, ability.windup() - tick);
        }
    }

    private void stop(ServerLevel level, int left) {
        mark(GroundMark.circle(level, GroundMark.Form.CIRCLE, floor(at), CROSSING_RADIUS, left));
        claw.aside(at).forEach(spot -> mark(GroundMark.circle(level, GroundMark.Form.REFUGE, floor(spot), REFUGE_RADIUS, left)));
        level.playSound(null, at.x(), boss.floorHeight() + 1, at.z(), SoundEvents.NOTE_BLOCK_PLING.value(), mob.getSoundSource(), 3, 0.6F);
    }

    @Override
    void strike(ServerLevel level) {
        drop(level, claw.eastward(at));
        drop(level, claw.southward(at));
        level.sendParticles(ParticleTypes.EXPLOSION, at.x(), boss.floorHeight() + 1, at.z(), 3, 0.5, 0.5, 0.5, 0);
        level.playSound(null, at.x(), boss.floorHeight() + 1, at.z(), SoundEvents.ANVIL_LAND, mob.getSoundSource(), 2, 0.7F);
        for (LivingEntity victim : foes(level)) {
            Crosshair.Hit hit = claw.hits(at, victim.getX(), victim.getZ(), victim.getBbWidth() * SHARE_OF_THE_BODY);
            if (hit != Crosshair.Hit.NONE) {
                double damage = hit == Crosshair.Hit.CROSSING ? ability.damage() * Crosshair.CROSSING_FACTOR : ability.damage();
                struck |= AbilityStrikes.hurt(level, mob, victim, level.damageSources().mobAttack(mob), ability, damage);
            }
        }
        end(level);
    }

    @Override
    void sustain(ServerLevel level, int tick) {
        if (tick == ability.active() - 1 && !struck) {
            boss.stagger(ability.specials().stun());
        }
    }

    private Vec3 floor(Crosshair.Point point) {
        return new Vec3(point.x(), boss.floorHeight(), point.z());
    }

    private void drop(ServerLevel level, Lane lane) {
        for (double along = 0; along <= lane.length(); along += BETWEEN_SPARKS) {
            double x = lane.x() + lane.towardsX() * along;
            double z = lane.z() + lane.towardsZ() * along;
            level.sendParticles(ParticleTypes.CRIT, x, boss.floorHeight() + 1.2, z, 6, 0.3, 0.8, 0.3, 0.05);
        }
    }
}
