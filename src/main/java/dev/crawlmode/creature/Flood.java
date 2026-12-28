package dev.crawlmode.creature;

import dev.crawlmode.engine.boss.Lair;
import dev.crawlmode.engine.faction.Ability;
import dev.crawlmode.engine.village.HighWater;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiPredicate;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

final class Flood extends Signature {
    private static final Component NOTICE = Component.translatable("crawlmode.boss.high_water");

    private final List<GroundMark> water = new ArrayList<>();
    private Vec3 centre;
    private HighWater rules;

    Flood(BossDriver boss, Ability ability) {
        super(boss, ability);
    }

    @Override
    void windUp(ServerLevel level, int tick) {
        if (tick == 0) {
            centre = boss.onFloor(mob.position());
            rules = HighWater.of(ability, centre.x, centre.z);
            tell(level, NOTICE);
            announce(level, GroundMark.Form.REFUGE, GroundMark.Form.FLOOD, ability.windup());
        }
        if (tick % 10 == 0) {
            mob.playSound(SoundEvents.BUCKET_FILL, 1.5F, 0.6F);
        }
    }

    private void announce(ServerLevel level, GroundMark.Form inside, GroundMark.Form outside, int ticks) {
        water.forEach(GroundMark::discard);
        water.clear();
        Lair lair = boss.lair();
        Vec3 heart = new Vec3(lair.centreX(), boss.floorHeight(), lair.centreZ());
        water.add(mark(GroundMark.circle(level, inside, centre, rules.radius(), ticks)));
        water.add(mark(GroundMark.around(level, outside, heart, centre, rules.radius(), ticks)));
    }

    @Override
    void strike(ServerLevel level) {
        flood(level, rules::floodsFirst);
        announce(level, GroundMark.Form.CIRCLE, GroundMark.Form.SHALLOWS, rules.second());
    }

    @Override
    void sustain(ServerLevel level, int tick) {
        if (tick == rules.second()) {
            flood(level, rules::floodsSecond);
            water.forEach(GroundMark::discard);
        }
    }

    private void flood(ServerLevel level, BiPredicate<Double, Double> floods) {
        for (var spot : boss.openSpots(level)) {
            Vec3 at = on(spot);
            if (floods.test(at.x, at.z)) {
                level.sendParticles(ParticleTypes.SPLASH, at.x, at.y + 0.3, at.z, 8, 0.4, 0.2, 0.4, 0.1);
                level.sendParticles(ParticleTypes.FALLING_WATER, at.x, at.y + 1.4, at.z, 3, 0.4, 0.3, 0.4, 0);
            }
        }
        mob.playSound(SoundEvents.GENERIC_SPLASH, 2, 0.5F);
        for (LivingEntity victim : foes(level)) {
            if (floods.test(victim.getX(), victim.getZ())) {
                hurt(level, victim);
            }
        }
    }
}
