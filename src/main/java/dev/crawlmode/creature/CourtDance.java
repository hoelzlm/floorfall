package dev.crawlmode.creature;

import dev.crawlmode.engine.faction.Ability;
import dev.crawlmode.engine.finale.Quadrille;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

final class CourtDance extends Signature {
    private static final double ON_THE_FLOOR = 1.6;
    private static final int COUNTS_EVERY = Quadrille.BEAT / 2;

    private final AABB hall;
    private final int first;
    private int danced;

    CourtDance(BossDriver boss, Ability ability) {
        super(boss, ability);
        this.hall = boss.lairBox();
        this.first = boss.mob().getRandom().nextInt(Quadrille.Figure.values().length);
    }

    @Override
    void windUp(ServerLevel level, int tick) {
        if (tick == 0) {
            show(level, ability.windup());
        }
        if (tick % COUNTS_EVERY == 0) {
            mob.playSound(SoundEvents.NOTE_BLOCK_HARP.value(), 2, 0.8F);
        }
    }

    private Quadrille.Figure figure() {
        return Quadrille.figure(first + danced);
    }

    private void show(ServerLevel level, int ticks) {
        mark(GroundMark.tiles(level, new Vec3(hall.minX, boss.floorHeight(), hall.minZ), hall.getXsize(), figure().ordinal(), ticks));
    }

    @Override
    void strike(ServerLevel level) {
        stamp(level);
    }

    @Override
    void sustain(ServerLevel level, int tick) {
        if (tick % COUNTS_EVERY == 0) {
            mob.playSound(SoundEvents.NOTE_BLOCK_HARP.value(), 2, 0.8F + 0.1F * danced);
        }
        if (danced < ability.specials().count() && Quadrille.isStruck(tick)) {
            stamp(level);
        }
    }

    private void stamp(ServerLevel level) {
        for (LivingEntity victim : foes(level)) {
            if (victim.getY() - boss.floorHeight() <= ON_THE_FLOOR
                    && figure().burns(Quadrille.tile(victim.getX(), hall.minX), Quadrille.tile(victim.getZ(), hall.minZ))) {
                hurt(level, victim);
            }
        }
        for (int x = 0; x * Quadrille.TILE < hall.getXsize(); x++) {
            for (int z = 0; z * Quadrille.TILE < hall.getZsize(); z++) {
                if (figure().burns(x, z)) {
                    Vec3 middle = new Vec3(hall.minX + (x + 0.5) * Quadrille.TILE, boss.floorHeight() + 0.3, hall.minZ + (z + 0.5) * Quadrille.TILE);
                    level.sendParticles(ParticleTypes.FLAME, middle.x, middle.y, middle.z, 10, 0.8, 0.2, 0.8, 0.05);
                    burst(level, middle.add(0, 0.6, 0), 4, 0.6);
                }
            }
        }
        mob.playSound(SoundEvents.FIRECHARGE_USE, 2, 0.7F);
        danced++;
        if (danced < ability.specials().count()) {
            show(level, Quadrille.BEAT);
        } else {
            boss.stagger(ability.specials().stun());
        }
    }
}
