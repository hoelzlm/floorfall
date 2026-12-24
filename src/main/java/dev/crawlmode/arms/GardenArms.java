package dev.crawlmode.arms;

import dev.crawlmode.combat.Show;
import dev.crawlmode.combat.Targets;
import dev.crawlmode.engine.Clock;
import dev.crawlmode.engine.arms.GardenAbility;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

final class GardenArms {
    private static final double ROOT_STEP = 0.6;
    private static final double ABOVE_GROUND = 0.4;

    private GardenArms() {}

    static boolean perform(GardenAbility ability, ServerLevel level, ServerPlayer crawler) {
        return switch (ability) {
            case GardenAbility.Rally rally -> rally(rally, level, crawler);
            case GardenAbility.Jar jar -> jar(jar, level, crawler);
        };
    }

    private static boolean rally(GardenAbility.Rally rally, ServerLevel level, ServerPlayer crawler) {
        Vec3 ahead = Vec3.directionFromRotation(0, crawler.getYRot());
        Vec3 from = Targets.middle(crawler);
        List<LivingEntity> inTheWay = Targets.monstersAlong(level, crawler, ahead.scale(rally.longest()), GardenAbility.Rally.MARGIN);
        double length = rally.length(inTheWay.stream().map(monster -> Targets.distance(monster, from)).toList());
        for (LivingEntity monster : inTheWay) {
            if (Targets.distance(monster, from) <= length) {
                WeaponAbilities.strike(level, monster, crawler, crawler, rally.power());
                GlassJar.hold(monster, crawler, Clock.ticks(rally.seconds()));
            }
        }
        double seen = Targets.untilBlocked(crawler, from, from.add(ahead.scale(length))).distanceTo(from);
        BlockParticleOption roots = new BlockParticleOption(ParticleTypes.DUST_PILLAR, Blocks.MANGROVE_ROOTS.defaultBlockState());
        for (double along = 1; along < seen; along += ROOT_STEP) {
            Show.puff(level, roots, crawler.position().add(ahead.scale(along)).add(0, ABOVE_GROUND, 0), 14, 0.2, 0.05);
        }
        Show.sound(crawler, SoundEvents.ROOTED_DIRT_BREAK, 1.5F, 0.6F);
        Show.sound(crawler, SoundEvents.EVOKER_FANGS_ATTACK, 0.8F, 0.7F);
        return true;
    }

    private static boolean jar(GardenAbility.Jar jar, ServerLevel level, ServerPlayer crawler) {
        Optional<LivingEntity> specimen = WeaponAbilities.aimedAt(crawler, level, jar.reach());
        specimen.ifPresent(monster -> GlassJar.over(level, monster, crawler, jar));
        return specimen.isPresent();
    }
}
