package dev.crawlmode.magic;

import dev.crawlmode.engine.boss.Bosses;
import dev.crawlmode.engine.faction.Factions;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

final class SpellTargets {
    static final ResourceKey<DamageType> SPELL_DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE, Magic.id("spell"));
    private static final double AIM_CONE_COSINE = Math.cos(Math.toRadians(20));

    private SpellTargets() {}

    static boolean isMonster(Entity entity) {
        boolean owned = entity instanceof OwnableEntity ownable && ownable.getOwnerReference() != null;
        return entity instanceof LivingEntity && !(entity instanceof Player) && !owned
                && (entity instanceof Enemy || entity.entityTags().contains(Factions.MOB_TAG));
    }

    static boolean isBoss(Entity entity) {
        return entity.entityTags().stream().anyMatch(tag -> tag.startsWith(Bosses.TAG_PREFIX));
    }

    static Vec3 middle(Entity entity) {
        return entity.getBoundingBox().getCenter();
    }

    static List<LivingEntity> monstersAround(ServerLevel level, Vec3 centre, double radius) {
        return level.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(centre, 2 * radius, 2 * radius, 2 * radius),
                entity -> entity.isAlive() && isMonster(entity)
                        && entity.getBoundingBox().distanceToSqr(centre) <= radius * radius);
    }

    static List<LivingEntity> monstersInTheOpen(ServerLevel level, Vec3 centre, double radius) {
        return monstersAround(level, centre, radius).stream().filter(monster -> isOpen(level, centre, monster)).toList();
    }

    static boolean isOpen(ServerLevel level, Vec3 from, Entity target) {
        return isOpen(level, from, middle(target), target) || isOpen(level, from, target.getEyePosition(), target);
    }

    private static boolean isOpen(ServerLevel level, Vec3 from, Vec3 to, Entity target) {
        return level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, target)).getType()
                == HitResult.Type.MISS;
    }

    static Vec3 untilBlocked(Entity viewer, Vec3 from, Vec3 to) {
        return viewer.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, viewer))
                .getLocation();
    }

    static Optional<LivingEntity> aimedAt(LivingEntity viewer, ServerLevel level, double range) {
        Vec3 eye = viewer.getEyePosition();
        Vec3 look = viewer.getLookAngle();
        List<LivingEntity> seen = monstersInTheOpen(level, eye, range);
        return seen.stream()
                .filter(monster -> monster.getBoundingBox().inflate(0.3).clip(eye, eye.add(look.scale(range))).isPresent())
                .min(Comparator.comparingDouble(monster -> monster.distanceToSqr(viewer)))
                .or(() -> seen.stream()
                        .filter(monster -> cosine(eye, look, monster) >= AIM_CONE_COSINE)
                        .max(Comparator.comparingDouble(monster -> cosine(eye, look, monster))));
    }

    private static double cosine(Vec3 eye, Vec3 look, Entity target) {
        return middle(target).subtract(eye).normalize().dot(look);
    }

    static void hurt(ServerLevel level, Entity direct, LivingEntity caster, LivingEntity victim, double amount) {
        victim.hurtServer(level, level.damageSources().source(SPELL_DAMAGE, direct, caster), (float) amount);
    }

    static void push(LivingEntity victim, Vec3 change, double hold) {
        double kept = hold * (1 - victim.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE));
        if (kept > 0) {
            victim.setDeltaMovement(victim.getDeltaMovement().add(change.scale(kept)));
            victim.needsSync = true;
        }
    }
}
