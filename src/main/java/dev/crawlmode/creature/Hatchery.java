package dev.crawlmode.creature;

import dev.crawlmode.engine.faction.Ability;
import dev.crawlmode.engine.faction.Factions;
import dev.crawlmode.engine.faction.Offshoot;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import java.util.stream.DoubleStream;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

final class Hatchery {
    private static final double[] SPREAD = {0, 1, -1, 1.6, -1.6};
    private static final int NEARBY = 2;
    private static final double KNEE = 0.3;

    private final Supplier<Factions> factions;

    Hatchery(Supplier<Factions> factions) {
        this.factions = factions;
    }

    void hatch(ServerLevel level, Mob mob, Ability ability) {
        place(level, mob, ability.specials().into()).ifPresent(grown -> {
            Allegiance.succeed(mob, grown);
            join(level, mob, grown);
            AbilityStrikes.particles(level, ability, grown.position().add(0, grown.getBbHeight() / 2, 0), 40, 0.5, 0.1);
            mob.discard();
        });
    }

    void brood(ServerLevel level, Mob mob, Ability ability) {
        for (int i = 0; i < ability.specials().count(); i++) {
            bringUnpaid(level, mob, ability.specials().into()).ifPresent(young ->
                    AbilityStrikes.particles(level, ability, young.position().add(0, 0.3, 0), 12, 0.3, 0.05));
        }
    }

    void leaveBehind(ServerLevel level, Mob mob) {
        Allegiance.leavesOf(mob).forEach((id, count) -> {
            for (int i = 0; i < count; i++) {
                bringUnpaid(level, mob, id);
            }
        });
    }

    Optional<Mob> call(ServerLevel level, Mob mob, String id, Vec3 at) {
        Optional<Mob> placed = placeAt(level, mob, id, List.of(at));
        placed.ifPresent(helper -> {
            Allegiance.adopt(mob, helper);
            join(level, mob, helper);
        });
        return placed;
    }

    private Optional<Mob> bringUnpaid(ServerLevel level, Mob mob, String id) {
        Optional<Mob> placed = place(level, mob, id);
        placed.ifPresent(young -> {
            Allegiance.adopt(mob, young);
            join(level, mob, young);
        });
        return placed;
    }

    private Optional<Mob> place(ServerLevel level, Mob from, String id) {
        double turn = from.getRandom().nextDouble() * Math.PI * 2;
        Stream<Vec3> around = DoubleStream.of(SPREAD)
                .mapToObj(away -> from.position().add(Math.cos(turn) * away, 0, Math.sin(turn) * away));
        return placeAt(level, from, id, Stream.concat(around, blocksNear(from))
                .filter(at -> isOpenBetween(level, from, at)).toList());
    }

    private static Stream<Vec3> blocksNear(Mob from) {
        BlockPos own = from.blockPosition();
        return BlockPos.betweenClosedStream(own.offset(-NEARBY, 0, -NEARBY), own.offset(NEARBY, 0, NEARBY))
                .map(block -> new Vec3(block.getX() + 0.5, from.getY(), block.getZ() + 0.5))
                .sorted(Comparator.comparingDouble(from.position()::distanceToSqr));
    }

    private static boolean isOpenBetween(ServerLevel level, Mob from, Vec3 at) {
        return level.clip(new ClipContext(from.position().add(0, KNEE, 0), at.add(0, KNEE, 0), ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, from)).getType() == HitResult.Type.MISS;
    }

    private Optional<Mob> placeAt(ServerLevel level, Mob from, String id, List<Vec3> spots) {
        Offshoot offshoot = factions.get().offshoot(id).orElseThrow();
        Object created = BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.parse(offshoot.entity())).create(level, EntitySpawnReason.CONVERSION);
        if (!(created instanceof Mob mob)) {
            return Optional.empty();
        }
        for (Vec3 at : spots) {
            mob.snapTo(at.x, at.y, at.z, from.getYHeadRot(), 0);
            mob.setYHeadRot(from.getYHeadRot());
            mob.setYBodyRot(from.getYHeadRot());
            if (level.noCollision(mob)) {
                Muster.outfit(mob, offshoot.name(), offshoot.health(), offshoot.damage());
                offshoot.abilities().forEach(ability -> Allegiance.teach(mob, ability));
                return Optional.of(mob);
            }
        }
        return Optional.empty();
    }

    private static void join(ServerLevel level, Mob from, Mob mob) {
        Territory.share(from, mob);
        level.addFreshEntity(mob);
        mob.setTarget(from.getTarget());
    }
}
