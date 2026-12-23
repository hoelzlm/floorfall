package dev.crawlmode.arms;

import dev.crawlmode.engine.arms.Aim;
import dev.crawlmode.engine.arms.Casualty;
import dev.crawlmode.engine.arms.Point;
import dev.crawlmode.engine.faction.Factions;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

final class Targets {
    private Targets() {}

    static boolean isMonster(Entity entity) {
        return entity instanceof LivingEntity && !(entity instanceof Player)
                && (entity instanceof Enemy || entity.entityTags().contains(Factions.MOB_TAG));
    }

    static Casualty casualty(Entity victim, Entity thrower) {
        if (victim == thrower) {
            return Casualty.THROWER;
        }
        if (victim instanceof Player) {
            return Casualty.CRAWLER;
        }
        return isMonster(victim) ? Casualty.MONSTER : Casualty.BYSTANDER;
    }

    static List<LivingEntity> monstersAround(ServerLevel level, Vec3 centre, double radius) {
        return level.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(centre, 2 * radius, 2 * radius, 2 * radius),
                entity -> entity.isAlive() && isMonster(entity) && distance(entity, centre) <= radius);
    }

    static List<LivingEntity> monstersSeen(LivingEntity viewer, ServerLevel level, double reach) {
        return monstersAround(level, viewer.getBoundingBox().getCenter(), reach).stream().filter(viewer::hasLineOfSight).toList();
    }

    static double distance(Entity entity, Vec3 from) {
        return Math.sqrt(entity.getBoundingBox().distanceToSqr(from));
    }

    static Point point(Vec3 vec) {
        return new Point(vec.x, vec.y, vec.z);
    }

    static Point middle(Entity entity) {
        return point(entity.getBoundingBox().getCenter());
    }

    static List<LivingEntity> monstersAhead(LivingEntity viewer, ServerLevel level, double reach) {
        Point eye = point(viewer.getEyePosition());
        Point look = point(viewer.getLookAngle());
        return monstersSeen(viewer, level, reach).stream()
                .filter(monster -> Aim.inCone(eye, look, middle(monster), reach)).toList();
    }

    static Optional<LivingEntity> aimedAt(LivingEntity viewer, ServerLevel level, double reach) {
        List<LivingEntity> seen = monstersSeen(viewer, level, reach);
        Vec3 eye = viewer.getEyePosition();
        Vec3 end = eye.add(viewer.getLookAngle().scale(reach));
        Optional<LivingEntity> underTheCrosshair = seen.stream()
                .filter(monster -> crosses(monster.getBoundingBox(), eye, end))
                .min(Comparator.comparingDouble(monster -> distance(monster, eye)));
        if (underTheCrosshair.isPresent()) {
            return underTheCrosshair;
        }
        OptionalInt sighted = Aim.sighted(point(eye), point(viewer.getLookAngle()),
                seen.stream().map(Targets::middle).toList(), reach);
        return sighted.isPresent() ? Optional.of(seen.get(sighted.getAsInt())) : Optional.empty();
    }

    static List<LivingEntity> monstersAlong(ServerLevel level, LivingEntity mover, Vec3 path, double margin) {
        Vec3 from = mover.getBoundingBox().getCenter();
        HitResult wall = level.clip(new ClipContext(from, from.add(path), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mover));
        Vec3 to = wall.getLocation();
        return level.getEntitiesOfClass(LivingEntity.class, new AABB(from, to).inflate(margin + 1),
                entity -> entity.isAlive() && isMonster(entity) && crosses(entity.getBoundingBox().inflate(margin), from, to));
    }

    private static boolean crosses(AABB box, Vec3 from, Vec3 to) {
        return box.contains(from) || box.clip(from, to).isPresent();
    }

    static void push(LivingEntity entity, Vec3 velocity) {
        double kept = 1 - entity.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
        if (kept > 0) {
            entity.setDeltaMovement(entity.getDeltaMovement().add(velocity.scale(kept)));
            entity.needsSync = true;
        }
    }
}
