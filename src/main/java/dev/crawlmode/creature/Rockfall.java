package dev.crawlmode.creature;

import dev.crawlmode.engine.boss.Scattered;
import dev.crawlmode.engine.faction.Ability;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

final class Rockfall extends Signature {
    private static final int FALLS_FOR = 10;
    private static final double FALL_SPEED = 0.45;
    private static final double GAP = 1.3;

    private final List<Vec3> places = new ArrayList<>();

    Rockfall(BossDriver boss, Ability ability) {
        super(boss, ability);
    }

    @Override
    void windUp(ServerLevel level, int tick) {
        if (tick == 0) {
            foes(level).stream().filter(ServerPlayer.class::isInstance).limit(2).forEach(crawler -> places.add(boss.onFloor(crawler.position())));
            double apart = ability.radius() * 2 + GAP;
            for (var spot : Scattered.over(boss.openSpots(level), ability.specials().count(), apart, mob.getRandom()::nextInt)) {
                if (places.size() < ability.specials().count() && places.stream().allMatch(place -> place.distanceTo(on(spot)) >= apart)) {
                    places.add(on(spot));
                }
            }
            places.forEach(place -> mark(GroundMark.circle(level, GroundMark.Form.CIRCLE, place, ability.radius(), ability.windup())));
        }
        if (tick == ability.windup() - FALLS_FOR) {
            places.forEach(place -> AbilityMissile.launch(level, mob, ability, place.add(0, FALLS_FOR * FALL_SPEED, 0), new Vec3(0, -FALL_SPEED, 0)));
        }
        places.forEach(place -> burst(level, place.add(0, 4, 0), 1, 0.6));
    }

    @Override
    void strike(ServerLevel level) {
        for (LivingEntity victim : foes(level)) {
            if (places.stream().anyMatch(place -> isWithin(victim, place, ability.radius()))) {
                hurt(level, victim);
            }
        }
        for (Vec3 place : places) {
            burst(level, place.add(0, 0.3, 0), 30, ability.radius() / 2);
        }
        mob.playSound(SoundEvents.MACE_SMASH_GROUND_HEAVY, 2, 0.6F);
    }

    @Override
    boolean turnsWithItsTarget() {
        return true;
    }
}
