package dev.crawlmode.creature;

import dev.crawlmode.engine.boss.Lane;
import dev.crawlmode.engine.faction.Ability;
import dev.crawlmode.engine.village.Reaping;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;

final class Harvest extends Signature {
    private static final Component NOTICE = Component.translatable("crawlmode.boss.reaping");
    private static final double BETWEEN_SWEEPS = 1.4;

    private final List<GroundMark> rows = new ArrayList<>();
    private Reaping rules;

    Harvest(BossDriver boss, Ability ability) {
        super(boss, ability);
    }

    @Override
    void windUp(ServerLevel level, int tick) {
        if (tick == 0) {
            rules = Reaping.of(ability, boss.lair(), mob.getRandom().nextBoolean());
            tell(level, NOTICE);
            announce(level, 0, ability.windup());
        }
    }

    private void announce(ServerLevel level, int cut, int ticks) {
        rows.forEach(GroundMark::discard);
        rows.clear();
        for (Lane row : rules.lanes(cut)) {
            rows.add(mark(GroundMark.lane(level, row, boss.floorHeight(), ticks)));
        }
        for (Lane row : rules.lanes(Reaping.CUTS - 1 - cut)) {
            rows.add(mark(GroundMark.stubble(level, row, boss.floorHeight(), ticks)));
        }
    }

    @Override
    void strike(ServerLevel level) {
        cut(level, 0);
        announce(level, 1, rules.second());
    }

    @Override
    void sustain(ServerLevel level, int tick) {
        if (tick == rules.second()) {
            cut(level, 1);
            rows.forEach(GroundMark::discard);
        }
    }

    private void cut(ServerLevel level, int cut) {
        for (Lane row : rules.lanes(cut)) {
            for (double along = 0.7; along < row.length(); along += BETWEEN_SWEEPS) {
                double x = row.x() + row.towardsX() * along;
                double z = row.z() + row.towardsZ() * along;
                level.sendParticles(ParticleTypes.SWEEP_ATTACK, x, boss.floorHeight() + 0.6, z, 1, 0.2, 0.1, 0.2, 0);
                burst(level, boss.onFloor(mob.position()).add(x - mob.getX(), 0.3, z - mob.getZ()), 3, 0.5);
            }
        }
        mob.playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 2, 0.6F);
        for (LivingEntity victim : foes(level)) {
            if (rules.cuts(cut, victim.getX(), victim.getZ())) {
                hurt(level, victim);
            }
        }
    }
}
