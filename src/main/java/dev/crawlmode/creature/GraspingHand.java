package dev.crawlmode.creature;

import dev.crawlmode.engine.homing.Homing;
import dev.crawlmode.engine.space.Vector;
import java.util.List;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

final class GraspingHand {
    private static final Homing HOMING = new Homing(14, 80, 24);
    private static final double PULL_PER_BLOCK = 0.16;
    private static final double STRONGEST_PULL = 1.5;
    private static final double LIFT = 0.3;

    private GraspingHand() {}

    static void steer(AbilityMissile hand) {
        if (hand.getOwner() instanceof Mob owner && owner.getTarget() != null) {
            Vector way = HOMING.steer(vector(hand.position()), vector(hand.getDeltaMovement()),
                    List.of(vector(owner.getTarget().getBoundingBox().getCenter())));
            hand.setDeltaMovement(way.x(), way.y(), way.z());
            hand.needsSync = true;
        }
    }

    static void pull(LivingEntity owner, LivingEntity victim) {
        Vec3 way = owner.position().subtract(victim.position()).multiply(1, 0, 1);
        double strength = Math.min(STRONGEST_PULL, way.length() * PULL_PER_BLOCK);
        RuinActs.fling(victim, way.normalize().scale(strength).add(0, LIFT, 0));
    }

    private static Vector vector(Vec3 vec) {
        return new Vector(vec.x, vec.y, vec.z);
    }
}
