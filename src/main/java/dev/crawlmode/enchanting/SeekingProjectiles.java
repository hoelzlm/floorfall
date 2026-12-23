package dev.crawlmode.enchanting;

import dev.crawlmode.engine.faction.Factions;
import dev.crawlmode.engine.homing.Heading;
import dev.crawlmode.engine.homing.Homing;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

final class SeekingProjectiles {
    private SeekingProjectiles() {}

    static void steer(EntityTickEvent.Pre event) {
        if (event.getEntity() instanceof Projectile projectile && projectile.level() instanceof ServerLevel level) {
            projectile.getExistingData(Enchanting.HOMING).ifPresent(homing -> steer(level, projectile, homing));
        }
    }

    static void stop(ProjectileImpactEvent event) {
        if (!event.isCanceled()) {
            event.getProjectile().removeData(Enchanting.HOMING);
        }
    }

    private static void steer(ServerLevel level, Projectile projectile, Homing homing) {
        List<Heading> prey = level.getEntitiesOfClass(LivingEntity.class, projectile.getBoundingBox().inflate(homing.reach()),
                entity -> isPrey(entity, projectile.getOwner()) && inTheOpen(level, projectile, entity)).stream()
                .map(entity -> heading(entity.getBoundingBox().getCenter())).toList();
        Heading before = heading(projectile.getDeltaMovement());
        Heading after = homing.steer(heading(projectile.position()), before, prey);
        if (!after.equals(before)) {
            projectile.setDeltaMovement(after.x(), after.y(), after.z());
            projectile.needsSync = true;
        }
    }

    private static boolean isPrey(LivingEntity entity, Entity shooter) {
        boolean monster = entity instanceof Enemy || entity.entityTags().contains(Factions.MOB_TAG);
        boolean pet = entity instanceof OwnableEntity ownable && ownable.getOwnerReference() != null;
        return monster && !pet && entity != shooter && entity.isAlive() && entity.canBeHitByProjectile()
                && (shooter == null || !shooter.isAlliedTo(entity));
    }

    private static boolean inTheOpen(ServerLevel level, Projectile projectile, LivingEntity entity) {
        return level.clip(new ClipContext(projectile.position(), entity.getBoundingBox().getCenter(),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, projectile)).getType() == HitResult.Type.MISS;
    }

    private static Heading heading(Vec3 vec) {
        return new Heading(vec.x, vec.y, vec.z);
    }
}
