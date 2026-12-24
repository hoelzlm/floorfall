package dev.crawlmode.combat;

import dev.crawlmode.engine.arms.Aim;
import dev.crawlmode.engine.arms.Casualty;
import dev.crawlmode.engine.arms.Shove;
import dev.crawlmode.engine.arms.Sight;
import dev.crawlmode.engine.space.Vector;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class Targets {
    private Targets() {}

    public static Casualty casualty(Entity victim, Entity thrower) {
        if (victim == thrower) {
            return Casualty.THROWER;
        }
        if (victim instanceof Player) {
            return Casualty.CRAWLER;
        }
        return Monsters.isMonster(victim) ? Casualty.MONSTER : Casualty.BYSTANDER;
    }

    public static List<LivingEntity> monstersAround(ServerLevel level, Vec3 centre, double radius) {
        return level.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(centre, 2 * radius, 2 * radius, 2 * radius),
                entity -> entity.isAlive() && Monsters.isMonster(entity) && distance(entity, centre) <= radius);
    }

    public static List<LivingEntity> monstersSeen(LivingEntity viewer, ServerLevel level, double reach) {
        return monstersAround(level, viewer.getBoundingBox().getCenter(), reach).stream().filter(viewer::hasLineOfSight).toList();
    }

    public static double distance(Entity entity, Vec3 from) {
        return Math.sqrt(entity.getBoundingBox().distanceToSqr(from));
    }

    private static Vector point(Vec3 vec) {
        return new Vector(vec.x, vec.y, vec.z);
    }

    public static Vec3 middle(Entity entity) {
        return entity.getBoundingBox().getCenter();
    }

    public static Vector centre(Entity entity) {
        return point(middle(entity));
    }

    public static List<LivingEntity> monstersInTheOpen(ServerLevel level, Vec3 centre, double radius) {
        return monstersAround(level, centre, radius).stream().filter(monster -> isOpen(level, centre, monster)).toList();
    }

    public static boolean isOpen(ServerLevel level, Vec3 from, Entity target) {
        return isOpen(level, from, middle(target), target) || isOpen(level, from, target.getEyePosition(), target);
    }

    private static boolean isOpen(ServerLevel level, Vec3 from, Vec3 to, Entity target) {
        return clip(level, target, from, to).getType() == HitResult.Type.MISS;
    }

    public static Vec3 untilBlocked(Entity viewer, Vec3 from, Vec3 to) {
        return clip(viewer.level(), viewer, from, to).getLocation();
    }

    private static HitResult clip(Level level, Entity entity, Vec3 from, Vec3 to) {
        return level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, entity));
    }

    public static List<LivingEntity> monstersAhead(LivingEntity viewer, ServerLevel level, double reach) {
        Vector eye = point(viewer.getEyePosition());
        Vector look = point(viewer.getLookAngle());
        return monstersSeen(viewer, level, reach).stream()
                .filter(monster -> Aim.inCone(eye, look, centre(monster), reach)).toList();
    }

    public static Optional<LivingEntity> aimedAt(LivingEntity viewer, List<LivingEntity> seen, double reach, Sight sight) {
        Vec3 eye = viewer.getEyePosition();
        Vec3 end = eye.add(viewer.getLookAngle().scale(reach));
        Optional<LivingEntity> underTheCrosshair = seen.stream()
                .filter(monster -> crosses(monster.getBoundingBox().inflate(sight.slack()), eye, end))
                .min(Comparator.comparingDouble(monster -> distance(monster, eye)));
        if (underTheCrosshair.isPresent()) {
            return underTheCrosshair;
        }
        OptionalInt sighted = Aim.sighted(point(eye), point(viewer.getLookAngle()),
                seen.stream().map(Targets::centre).toList(), reach, sight.degrees());
        return sighted.isPresent() ? Optional.of(seen.get(sighted.getAsInt())) : Optional.empty();
    }

    public static List<LivingEntity> monstersAlong(ServerLevel level, LivingEntity mover, Vec3 path, double margin) {
        Vec3 from = mover.getBoundingBox().getCenter();
        return monstersBetween(level, from, untilBlocked(mover, from, from.add(path)), margin);
    }

    public static List<LivingEntity> monstersBetween(ServerLevel level, Vec3 from, Vec3 to, double margin) {
        return level.getEntitiesOfClass(LivingEntity.class, new AABB(from, to).inflate(margin + 1),
                entity -> entity.isAlive() && Monsters.isMonster(entity) && crosses(entity.getBoundingBox().inflate(margin), from, to));
    }

    private static boolean crosses(AABB box, Vec3 from, Vec3 to) {
        return box.contains(from) || box.clip(from, to).isPresent();
    }

    public static void push(LivingEntity entity, Vec3 velocity) {
        push(entity, velocity, 1);
    }

    public static void push(LivingEntity entity, Vec3 velocity, double hold) {
        double kept = hold * (1 - entity.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE));
        if (kept > 0) {
            entity.setDeltaMovement(entity.getDeltaMovement().add(velocity.scale(kept)));
            entity.needsSync = true;
        }
    }

    public static void push(LivingEntity entity, Vec3 away, Shove shove) {
        push(entity, away.horizontal().normalize().scale(shove.away()).add(0, shove.lift(), 0));
    }
}
