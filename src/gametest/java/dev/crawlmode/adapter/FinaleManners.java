package dev.crawlmode.adapter;

import dev.crawlmode.creature.CrawlCreature;
import dev.crawlmode.creature.CreatureTypes;
import dev.crawlmode.creature.FinaleProp;
import dev.crawlmode.creature.GroundMark;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

final class FinaleManners {
    private static final double KEEPS_CLEAR = 0.8;
    private static final double SPARK_WORTH_IT = 5;
    private static final int LAST_CALL = 45;
    private static final int HOPS_EVERY = 4;
    private static final double HOP = 1;
    private static final double ROOMY_WAKE = 5;

    private FinaleManners() {}

    static Optional<Vec3> answer(ServerPlayer crawler, GroundMark mark, Vec3 off) {
        return switch (mark.form()) {
            case SPOT -> off.length() < mark.halfWidth() + KEEPS_CLEAR ? Optional.of(off.length() < 0.1 ? new Vec3(1, 0, 0) : off) : Optional.empty();
            case RING -> off.length() > mark.turn() - KEEPS_CLEAR ? Optional.of(off.scale(-1)) : Optional.empty();
            case HOP -> crawler.tickCount % HOPS_EVERY == 0 ? Optional.of(new Vec3(0, HOP, 0)) : Optional.empty();
            case FUSE -> mark.tickCount < LAST_CALL ? nearestSpark(crawler) : Optional.empty();
            default -> Optional.empty();
        };
    }

    private static Optional<Vec3> nearestSpark(ServerPlayer crawler) {
        ServerLevel level = crawler.level();
        return level.getEntities(CreatureTypes.FINALE_PROP.get(), AABB.ofSize(crawler.position(), 2 * SPARK_WORTH_IT, 4, 2 * SPARK_WORTH_IT),
                        prop -> FinaleProp.SPARK.equals(prop.look())).stream()
                .map(Entity::position).min(Comparator.comparingDouble(at -> at.distanceToSqr(crawler.position())))
                .map(at -> at.subtract(crawler.position()).multiply(1, 0, 1));
    }

    static boolean isGreen(GroundMark mark) {
        return mark.form() == GroundMark.Form.QUILL_GAP || mark.form() == GroundMark.Form.WAKE && mark.length() >= ROOMY_WAKE;
    }

    static Optional<Vec3> stepOnto(ServerPlayer crawler, List<? extends GroundMark> green) {
        return green.stream().map(mark -> mark.position().add(Vec3.directionFromRotation(0, mark.turn()).scale(mark.length() / 2))
                        .subtract(crawler.position()).multiply(1, 0, 1))
                .min(Comparator.comparingDouble(Vec3::lengthSqr))
                .map(there -> there.length() < 0.3 ? Vec3.ZERO : there);
    }

    static Optional<Vec3> answer(CrawlCreature enemy, Vec3 off) {
        return enemy.isWindingUp() ? switch (enemy.act().orElseThrow()) {
            case FINALE_RIPOSTE, FINALE_BLAZE_TRAIL -> Optional.of(new Vec3(-off.z, 0, off.x));
            default -> Optional.empty();
        } : Optional.empty();
    }
}
