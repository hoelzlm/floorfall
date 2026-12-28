package dev.crawlmode.creature;

import dev.crawlmode.engine.boss.Lane;
import dev.crawlmode.engine.faction.Ability;
import dev.crawlmode.engine.garden.Turnover;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

final class HeapTurning extends Signature {
    private static final Component NOTICE = Component.translatable("crawlmode.boss.turnover");
    private static final double BETWEEN_CLODS = 1.75;

    private final List<GroundMark> heap = new ArrayList<>();
    private Turnover rules;
    private int dug;

    HeapTurning(BossDriver boss, Ability ability) {
        super(boss, ability);
    }

    @Override
    void windUp(ServerLevel level, int tick) {
        if (tick == 0) {
            Vec3 victim = aim();
            rules = Turnover.of(ability, boss.lair(), victim.x, victim.z);
            tell(level, NOTICE);
            announce(level, ability.windup());
        }
        if (tick % 9 == 0) {
            mob.playSound(SoundEvents.ROOTED_DIRT_BREAK, 2, 0.5F);
        }
    }

    private void announce(ServerLevel level, int ticks) {
        clear();
        heap.add(mark(GroundMark.lane(level, rules.square(rules.dug(dug)), boss.floorHeight(), ticks)));
        heap.add(mark(GroundMark.tilth(level, rules.square(rules.behind(dug)), boss.floorHeight(), ticks)));
    }

    private void clear() {
        heap.forEach(GroundMark::discard);
        heap.clear();
    }

    @Override
    void strike(ServerLevel level) {
        dig(level);
    }

    @Override
    void sustain(ServerLevel level, int tick) {
        if (dug < rules.digs() && tick == dug * rules.beat()) {
            dig(level);
        }
    }

    private void dig(ServerLevel level) {
        throwEarth(level, rules.square(rules.dug(dug)));
        for (LivingEntity victim : foes(level)) {
            if (rules.digs(dug, victim.getX(), victim.getZ())) {
                hurt(level, victim);
            }
        }
        dug++;
        if (dug < rules.digs()) {
            announce(level, rules.beat());
        } else {
            clear();
        }
    }

    private void throwEarth(ServerLevel level, Lane square) {
        BlockParticleOption earth = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.PODZOL.defaultBlockState());
        for (double across = -square.halfWidth() + BETWEEN_CLODS / 2; across < square.halfWidth(); across += BETWEEN_CLODS) {
            for (double along = BETWEEN_CLODS / 2; along < square.length(); along += BETWEEN_CLODS) {
                Vec3 at = new Vec3(square.x() + across, boss.floorHeight() + 0.4, square.z() + along);
                level.sendParticles(earth, at.x, at.y, at.z, 10, 0.4, 0.3, 0.4, 0.3);
                burst(level, at, 2, 0.5);
            }
        }
        mob.playSound(SoundEvents.GENERIC_EXPLODE.value(), 1.2F, 0.5F);
    }
}
