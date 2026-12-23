package dev.crawlmode.magic;

import dev.crawlmode.combat.Monsters;
import dev.crawlmode.engine.magic.SpellStrength;
import java.util.List;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

final class AreaSpells {
    private static final double CURTAIN_AHEAD = 3;
    private static final double CURTAIN_HEIGHT = 3;
    private static final double CURTAIN_DEPTH = 0.6;
    private static final int BURN_EVERY = 10;
    private static final float BURN_SECONDS = 2;
    private static final double FALLBACK_DROP = 24;
    private static final double OFF_THE_WALL = 0.4;
    private static final int FROST_LEVELS = 4;
    private static final double FROST_PUSH = 0.45;
    private static final double BUBBLE_PUSH = 0.35;
    private static final double MISSILE_AT_REST = 0.05;
    private static final double DRAIN_PULL = 0.17;
    private static final double DRAIN_CORE = 0.9;
    private static final double ROCK_REACH = 1.6;
    private static final double CEILING = 9;

    private AreaSpells() {}

    static boolean curtain(ServerLevel level, ServerPlayer caster, int colour, SpellStrength strength) {
        Vec3 ahead = Vec3.directionFromRotation(0, caster.getYRot());
        Vec3 aside = new Vec3(-ahead.z, 0, ahead.x);
        Vec3 chest = caster.position().add(0, 1, 0);
        Vec3 middle = SpellTargets.untilBlocked(caster, chest, chest.add(ahead.scale(CURTAIN_AHEAD))).subtract(ahead.scale(OFF_THE_WALL));
        Vec3 left = SpellTargets.untilBlocked(caster, middle, middle.subtract(aside.scale(strength.radius())));
        Vec3 right = SpellTargets.untilBlocked(caster, middle, middle.add(aside.scale(strength.radius())));
        Vec3 drop = new Vec3(0, ground(caster, middle).y - middle.y, 0);
        SpellZone.show(level, ZoneKind.CURTAIN, left.add(drop), colour, CURTAIN_HEIGHT, strength.ticks()).reaching(right.subtract(left))
                .acting(caster, (world, owner, zone) -> burn(world, owner, zone, strength.power()));
        return true;
    }

    private static void burn(ServerLevel level, ServerPlayer caster, SpellZone zone, double damage) {
        Vec3 hem = zone.position();
        Vec3 across = zone.reach();
        if (zone.tickCount % 2 == 0) {
            Vec3 at = hem.add(across.scale(level.getRandom().nextDouble()));
            SpellShow.drift(level, ParticleTypes.FLAME, at.add(0, 0.1, 0), new Vec3(0, 0.09, 0));
            SpellShow.drift(level, SpellShow.mote(zone.colour()), at.add(0, 0.5, 0), new Vec3(0, 0.1, 0));
        }
        if (zone.tickCount % 30 == 1) {
            SpellShow.sound(level, hem.add(across.scale(0.5)), SoundEvents.FIRE_AMBIENT, 1, 0.8F);
        }
        if (zone.tickCount % BURN_EVERY != 1) {
            return;
        }
        AABB around = new AABB(hem, hem.add(across).add(0, CURTAIN_HEIGHT, 0)).inflate(CURTAIN_DEPTH);
        for (LivingEntity monster : level.getEntitiesOfClass(LivingEntity.class, around, Monsters::isMonster)) {
            Vec3 way = monster.position().subtract(hem);
            double along = Math.clamp(way.dot(across) / Math.max(across.lengthSqr(), 1e-6), 0, 1);
            Vec3 gap = way.subtract(across.scale(along));
            if (monster.isAlive() && gap.horizontalDistance() <= CURTAIN_DEPTH + monster.getBbWidth() / 2) {
                monster.igniteForSeconds(BURN_SECONDS);
                SpellTargets.hurt(level, zone, caster, monster, damage);
            }
        }
    }

