package dev.crawlmode.creature;

import java.util.EnumSet;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

final class GoHomeGoal extends Goal {
    private static final double SETS_OUT_BEYOND = 8;
    private static final double SETTLES_WITHIN = 2.5;

    private final CrawlCreature creature;

    GoHomeGoal(CrawlCreature creature) {
        this.creature = creature;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    private double away() {
        return creature.hasHome() && creature.getTarget() == null
                ? creature.position().distanceTo(Vec3.atBottomCenterOf(creature.getHomePosition())) : 0;
    }

    @Override
    public boolean canUse() {
        return away() > SETS_OUT_BEYOND;
    }

    @Override
    public boolean canContinueToUse() {
        return away() > SETTLES_WITHIN && !creature.getNavigation().isDone();
    }

    @Override
    public void start() {
        Vec3 home = Vec3.atBottomCenterOf(creature.getHomePosition());
        creature.getNavigation().moveTo(home.x, home.y, home.z, 1);
    }

    @Override
    public void stop() {
        creature.getNavigation().stop();
    }
}
