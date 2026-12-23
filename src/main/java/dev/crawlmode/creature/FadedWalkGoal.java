package dev.crawlmode.creature;

import java.util.EnumSet;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

final class FadedWalkGoal extends Goal {
    private static final double SPEED = 1.6;
    private static final double BEHIND = 2.5;
    private static final int THINK_EVERY = 6;
    private static final int RETREAT = 12;
    private static final int RETREAT_HEIGHT = 4;

    private final GhostCreature ghost;
    private final boolean retreats;
    private int elapsed;

    FadedWalkGoal(GhostCreature ghost, boolean retreats) {
        this.ghost = ghost;
        this.retreats = retreats;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        return ghost.isFaded() && ghost.getTarget() != null;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        elapsed = 0;
    }

    @Override
    public void stop() {
        ghost.getNavigation().stop();
    }

    @Override
    public void tick() {
        LivingEntity target = ghost.getTarget();
        if (target == null) {
            return;
        }
        ghost.getLookControl().setLookAt(target, 30, 30);
        if (retreats) {
            retreatFrom(target);
        } else if (elapsed % THINK_EVERY == 0) {
            circleBehind(target);
        }
        elapsed++;
    }

    private void retreatFrom(LivingEntity target) {
        if (ghost.getNavigation().isDone()) {
            Vec3 away = DefaultRandomPos.getPosAway(ghost, RETREAT, RETREAT_HEIGHT, target.position());
            if (away != null) {
                ghost.getNavigation().moveTo(away.x, away.y, away.z, SPEED);
            }
        }
    }

    private void circleBehind(LivingEntity target) {
        Vec3 behind = target.position().subtract(Vec3.directionFromRotation(0, target.getYHeadRot()).scale(BEHIND));
        Path path = ghost.getNavigation().createPath(behind.x, behind.y, behind.z, 0);
        if (path != null && path.canReach()) {
            ghost.getNavigation().moveTo(path, SPEED);
        } else {
            ghost.getNavigation().moveTo(target, SPEED);
        }
    }
}
