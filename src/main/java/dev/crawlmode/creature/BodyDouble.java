package dev.crawlmode.creature;

import dev.crawlmode.engine.backlot.Limelight;
import dev.crawlmode.engine.backlot.StandIn;
import dev.crawlmode.engine.faction.Ability;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

final class BodyDouble extends Signature {
    private static final double STEP = 0.45;
    private static final int TICKS_EVERY = 10;

    private Mob dummy;
    private GroundMark ring;

    BodyDouble(BossDriver boss, Ability ability) {
        super(boss, ability);
    }

    private Vec3 opposite() {
        Vec3 at = aim();
        return new Vec3(StandIn.x(boss.lair(), at.x), boss.floorHeight(), StandIn.z(boss.lair(), at.z));
    }

    @Override
    void windUp(ServerLevel level, int tick) {
        if (tick == 0) {
            ring = mark(GroundMark.circle(level, GroundMark.Form.CIRCLE, opposite(), ability.radius(), ability.windup() + ability.active()));
            tell(level, Component.translatable(BacklotActs.NOTICE + "stand_in").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        }
        ring.setPos(opposite());
        burst(level, ring.position().add(0, 1, 0), 3, 0.4);
    }

    @Override
    void strike(ServerLevel level) {
        boss.callDecoy(level, ability.specials().into(), ring.position()).ifPresent(called -> {
            called.setPermanentlyInvulnerable(true);
            called.setNoAi(true);
            dummy = called;
        });
        mob.playSound(SoundEvents.ILLUSIONER_MIRROR_MOVE, 2, 0.7F);
    }

    @Override
    void sustain(ServerLevel level, int tick) {
        Vec3 path = opposite().subtract(ring.position());
        ring.setPos(ring.position().add(path.scale(Limelight.step(path.length(), STEP))));
        if (dummy != null) {
            BossDriver.turn(dummy, ring.position().add(path));
            dummy.setPos(ring.position());
        }
        int left = ability.active() - tick;
        if (left % (left < 2 * TICKS_EVERY ? TICKS_EVERY / 2 : TICKS_EVERY) == 0) {
            level.playSound(null, ring, SoundEvents.NOTE_BLOCK_HAT.value(), mob.getSoundSource(), 2, 2 - (float) left / ability.active());
        }
        if (left == 1) {
            goOff(level);
        }
    }

    private void goOff(ServerLevel level) {
        Vec3 at = ring.position();
        for (LivingEntity victim : foes(level)) {
            if (isWithin(victim, at, ability.radius())) {
                hurt(level, victim);
            }
        }
        level.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y + 1, at.z, 4, 0.8, 0.4, 0.8, 0);
        burst(level, at.add(0, 1, 0), 60, ability.radius() / 2);
        level.playSound(null, ring, SoundEvents.GENERIC_EXPLODE.value(), mob.getSoundSource(), 2, 0.8F);
        if (mob.position().subtract(at).horizontalDistance() <= ability.radius() + mob.getBbWidth() / 2) {
            boss.stagger(ability.specials().stun());
        }
    }

    @Override
    void end(ServerLevel level) {
        super.end(level);
        if (dummy != null) {
            dummy.discard();
            dummy = null;
        }
    }

    @Override
    boolean turnsWithItsTarget() {
        return true;
    }
}
