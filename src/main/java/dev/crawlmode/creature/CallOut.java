package dev.crawlmode.creature;

import dev.crawlmode.engine.boss.Scattered;
import dev.crawlmode.engine.faction.Ability;
import dev.crawlmode.engine.floorgen.StandingRoom;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

final class CallOut extends Signature {
    private static final double APART = 3;
    private static final double MARK_RADIUS = 0.9;
    private static final int STIRS_EVERY = 3;

    private final double within;
    private List<StandingRoom.Spot> places = List.of();

    CallOut(BossDriver boss, Ability ability, double within) {
        super(boss, ability);
        this.within = within;
    }

    @Override
    void windUp(ServerLevel level, int tick) {
        if (tick == 0) {
            List<StandingRoom.Spot> near = boss.openSpots(level).stream().filter(spot -> {
                double away = on(spot).subtract(mob.position()).horizontalDistance();
                return away <= within && away > mob.getBbWidth();
            }).toList();
            places = Scattered.over(near, ability.specials().count(), APART, mob.getRandom()::nextInt);
            places.forEach(place -> mark(GroundMark.circle(level, GroundMark.Form.CIRCLE, on(place), MARK_RADIUS, ability.windup())));
        }
        if (tick % STIRS_EVERY == 0) {
            places.forEach(place -> burst(level, on(place).add(0, 0.2, 0), 3, 0.4));
        }
    }

    @Override
    void strike(ServerLevel level) {
        for (StandingRoom.Spot place : places) {
            Vec3 at = on(place);
            boss.callHelper(level, ability.specials().into(), at);
            burst(level, at.add(0, 0.5, 0), 24, 0.5);
        }
    }

    @Override
    boolean turnsWithItsTarget() {
        return true;
    }
}
