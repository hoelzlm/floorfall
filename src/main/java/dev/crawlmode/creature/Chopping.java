package dev.crawlmode.creature;

import dev.crawlmode.engine.boss.Lair;
import dev.crawlmode.engine.boss.Lane;
import dev.crawlmode.engine.cold.ChoppingBoard;
import dev.crawlmode.engine.faction.Ability;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

final class Chopping extends Signature {
    private static final double LIFT = 0.35;

    private ChoppingBoard board;

    Chopping(BossDriver boss, Ability ability) {
        super(boss, ability);
    }

    private Lair lair() {
        return Territory.lairOf(mob).orElseThrow();
    }

    @Override
    void windUp(ServerLevel level, int tick) {
        if (tick == 0) {
            int beats = ability.specials().count();
            board = ChoppingBoard.of(beats, (ability.active() - 2) / (beats - 1), mob.getRandom()::nextInt);
            announce(level, 0, ability.windup());
        }
    }

    private void announce(ServerLevel level, int beat, int ticks) {
        board.marked(beat, lair()).forEach(tile -> mark(GroundMark.lane(level, tile, boss.floorHeight(), ticks)));
        mob.playSound(SoundEvents.NOTE_BLOCK_BASEDRUM.value(), 3, 0.8F);
    }

    @Override
    void strike(ServerLevel level) {
        chop(level, 0);
    }

    @Override
    void sustain(ServerLevel level, int tick) {
        for (int beat = 1; beat < board.beats().size(); beat++) {
            if (tick == board.fallsAt(beat)) {
                chop(level, beat);
            }
        }
    }

    private void chop(ServerLevel level, int beat) {
        List<Lane> tiles = board.marked(beat, lair());
        for (LivingEntity victim : foes(level)) {
            if (tiles.stream().anyMatch(tile -> tile.covers(victim.getX(), victim.getZ(), 0)) && mob.hasLineOfSight(victim) && hurt(level, victim)) {
                RuinActs.fling(victim, new Vec3(0, LIFT, 0));
            }
        }
        for (Lane tile : tiles) {
            level.sendParticles(ParticleTypes.CRIT, tile.x(), boss.floorHeight() + 0.3, tile.z() + tile.length() / 2, 10, 1, 0.2, 1, 0.2);
        }
        mob.playSound(SoundEvents.ANVIL_LAND, 1.6F, 0.5F + 0.05F * beat);
        if (beat + 1 < board.beats().size()) {
            announce(level, beat + 1, board.every());
        } else {
            boss.stagger(ability.specials().stun());
        }
    }
}
