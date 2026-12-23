package dev.crawlmode.creature;

import dev.crawlmode.engine.faction.Flight;
import java.util.EnumSet;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

final class CircleGoal extends Goal {
    private static final double FAR_SHARE = 1.8;
    private static final double TURN = Math.toRadians(50);
    private static final double[] ROOM_SHARES = {1, 0.7, 0.45};
    private static final int NEW_POINT_EVERY = 12;

    private final CrawlCreature creature;
    private final double radius;
    private final Flight flight;
    private double side = 1;
    private int nextPointIn;

    CircleGoal(CrawlCreature creature, double radius, Flight flight) {
        this.creature = creature;
        this.radius = radius;
        this.flight = flight;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        LivingEntity target = creature.getTarget();
        return target != null && target.isAlive() && !creature.isHelpless();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        side = creature.getRandom().nextBoolean() ? 1 : -1;
        nextPointIn = 0;
    }

    @Override
    public void stop() {
        creature.getNavigation().stop();
    }

    @Override
    public void tick() {
        LivingEntity target = creature.getTarget();
        if (target == null) {
            return;
        }
        creature.getLookControl().setLookAt(target, 30, 30);
        if (creature.act().isPresent() || --nextPointIn > 0) {
            return;
        }
        nextPointIn = NEW_POINT_EVERY;
        if (creature.distanceTo(target) > radius * FAR_SHARE || !creature.getSensing().hasLineOfSight(target)) {
            go(aboveGround(target.position()));
        } else {
            circle(target);
        }
    }

    private void circle(LivingEntity target) {
        for (double share : ROOM_SHARES) {
            for (int tries = 0; tries < 2; tries++) {
                double angle = Math.atan2(creature.getZ() - target.getZ(), creature.getX() - target.getX()) + side * TURN;
                double away = radius * share;
                Vec3 next = aboveGround(target.position().add(Math.cos(angle) * away, 0, Math.sin(angle) * away));
                if (isOpen(target, next) && go(next)) {
                    return;
                }
                side = -side;
            }
        }
    }

    private boolean isOpen(LivingEntity target, Vec3 point) {
        return creature.level().noCollision(creature, creature.getDimensions(creature.getPose()).makeBoundingBox(point))
                && creature.level().clip(new ClipContext(target.getEyePosition(), point.add(0, creature.getBbHeight() / 2, 0),
                        ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, creature)).getType() == HitResult.Type.MISS;
    }

    private Vec3 aboveGround(Vec3 point) {
        return flight.flies() ? new Vec3(point.x, FlyingCreature.altitude(creature, flight, point), point.z) : point;
    }

    private boolean go(Vec3 point) {
        return creature.getNavigation().moveTo(point.x, point.y, point.z, 1);
    }
}
