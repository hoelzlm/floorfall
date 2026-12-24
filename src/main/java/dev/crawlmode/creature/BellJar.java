package dev.crawlmode.creature;

import dev.crawlmode.engine.boss.SignatureRules;
import dev.crawlmode.engine.faction.Ability;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

final class BellJar extends Signature {
    private static final int HELD_UNDER_GLASS_TICKS = 24;

    private GroundMark warning;
    private Vec3 place = Vec3.ZERO;

    BellJar(BossDriver boss, Ability ability) {
        super(boss, ability);
    }

    @Override
    void windUp(ServerLevel level, int tick) {
        if (tick == 0) {
            warning = mark(GroundMark.circle(level, GroundMark.Form.CIRCLE, boss.onFloor(aim()), ability.radius(), ability.windup()));
        }
        int locks = SignatureRules.impaleLocksAt(ability);
        if (tick <= locks) {
            place = boss.onFloor(aim());
            warning.setPos(place);
        }
        if (tick == locks) {
            mob.playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 2, 0.5F);
            int falls = ability.windup() - locks;
            GroundMark.jar(level, place, ability.radius(), falls, falls + HELD_UNDER_GLASS_TICKS);
        }
    }

    @Override
    void strike(ServerLevel level) {
        for (LivingEntity victim : foes(level)) {
            if (isWithin(victim, place, ability.radius()) && hurt(level, victim)) {
                AbilityStrikes.daze(victim, HELD_UNDER_GLASS_TICKS);
            }
        }
        BlockParticleOption shards = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.GLASS.defaultBlockState());
        level.sendParticles(shards, place.x, place.y + 0.3, place.z, 60, ability.radius() / 2, 0.3, ability.radius() / 2, 0.2);
        mob.playSound(SoundEvents.GLASS_BREAK, 2, 0.6F);
        if (mob.position().subtract(place).horizontalDistance() <= ability.radius()) {
            boss.stagger(ability.specials().stun());
        }
    }

    @Override
    boolean turnsWithItsTarget() {
        return true;
    }
}
