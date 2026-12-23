package dev.crawlmode.creature;

import dev.crawlmode.engine.faction.Ability;
import dev.crawlmode.engine.faction.Factions;
import dev.crawlmode.engine.faction.Offshoot;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import java.util.stream.DoubleStream;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

final class Hatchery {
    private static final double[] SPREAD = {0, 1, -1, 1.6, -1.6};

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
        return placeAt(level, from, id, DoubleStream.of(SPREAD)
                .mapToObj(away -> from.position().add(Math.cos(turn) * away, 0, Math.sin(turn) * away)).toList());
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
