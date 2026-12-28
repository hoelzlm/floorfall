package dev.crawlmode.creature;

import dev.crawlmode.engine.boss.Lane;
import dev.crawlmode.engine.faction.Ability;
import dev.crawlmode.engine.marble.PrivateView;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

final class FrameBeams extends Signature {
    private static final double PUSH = 0.6;
    private static final double SHARE_OF_THE_BODY = 0.33;
    private static final double BETWEEN_SPARKS = 0.6;

    private final List<GroundMark> lanes = new ArrayList<>();
    private PrivateView view;

    FrameBeams(BossDriver boss, Ability ability) {
        super(boss, ability);
    }

    @Override
    void windUp(ServerLevel level, int tick) {
        if (tick == 0) {
            Vec3 at = aim();
            view = PrivateView.of(ability, boss.lair(), at.x, at.z, mob.getRandom()::nextInt);
        }
        for (int frame = 0; frame < view.beams().size(); frame++) {
            if (view.shownAt(frame) == tick) {
                show(level, frame, tick);
            }
        }
    }

    private void show(ServerLevel level, int frame, int tick) {
        Lane beam = view.beams().get(frame);
        int until = view.firesAt(frame) - tick;
        lanes.add(mark(GroundMark.lane(level, beam, boss.floorHeight(), until)));
        mark(GroundMark.portrait(level, beam, boss.floorHeight(), frame + 1, until + 4));
        level.playSound(null, beam.x(), boss.floorHeight() + 1, beam.z(), SoundEvents.NOTE_BLOCK_CHIME.value(), mob.getSoundSource(),
                2, 0.6F + frame * 0.2F);
    }

    @Override
    void strike(ServerLevel level) {
        fire(level, view.windup());
    }

    @Override
    void sustain(ServerLevel level, int tick) {
        fire(level, view.windup() + tick);
    }

    private void fire(ServerLevel level, int now) {
        for (int frame = 0; frame < view.beams().size(); frame++) {
            if (view.firesAt(frame) == now) {
                lanes.get(frame).discard();
                beam(level, view.beams().get(frame));
            }
        }
    }

    private void beam(ServerLevel level, Lane beam) {
        for (double along = 0; along <= beam.length(); along += BETWEEN_SPARKS) {
            double x = beam.x() + beam.towardsX() * along;
            double z = beam.z() + beam.towardsZ() * along;
            level.sendParticles(ParticleTypes.END_ROD, x, boss.floorHeight() + 1, z, 4, beam.halfWidth() / 3, 0.5,
                    beam.halfWidth() / 3, 0.02);
        }
        level.playSound(null, beam.x(), boss.floorHeight() + 1, beam.z(), SoundEvents.BEACON_DEACTIVATE, mob.getSoundSource(), 2, 1.8F);
        for (LivingEntity victim : foes(level)) {
            if (beam.covers(victim.getX(), victim.getZ(), victim.getBbWidth() * SHARE_OF_THE_BODY)) {
                AbilityStrikes.push(level, mob, ability, victim, ability.damage(), PUSH);
            }
        }
    }
}