    static boolean frost(ServerLevel level, ServerPlayer caster, int colour, SpellStrength strength) {
        Vec3 centre = caster.position().add(0, 1, 0);
        List<LivingEntity> guests = SpellTargets.monstersInTheOpen(level, centre, strength.radius());
        if (guests.isEmpty()) {
            return false;
        }
        for (LivingEntity guest : guests) {
            double hold = strength.holdOn(SpellTargets.isBoss(guest));
            guest.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, strength.ticks(),
                    Math.max(1, (int) Math.round(FROST_LEVELS * hold)) - 1), caster);
            SpellTargets.push(guest, outward(centre, guest).scale(FROST_PUSH), hold);
            SpellTargets.hurt(level, caster, caster, guest, strength.power());
            SpellShow.cloud(level, ParticleTypes.SNOWFLAKE, SpellTargets.middle(guest), 14, 0.35, 0.03);
        }
        SpellZone.show(level, ZoneKind.SPIKES, caster.position(), colour, strength.radius(), 26);
        for (int i = 0; i < 40; i++) {
            Vec3 out = SpellShow.onCircle(i, 40);
            SpellShow.drift(level, ParticleTypes.SNOWFLAKE, caster.position().add(0, 0.3, 0).add(out.scale(0.6)), out.scale(0.35));
        }
        return true;
    }

    static boolean rockfall(ServerLevel level, ServerPlayer caster, int colour, SpellStrength strength) {
        Vec3 spot = SpellTargets.aimedAt(caster, level, strength.range()).map(LivingEntity::position)
                .orElseGet(() -> ground(caster, aimedSpot(caster, strength.range())));
        Vec3 above = spot.add(0, 0.2, 0);
        double ceiling = SpellTargets.untilBlocked(caster, above, above.add(0, CEILING, 0)).y - spot.y;
        int life = SpellZone.FIRST_ROCK_LANDS + strength.count() * SpellZone.ROCK_EVERY + 16;
        SpellZone.show(level, ZoneKind.ROCKS, spot, colour, strength.radius(), life).counting(strength.count())
                .reaching(new Vec3(0, ceiling, 0)).acting(caster, (world, owner, zone) -> drop(world, owner, zone, strength.power()));
        return true;
    }

    private static void drop(ServerLevel level, ServerPlayer caster, SpellZone zone, double damage) {
        for (int rock = 0; rock < zone.count(); rock++) {
            if (zone.tickCount != SpellZone.rockLandsAt(rock)) {
                continue;
            }
            Vec3 at = zone.position().add(zone.rockOffset(rock));
            SpellShow.cloud(level, new BlockParticleOption(ParticleTypes.BLOCK, Blocks.COBBLED_DEEPSLATE.defaultBlockState()),
                    at.add(0, 0.3, 0), 24, 0.4, 0.1);
            SpellShow.cloud(level, SpellShow.mote(zone.colour()), at.add(0, 0.3, 0), 8, 0.3, 0.08);
            SpellShow.sound(level, at, SoundEvents.DEEPSLATE_BREAK, 1.4F, 0.55F);
            for (LivingEntity monster : SpellTargets.monstersInTheOpen(level, at.add(0, 0.6, 0), ROCK_REACH)) {
                SpellTargets.hurt(level, zone, caster, monster, damage);
            }
        }
    }

    static boolean dome(ServerLevel level, ServerPlayer caster, int colour, SpellStrength strength) {
        SpellZone.show(level, ZoneKind.DOME, caster.position(), colour, strength.radius(), strength.powerTicks())
                .acting(caster, (world, owner, zone) -> keepOut(world, zone, strength));
        return true;
    }

    private static void keepOut(ServerLevel level, SpellZone zone, SpellStrength strength) {
        Vec3 centre = zone.position();
        Vec3 chest = centre.add(0, 1, 0);
        for (LivingEntity monster : SpellTargets.monstersAround(level, centre, zone.radius())) {
            if (!SpellTargets.isOpen(level, chest, monster)) {
                continue;
            }
            Vec3 way = outward(centre, monster).scale(BUBBLE_PUSH);
            SpellTargets.push(monster, way, strength.holdOn(SpellTargets.isBoss(monster)));
            if (monster.tickCount % 6 == 0) {
                SpellShow.cloud(level, SpellShow.mote(zone.colour()), SpellTargets.middle(monster), 4, 0.2, 0.05);
            }
        }
        AABB around = AABB.ofSize(centre, 2 * zone.radius(), 2 * zone.radius(), 2 * zone.radius());
        for (Projectile missile : level.getEntitiesOfClass(Projectile.class, around, AreaSpells::isHostile)) {
            if (missile.position().distanceTo(centre) <= zone.radius() && SpellTargets.isOpen(level, chest, missile)) {
                SpellShow.cloud(level, SpellShow.mote(zone.colour()), missile.position(), 10, 0.1, 0.1);
                SpellShow.sound(level, missile.position(), SoundEvents.BUBBLE_POP, 1, 0.8F);
                missile.discard();
            }
        }
        if (zone.tickCount == zone.life()) {
            SpellShow.sound(level, centre, SoundEvents.BUBBLE_POP, 1.5F, 0.5F);
        }
    }

    private static boolean isHostile(Projectile missile) {
        return missile.getDeltaMovement().length() > MISSILE_AT_REST && missile.getOwner() instanceof LivingEntity shooter
                && !(shooter instanceof Player) && Monsters.isMonster(shooter);
    }

    static boolean vortex(ServerLevel level, ServerPlayer caster, int colour, SpellStrength strength) {
        Vec3 spot = SpellTargets.aimedAt(caster, level, strength.range()).map(SpellTargets::middle)
                .orElseGet(() -> aimedSpot(caster, strength.range()));
        double lift = Math.max(0, ground(caster, spot).y + 1.2 - spot.y);
        Vec3 drain = SpellTargets.untilBlocked(caster, spot, spot.add(0, lift, 0));
        SpellZone.show(level, ZoneKind.VORTEX, drain, colour, strength.radius(), strength.powerTicks())
                .acting(caster, (world, owner, zone) -> pull(world, zone, strength));
        return true;
    }

    private static void pull(ServerLevel level, SpellZone zone, SpellStrength strength) {
        Vec3 drain = zone.position();
        for (LivingEntity monster : SpellTargets.monstersInTheOpen(level, drain, zone.radius())) {
            Vec3 way = drain.subtract(SpellTargets.middle(monster));
            double hold = strength.holdOn(SpellTargets.isBoss(monster));
            if (way.length() > DRAIN_CORE) {
                SpellTargets.push(monster, way.normalize().scale(DRAIN_PULL), hold);
            }
        }
        double turn = zone.tickCount * 0.4;
        for (int i = 0; i < 3; i++) {
            Vec3 out = SpellShow.onCircle(i, 3).yRot((float) turn);
            Vec3 rim = drain.add(out.scale(zone.radius() * 0.6)).add(0, 0.3 * Math.sin(turn + i), 0);
            Vec3 swirl = new Vec3(-out.z, 0, out.x).scale(0.12);
            SpellShow.drift(level, SpellShow.mote(zone.colour()), rim, drain.subtract(rim).scale(0.1).add(swirl));
        }
        if (zone.tickCount % 20 == 1) {
            SpellShow.sound(level, drain, SoundEvents.BUBBLE_COLUMN_WHIRLPOOL_INSIDE, 1, 0.7F);
        }
    }

    private static Vec3 outward(Vec3 centre, LivingEntity monster) {
        Vec3 way = SpellTargets.middle(monster).subtract(centre);
        Vec3 flat = new Vec3(way.x, 0, way.z);
        return flat.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : flat.normalize();
    }

    private static Vec3 aimedSpot(ServerPlayer caster, double range) {
        Vec3 eye = caster.getEyePosition();
        Vec3 look = caster.getLookAngle();
        return SpellTargets.untilBlocked(caster, eye, eye.add(look.scale(range))).subtract(look.scale(OFF_THE_WALL));
    }

    private static Vec3 ground(ServerPlayer caster, Vec3 from) {
        return SpellTargets.untilBlocked(caster, from, from.add(0, -FALLBACK_DROP, 0));
    }
}
