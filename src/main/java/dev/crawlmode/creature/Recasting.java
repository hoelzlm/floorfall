package dev.crawlmode.creature;

import dev.crawlmode.engine.backlot.Recast;
import dev.crawlmode.engine.faction.Ability;
import dev.crawlmode.engine.floorgen.StandingRoom;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

final class Recasting extends Signature {
    private static final Component NOTICE = Component.translatable("crawlmode.boss.backlot_recast");
    private static final Component SWAPPED = Component.translatable("crawlmode.boss.backlot_recast_out");
    private static final double SHARE_OF_THE_BODY = 0.33;
    private static final double REFUGE_RADIUS = 0.8;
    private static final int TICKS_EVERY = 8;

    private Recast recast;
    private boolean struck;

    Recasting(BossDriver boss, Ability ability) {
        super(boss, ability);
    }

    @Override
    void windUp(ServerLevel level, int tick) {
        if (tick == 0) {
            recast = new Recast(boss.lair(), mob.getX(), mob.getZ(), ability.radius());
            int lasts = ability.windup() + ability.active();
            tell(level, NOTICE);
            mark(GroundMark.circle(level, GroundMark.Form.CIRCLE, oldPlace(), ability.radius(), lasts));
            Set<StandingRoom.Spot> open = new HashSet<>(boss.openSpots(level));
            recast.wayOut().stream().filter(spot -> open.contains(new StandingRoom.Spot((int) Math.floor(spot.x()), (int) Math.floor(spot.z()))))
                    .forEach(spot -> mark(GroundMark.circle(level, GroundMark.Form.REFUGE,
                            new Vec3(spot.x(), boss.floorHeight(), spot.z()), REFUGE_RADIUS, lasts)));
        }
        if (tick % TICKS_EVERY == 0) {
            level.playSound(null, mob.getX(), boss.floorHeight() + 1, mob.getZ(), SoundEvents.NOTE_BLOCK_HAT.value(),
                    mob.getSoundSource(), 2, 0.6F + (float) tick / ability.windup());
        }
        burst(level, aim().add(0, 1, 0), 2, 0.3);
    }

    private Vec3 oldPlace() {
        return new Vec3(recast.fromX(), boss.floorHeight(), recast.fromZ());
    }

    @Override
    void strike(ServerLevel level) {
        LivingEntity victim = mob.getTarget();
        if (victim == null || !foes(level).contains(victim)) {
            return;
        }
        Vec3 from = oldPlace();
        Vec3 to = landing(level, victim.position());
        puff(level, from);
        puff(level, to);
        victim.stopRiding();
        victim.teleportTo(from.x, from.y, from.z);
        mob.teleportTo(to.x, to.y, to.z);
        tell(level, SWAPPED);
        level.playSound(null, from.x, from.y, from.z, SoundEvents.ILLUSIONER_MIRROR_MOVE, mob.getSoundSource(), 3, 1);
    }

    private Vec3 landing(ServerLevel level, Vec3 wanted) {
        Vec3 there = boss.onFloor(wanted);
        if (fits(level, there)) {
            return there;
        }
        return boss.openSpots(level).stream().map(this::on).filter(at -> fits(level, at))
                .min(Comparator.comparingDouble(at -> at.distanceToSqr(there))).orElse(mob.position());
    }

    private boolean fits(ServerLevel level, Vec3 at) {
        return boss.lair().holds(at.x, at.z, mob.getBbWidth() / 2)
                && level.noCollision(mob, mob.getDimensions(mob.getPose()).makeBoundingBox(at));
    }

    private void puff(ServerLevel level, Vec3 at) {
        level.sendParticles(ParticleTypes.POOF, at.x, at.y + 1, at.z, 30, 0.5, 0.8, 0.5, 0.05);
    }

    @Override
    void sustain(ServerLevel level, int tick) {
        if (tick % TICKS_EVERY == 0) {
            burst(level, oldPlace().add(0, 0.5, 0), 20, ability.radius() / 2);
            level.playSound(null, recast.fromX(), boss.floorHeight() + 1, recast.fromZ(), SoundEvents.NOTE_BLOCK_PLING.value(),
                    mob.getSoundSource(), 2, 1 + (float) tick / ability.active());
        }
        if (tick == ability.active() - 1) {
            goOff(level);
        }
    }

    private void goOff(ServerLevel level) {
        for (LivingEntity victim : foes(level)) {
            if (recast.strikes(victim.getX(), victim.getZ(), victim.getBbWidth() * SHARE_OF_THE_BODY)) {
                struck |= hurt(level, victim);
            }
        }
        level.sendParticles(ParticleTypes.EXPLOSION, recast.fromX(), boss.floorHeight() + 1, recast.fromZ(), 8,
                ability.radius() / 2, 0.4, ability.radius() / 2, 0);
        level.playSound(null, recast.fromX(), boss.floorHeight() + 1, recast.fromZ(), SoundEvents.GENERIC_EXPLODE.value(),
                mob.getSoundSource(), 3, 0.8F);
        end(level);
        if (!struck) {
            boss.stagger(ability.specials().stun());
        }
    }
}
