package dev.crawlmode.combat;

import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.phys.EntityHitResult;

public final class PointBlank {
    private PointBlank() {}

    public static Optional<EntityHitResult> hit(Projectile shot, Predicate<Entity> canHit) {
        double margin = ProjectileUtil.computeMargin(shot);
        return shot.level().getEntities(shot, shot.getBoundingBox().inflate(margin), canHit).stream()
                .filter(entity -> entity.getBoundingBox().inflate(margin).contains(shot.position()))
                .findFirst().map(entity -> new EntityHitResult(entity, shot.position()));
    }
}
