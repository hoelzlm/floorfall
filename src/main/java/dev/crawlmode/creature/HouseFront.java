package dev.crawlmode.creature;

import dev.crawlmode.engine.backlot.Facade;
import dev.crawlmode.engine.faction.Ability;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

final class HouseFront extends Signature {
    private static final double REACHES_UP = 3;
    private static final int SPLINTERS = 90;

    private Facade facade;
    private int fallen;

    HouseFront(BossDriver boss, Ability ability) {
        super(boss, ability);
    }

    private int gap() {
        return ability.active() / ability.specials().count();
    }

    @Override
    void windUp(ServerLevel level, int tick) {
        if (tick == 0) {
            raise(level, ability.windup());
        }
    }

    private void raise(ServerLevel level, int ticks) {
        Vec3 at = aim();
        facade = Facade.over(boss.lair(), at.x, at.z, (x, up, z) -> {
            BlockPos cell = new BlockPos(x, Mth.floor(boss.floorHeight()) + up, z);
            return !level.getBlockState(cell).getCollisionShape(level, cell).isEmpty();
        });
        mark(GroundMark.lane(level, facade.falls(), boss.floorHeight(), ticks));
        mark(GroundMark.facade(level, facade.falls(), boss.floorHeight(), ticks));
        for (Facade.Opening opening : facade.openings()) {
            mark(GroundMark.circle(level, GroundMark.Form.REFUGE, new Vec3(opening.x(), boss.floorHeight() + 0.02, opening.z()), Facade.OPENING, ticks));
        }
        mob.playSound(SoundEvents.WOODEN_DOOR_OPEN, 2, 0.5F);
    }

    @Override
    void strike(ServerLevel level) {
        for (LivingEntity victim : foes(level)) {
            if (facade.strikes(victim.getX(), victim.getZ()) && victim.getY() < boss.floorHeight() + REACHES_UP) {
                hurt(level, victim);
            }
        }
        Vec3 middle = new Vec3(facade.falls().x() + facade.falls().towardsX() * Facade.HEIGHT / 2, boss.floorHeight() + 0.3,
                facade.falls().z() + facade.falls().towardsZ() * Facade.HEIGHT / 2);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SPRUCE_PLANKS.defaultBlockState()),
                middle.x, middle.y, middle.z, SPLINTERS, 3.5, 0.2, 3.5, 0.1);
        burst(level, middle, 40, 3);
        mob.playSound(SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR, 2, 0.5F);
        fallen++;
        if (facade.strikes(mob.getX(), mob.getZ())) {
            boss.stagger(ability.specials().stun());
        } else if (fallen < ability.specials().count()) {
            raise(level, gap());
        }
    }

    @Override
    void sustain(ServerLevel level, int tick) {
        if (tick % gap() == 0 && fallen < ability.specials().count()) {
            strike(level);
        }
    }

    @Override
    boolean turnsWithItsTarget() {
        return true;
    }
}
