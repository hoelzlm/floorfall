package dev.crawlmode.magic;

import dev.crawlmode.engine.magic.SpellDef;
import dev.crawlmode.engine.magic.SpellStrength;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class Spells {
    private static final double GOSSIP_JUMP = 7;
    private static final double GOSSIP_FADES = 0.85;
    private static final int ARC_LASTS = 8;
    private static final double SHARE_FOR_OTHERS = 0.5;
    private static final double SKIP_STEP = 0.25;
    private static final double SHORTEST_SKIP = 1.5;
    private static final double[] CLIMBS = {0, 0.5, 1};
    private static final double SPOTLIGHT_WIDTH = 0.8;
    private static final int SPOTLIGHT_LASTS = 30;
    private static final int RUNES_LEARNED = 30;
    private static final int RUNES_PER_TURN = 12;

    private Spells() {}

    public static boolean cast(ServerPlayer caster, SpellDef spell, SpellStrength strength) {
        ServerLevel level = caster.level();
        Vec3 from = caster.position();
        boolean tookHold = switch (spell.shape()) {
            case BOLT -> {
                SpellBolt.volley(level, caster, spell.colour(), strength);
                yield true;
            }
            case CHAIN -> gossip(level, caster, spell.colour(), strength);
            case WALL -> AreaSpells.curtain(level, caster, spell.colour(), strength);
            case NOVA -> AreaSpells.frost(level, caster, spell.colour(), strength);
            case ROCKFALL -> AreaSpells.rockfall(level, caster, spell.colour(), strength);
            case DOME -> AreaSpells.dome(level, caster, spell.colour(), strength);
            case VORTEX -> AreaSpells.vortex(level, caster, spell.colour(), strength);
            case MEND -> mend(level, caster, spell.colour(), strength);
            case BLINK -> skip(level, caster, spell.colour(), strength);
            case FRIGHT -> frighten(level, caster, spell.colour(), strength);
            case HOUNDS -> {
                BorrowedHound.lend(level, caster, spell.colour(), strength);
                yield true;
            }
            case MOTH -> {
                LanternMoth.follow(level, caster, spell.colour(), strength.powerTicks(), strength.radius());
                yield true;
            }
        };
        if (tookHold) {
            SpellShow.gesture(level, caster, spell.colour());
            SpellShow.sound(level, from, Magic.voice(spell.id()), 1, 0.95F + 0.1F * level.getRandom().nextFloat());
        }
        return tookHold;
    }

    public static void fizzle(ServerPlayer caster) {
        Vec3 hand = caster.getEyePosition().add(caster.getLookAngle().scale(0.8)).add(0, -0.3, 0);
        SpellShow.cloud(caster.level(), ParticleTypes.SMOKE, hand, 5, 0.08, 0.01);
        SpellShow.sound(caster.level(), hand, Magic.FIZZLE.get(), 0.6F, 1);
    }

    public static void celebrateLearning(ServerPlayer reader, SpellDef spell) {
        celebrate(reader, spell.colour());
        SpellShow.sound(reader.level(), reader.position(), Magic.LEARN.get(), 1, 1);
    }

    public static void celebrateRankUp(ServerPlayer caster, SpellDef spell) {
        celebrate(caster, spell.colour());
        SpellShow.sound(caster.level(), caster.position(), Magic.RANK_UP.get(), 1, 1);
    }

    public static void celebrate(ServerPlayer crawler, int colour) {
        SpellZone.show(crawler.level(), ZoneKind.SEAL, crawler.position(), colour, 1.6, 40);
        SpellShow.gesture(crawler.level(), crawler, colour);
        for (int rune = 0; rune < RUNES_LEARNED; rune++) {
            Vec3 at = SpellShow.onCircle(rune, RUNES_PER_TURN).scale(1.5).add(0, 0.1 + 0.07 * rune, 0);
            SpellShow.drift(crawler.level(), SpellShow.rune(colour), crawler.position().add(at), new Vec3(0, 0.03, 0));
        }
    }

    private static boolean gossip(ServerLevel level, ServerPlayer caster, int colour, SpellStrength strength) {
        Optional<LivingEntity> next = SpellTargets.aimedAt(caster, level, strength.range());
        if (next.isEmpty()) {
            return false;
        }
        List<LivingEntity> told = new ArrayList<>();
        Vec3 from = SpellShow.hand(caster);
        double damage = strength.power();
        while (next.isPresent() && told.size() < strength.count()) {
            LivingEntity victim = next.get();
            told.add(victim);
            Vec3 at = SpellTargets.middle(victim);
            SpellZone.show(level, ZoneKind.ARC, from, colour, 0.12, ARC_LASTS).reaching(at.subtract(from));
            SpellShow.cloud(level, ParticleTypes.ELECTRIC_SPARK, at, 14, 0.3, 0.2);
            SpellShow.cloud(level, SpellShow.mote(colour), at, 6, 0.3, 0.05);
            SpellTargets.hurt(level, caster, caster, victim, damage);
            damage *= GOSSIP_FADES;
            from = at;
            next = SpellTargets.monstersInTheOpen(level, at, GOSSIP_JUMP).stream().filter(monster -> !told.contains(monster))
                    .min(Comparator.comparingDouble(monster -> monster.distanceToSqr(at)));
        }
        return true;
    }

    private static boolean mend(ServerLevel level, ServerPlayer caster, int colour, SpellStrength strength) {
        List<ServerPlayer> wounded = level.getPlayers(crawler -> crawler.isAlive() && !crawler.isSpectator()
                && crawler.getHealth() < crawler.getMaxHealth()
                && crawler.distanceToSqr(caster) <= strength.radius() * strength.radius());
        for (ServerPlayer crawler : wounded) {
            crawler.heal((float) (strength.power() * (crawler == caster ? 1 : SHARE_FOR_OTHERS)));
            SpellZone.show(level, ZoneKind.BEAM, crawler.position(), colour, 0.7, 24);
            SpellShow.cloud(level, ParticleTypes.HEART, crawler.position().add(0, 1.6, 0), 5, 0.4, 0.02);
            SpellShow.cloud(level, SpellShow.mote(colour), crawler.position().add(0, 1, 0), 20, 0.4, 0.04);
        }
        if (!wounded.isEmpty()) {
            SpellZone.show(level, ZoneKind.SEAL, caster.position(), colour, strength.radius(), 24);
        }
        return !wounded.isEmpty();
    }

    private static boolean skip(ServerLevel level, ServerPlayer caster, int colour, SpellStrength strength) {
        Vec3 start = caster.position();
        Vec3 look = caster.getLookAngle();
        Vec3 along = new Vec3(look.x, 0, look.z).normalize();
        Vec3 landing = start;
        double left = strength.power();
        while (left > 0) {
            double stride = Math.min(SKIP_STEP, left);
            Optional<Vec3> next = stride(level, caster, landing, look.scale(stride), along.scale(stride));
            if (next.isEmpty()) {
                break;
            }
            landing = next.get();
            left -= stride;
        }
        if (landing.distanceTo(start) < SHORTEST_SKIP) {
            return false;
        }
        caster.stopRiding();
        caster.teleportTo(landing.x, landing.y, landing.z);
        caster.resetFallDistance();
        Vec3 chest = new Vec3(0, 1, 0);
        SpellShow.line(level, SpellShow.mote(colour), start.add(chest), landing.add(chest), 0.35);
        SpellShow.cloud(level, ParticleTypes.REVERSE_PORTAL, start.add(chest), 24, 0.3, 0.05);
        SpellZone.show(level, ZoneKind.SEAL, start, colour, 1.2, 16);
        SpellZone.show(level, ZoneKind.SEAL, landing, colour, 1.2, 16);
        SpellShow.sound(level, landing, SoundEvents.CHORUS_FRUIT_TELEPORT, 0.5F, 1.5F);
        return true;
    }

    private static Optional<Vec3> stride(ServerLevel level, ServerPlayer caster, Vec3 from, Vec3 ahead, Vec3 along) {
        if (fits(level, caster, from.add(ahead))) {
            return Optional.of(from.add(ahead));
        }
        for (double climb : CLIMBS) {
            Vec3 to = from.add(along).add(0, climb, 0);
            if (along.lengthSqr() > 0 && fits(level, caster, to)) {
                return Optional.of(to);
            }
        }
        return Optional.empty();
    }

    private static boolean fits(ServerLevel level, ServerPlayer caster, Vec3 feet) {
        AABB box = caster.getBoundingBox().move(feet.subtract(caster.position()));
        return level.noCollision(caster, box) && level.getWorldBorder().isWithinBounds(box);
    }

    private static boolean frighten(ServerLevel level, ServerPlayer caster, int colour, SpellStrength strength) {
        return spotlight(level, caster, colour, strength.radius(), strength.powerTicks(), strength.bossShare());
    }

    public static boolean spotlight(ServerLevel level, ServerPlayer caster, int colour, double radius, int fullTicks,
            double bossShare) {
        List<LivingEntity> victims = SpellTargets.monstersInTheOpen(level, caster.getEyePosition(), radius);
        for (LivingEntity victim : victims) {
            int ticks = (int) (SpellTargets.isBoss(victim) ? fullTicks * bossShare : fullTicks);
            victim.addEffect(new MobEffectInstance(Magic.STAGE_FRIGHT, ticks, 0, false, true), caster);
            SpellZone.show(level, ZoneKind.BEAM, victim.position(), colour, SPOTLIGHT_WIDTH, SPOTLIGHT_LASTS);
            SpellShow.cloud(level, SpellShow.mote(colour), victim.getEyePosition(), 8, 0.3, 0.05);
        }
        return !victims.isEmpty();
    }
}
