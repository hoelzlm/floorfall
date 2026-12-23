package dev.crawlmode.creature;

import java.util.EnumSet;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.phys.Vec3;

final class HoldDistanceGoal extends Goal {
    private static final double TOO_CLOSE_SHARE = 0.5;
    private static final int STEP_BACK = 7;
    private static final int STEP_BACK_HEIGHT = 3;
    private static final double RETREAT_SPEED = 1.15;

    private final PathfinderMob mob;
    private final double distance;

    HoldDistanceGoal(PathfinderMob mob, double distance) {
        this.mob = mob;
        this.distance = distance;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        LivingEntity target = mob.getTarget();
        return target != null && target.isAlive();
    }

    @Override
    public void stop() {
        mob.getNavigation().stop();
    }

    @Override
    public void tick() {
        LivingEntity target = mob.getTarget();
        if (target == null) {
            return;
        }
        mob.getLookControl().setLookAt(target, 30.0F, 30.0F);
        double away = mob.distanceTo(target);
        if (away > distance || !mob.getSensing().hasLineOfSight(target)) {
            mob.getNavigation().moveTo(target, 1.0);
        } else if (away < distance * TOO_CLOSE_SHARE) {
            if (mob.getNavigation().isDone()) {
                Vec3 retreat = DefaultRandomPos.getPosAway(mob, STEP_BACK, STEP_BACK_HEIGHT, target.position());
                if (retreat != null) {
                    mob.getNavigation().moveTo(retreat.x, retreat.y, retreat.z, RETREAT_SPEED);
                }
            }
        } else {
            mob.getNavigation().stop();
        }
    }
}
