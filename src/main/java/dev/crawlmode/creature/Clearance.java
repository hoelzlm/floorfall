package dev.crawlmode.creature;

import dev.crawlmode.engine.boss.Lair;
import dev.crawlmode.engine.cold.Tilt;
import dev.crawlmode.engine.faction.Ability;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

final class Clearance extends Signature {
    private static final Component NOTICE = Component.translatable("crawlmode.boss.tilt");
    private static final int CREAKS_EVERY = 8;

    private GroundMark warning;
    private Tilt tilt;
    private boolean struck;

    Clearance(BossDriver boss, Ability ability) {
        super(boss, ability);
    }

    @Override
    void windUp(ServerLevel level, int tick) {
        if (tick == 0) {
            Lair lair = boss.lair();
            tilt = Tilt.of(ability, lair, Tilt.Edge.values()[mob.getRandom().nextInt(Tilt.Edge.values().length)]);
            tell(level, NOTICE);
            mark(GroundMark.brink(level, tilt.brink(), boss.floorHeight(), ability.windup() + ability.active()));
            warning = mark(slope(level, GroundMark.Form.SLOPE, ability.windup()));
        }
        creak(tick);
    }

    private GroundMark slope(ServerLevel level, GroundMark.Form form, int ticks) {
        Lair lair = tilt.lair();
        return GroundMark.slope(level, form, new Vec3(lair.centreX(), boss.floorHeight(), lair.centreZ()), tilt.width() / 2,
                tilt.yaw(), tilt.speed(), ticks);
    }

    private void creak(int tick) {
        if (tick % CREAKS_EVERY == 0) {
            mob.playSound(SoundEvents.CHEST_OPEN, 2, 0.5F);
            mob.playSound(SoundEvents.GLASS_HIT, 2, 0.5F);
        }
    }

    @Override
    void strike(ServerLevel level) {
        warning.discard();
        mark(slope(level, GroundMark.Form.SLIDE, ability.active()));
        sustain(level, 0);
    }

    @Override
    void sustain(ServerLevel level, int tick) {
        creak(tick);
        Lair lair = tilt.lair();
        level.sendParticles(ParticleTypes.SNOWFLAKE, lair.centreX(), boss.floorHeight() + 0.3, lair.centreZ(), 12,
                tilt.width() / 3, 0.1, tilt.width() / 3, 0);
        if (tilt.bites(tick)) {
            for (LivingEntity victim : foes(level)) {
                if (tilt.isOnTheBrink(victim.getX(), victim.getZ()) && hurt(level, victim)) {
                    struck = true;
                    burst(level, victim.position().add(0, 0.5, 0), 20, 0.4);
                }
            }
            mob.playSound(SoundEvents.ANVIL_LAND, 1, 1.4F);
        }
        if (tick == ability.active() - 1 && !struck) {
            boss.stagger(ability.specials().stun());
        }
    }
}
