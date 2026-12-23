package dev.crawlmode.creature;

import dev.crawlmode.engine.boss.Lane;
import dev.crawlmode.engine.faction.Ability;
import dev.crawlmode.engine.faction.AbilityKind;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

final class Warned extends Signature {
    private static final double CHARGE_CLEARANCE = 0.4;

    private GroundMark warning;

    Warned(BossDriver boss, Ability ability) {
        super(boss, ability);
    }

    @Override
    void windUp(ServerLevel level, int tick) {
        switch (ability.kind()) {
            case SLAM, WHIRL -> {
                if (tick == 0) {
                    double radius = ability.kind() == AbilityKind.SLAM ? ability.radius() + mob.getBbWidth() / 2 : ability.radius();
                    mark(GroundMark.circle(level, GroundMark.Form.CIRCLE, boss.onFloor(mob.position()), radius, ability.windup()));
                }
            }
            case LEAP -> {
                if (tick == 0) {
                    warning = mark(GroundMark.circle(level, GroundMark.Form.CIRCLE, boss.onFloor(aim()),
                            ability.radius() + mob.getBbWidth() / 2, ability.windup()));
                }
                warning.setPos(boss.onFloor(aim()));
            }
            case CHARGE -> {
                Vec3 at = aim();
                Lane lane = Lane.towards(mob.getX(), mob.getZ(), at.x, at.z, ability.speed() * ability.active(),
                        mob.getBbWidth() / 2 + CHARGE_CLEARANCE);
                if (tick == 0) {
                    warning = mark(GroundMark.lane(level, lane, boss.floorHeight(), ability.windup()));
                }
                warning.aim(lane, boss.floorHeight());
            }
            default -> {}
        }
    }

    @Override
    void strike(ServerLevel level) {}
}
