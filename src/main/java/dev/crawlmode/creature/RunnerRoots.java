package dev.crawlmode.creature;

import dev.crawlmode.engine.boss.Lane;
import dev.crawlmode.engine.faction.Ability;
import dev.crawlmode.engine.garden.Runners;
import java.util.List;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

final class RunnerRoots extends Signature {
    private static final double LENGTH = 16;
    private static final double LIFT = 0.55;
    private static final double STEP = 0.7;

    private List<Lane> wave = List.of();
    private int grown;

    RunnerRoots(BossDriver boss, Ability ability) {
        super(boss, ability);
    }

    @Override
    void windUp(ServerLevel level, int tick) {
        if (tick == 0) {
            announce(level, ability.windup());
        }
    }

    private void announce(ServerLevel level, int ticks) {
        wave = Runners.wave(grown, mob.getX(), mob.getZ(), LENGTH, ability.radius());
        wave.forEach(lane -> mark(GroundMark.lane(level, lane, boss.floorHeight(), ticks)));
        grown++;
    }

    @Override
    void strike(ServerLevel level) {
        for (LivingEntity victim : foes(level)) {
            boolean caught = wave.stream().anyMatch(lane -> lane.covers(victim.getX(), victim.getZ(), victim.getBbWidth() / 3));
            if (caught && mob.getSensing().hasLineOfSight(victim) && hurt(level, victim)) {
                RuinActs.fling(victim, new Vec3(0, LIFT, 0));
            }
        }
        BlockParticleOption roots = new BlockParticleOption(ParticleTypes.DUST_PILLAR, Blocks.MANGROVE_ROOTS.defaultBlockState());
        for (Lane lane : wave) {
            for (double along = mob.getBbWidth() / 2; along < LENGTH; along += STEP) {
                Vec3 at = new Vec3(lane.x() + lane.towardsX() * along, boss.floorHeight() + 0.4, lane.z() + lane.towardsZ() * along);
                if (boss.lairBox().contains(at)) {
                    level.sendParticles(roots, at.x, at.y, at.z, 12, ability.radius() / 3, 0.1, ability.radius() / 3, 0.05);
                }
            }
        }
        mob.playSound(SoundEvents.ROOTED_DIRT_BREAK, 2, 0.5F);
        mob.playSound(SoundEvents.EVOKER_FANGS_ATTACK, 2, 0.6F);
        if (grown < ability.specials().count()) {
            announce(level, Runners.WAVE_TICKS);
        }
    }

    @Override
    void sustain(ServerLevel level, int tick) {
        if (tick % Runners.WAVE_TICKS == 0 && tick / Runners.WAVE_TICKS < ability.specials().count()) {
            strike(level);
        }
    }
}
