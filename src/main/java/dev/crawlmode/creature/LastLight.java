package dev.crawlmode.creature;

import dev.crawlmode.engine.boss.Scattered;
import dev.crawlmode.engine.faction.Ability;
import dev.crawlmode.engine.floorgen.StandingRoom;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

final class LastLight extends Signature {
    private static final double APART = 5;
    private static final int TOLLS_EVERY = 30;

    private List<Vec3> lamps = List.of();

    LastLight(BossDriver boss, Ability ability) {
        super(boss, ability);
    }

    @Override
    void windUp(ServerLevel level, int tick) {
        if (tick == 0) {
            lamps = Scattered.over(boss.openSpots(level), ability.specials().count(), APART, mob.getRandom()::nextInt).stream().map(this::on).toList();
            lamps.forEach(lamp -> mark(GroundMark.circle(level, GroundMark.Form.REFUGE, lamp, ability.radius(), ability.windup())));
            foes(level).forEach(foe -> foe.addEffect(new MobEffectInstance(MobEffects.DARKNESS, ability.windup() + 20, 0, false, false), mob));
        }
        if (tick % TOLLS_EVERY == 0) {
            mob.playSound(SoundEvents.BELL_BLOCK, 2, 0.5F);
        }
        for (Vec3 lamp : lamps) {
            level.sendParticles(ParticleTypes.SMALL_FLAME, lamp.x, lamp.y + 1.2, lamp.z, 2, 0.5, 0.8, 0.5, 0.01);
        }
        burst(level, mob.getEyePosition().add(0, 0.8, 0), 3, 0.5);
    }

    @Override
    void strike(ServerLevel level) {
        for (LivingEntity victim : foes(level)) {
            if (lamps.stream().noneMatch(lamp -> isWithin(victim, lamp, ability.radius()))) {
                hurt(level, victim);
            }
            victim.removeEffect(MobEffects.DARKNESS);
        }
        for (StandingRoom.Spot spot : boss.openSpots(level)) {
            if (lamps.stream().noneMatch(lamp -> lamp.distanceTo(on(spot)) <= ability.radius())) {
                burst(level, on(spot).add(0, 0.6, 0), 3, 0.4);
            }
        }
        mob.playSound(SoundEvents.WARDEN_SONIC_BOOM, 2, 0.6F);
    }

    @Override
    boolean turnsWithItsTarget() {
        return true;
    }
}
