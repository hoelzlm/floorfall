package dev.crawlmode.magic;

import dev.crawlmode.combat.Monsters;
import dev.crawlmode.combat.Show;
import dev.crawlmode.combat.Targets;
import dev.crawlmode.engine.magic.SpellDef;
import dev.crawlmode.engine.magic.SpellEffects;
import dev.crawlmode.engine.magic.SpellStrength;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

final class StrikeSpells {
    private static final int BEAM_HURTS_EVERY = 5;
    private static final double BEAM_WIDTH = 0.3;
    private static final double OVERKILL = 10;
    private static final double CHEER_PUSH = 0.35;
    private static final double GUST_PUSH = 1.5;
    private static final int GUST_LASTS = 14;
    private static final int CONE_PUFFS = 26;

    private StrikeSpells() {}

    static boolean tellALongStory(ServerLevel level, ServerPlayer caster, SpellDef spell, SpellStrength strength) {
        SpellZone.show(level, ZoneKind.RAY, caster.position(), spell.colour(), BEAM_WIDTH, strength.ticks()).following(caster)
                .acting(caster, (world, teller, zone) -> goOn(world, teller, zone, strength));
        return true;
    }

    private static void goOn(ServerLevel level, ServerPlayer teller, SpellZone zone, SpellStrength strength) {
        Vec3 eye = teller.getEyePosition();
        Vec3 end = Targets.untilBlocked(teller, eye, eye.add(teller.getLookAngle().scale(strength.range())));
        zone.reaching(end.subtract(eye));
        Show.puff(level, SpellShow.mote(zone.colour()), end, 2, 0.1, 0.03);
        if (zone.tickCount % BEAM_HURTS_EVERY == 1) {
            for (LivingEntity listener : Targets.monstersBetween(level, eye, end, BEAM_WIDTH)) {
                SpellDamage.hurt(level, zone, teller, listener, strength.power());
                Show.puff(level, SpellShow.mote(zone.colour()), Targets.middle(listener), 4, 0.2, 0.08);
            }
        }
    }

    static boolean overdraw(ServerLevel level, ServerPlayer caster, SpellDef spell, SpellStrength strength) {
        Optional<LivingEntity> debtor = SpellDamage.aimedAt(caster, level, strength.range());
        if (debtor.isEmpty() || !SpellEffects.canPay(strength, caster.getHealth())) {
            return false;
        }
        LivingEntity victim = debtor.get();
        Vec3 from = SpellShow.hand(caster);
        Vec3 at = Targets.middle(victim);
        caster.setHealth((float) (caster.getHealth() - strength.health()));
        Show.puff(level, ParticleTypes.DAMAGE_INDICATOR, from, 6, 0.2, 0.1);
        SpellZone.show(level, ZoneKind.ARC, from, spell.colour(), 0.3, 12).reaching(at.subtract(from));
        Show.puff(level, SpellShow.mote(spell.colour()), at, 30, 0.35, 0.15);
        SpellDamage.hurt(level, caster, caster, victim, strength.power());
        return true;
    }

    static boolean closeUp(ServerLevel level, ServerPlayer caster, SpellDef spell, SpellStrength strength) {
        List<LivingEntity> leaving = Targets.monstersInTheOpen(level, caster.getEyePosition(), strength.radius()).stream()
                .filter(monster -> !Monsters.isBoss(monster) && monster.getHealth() <= strength.power()).toList();
        for (LivingEntity monster : leaving) {
            SpellZone.show(level, ZoneKind.BEAM, monster.position(), spell.colour(), 0.6, 20);
            Show.puff(level, ParticleTypes.SOUL, Targets.middle(monster), 10, 0.3, 0.05);
            SpellDamage.hurt(level, caster, caster, monster, monster.getMaxHealth() * OVERKILL);
        }
        if (!leaving.isEmpty()) {
            SpellZone.show(level, ZoneKind.SEAL, caster.position(), spell.colour(), strength.radius(), 20);
        }
        return !leaving.isEmpty();
    }

    static boolean workTheCrowd(ServerLevel level, ServerPlayer caster, SpellDef spell, SpellStrength strength) {
        List<LivingEntity> booed = Targets.monstersAhead(caster, level, strength.range());
        for (LivingEntity monster : booed) {
            SpellDamage.hurt(level, caster, caster, monster, strength.power());
            Targets.push(monster, ahead(caster).scale(CHEER_PUSH), strength.holdOn(Monsters.isBoss(monster)));
            Show.puff(level, ParticleTypes.NOTE, monster.getEyePosition(), 5, 0.4, 1);
        }
        cone(level, caster, spell.colour(), 0.5);
        return !booed.isEmpty();
    }

    static boolean showOut(ServerLevel level, ServerPlayer caster, SpellDef spell, SpellStrength strength) {
        List<LivingEntity> leaving = Targets.monstersAhead(caster, level, strength.range());
        if (leaving.isEmpty()) {
            return false;
        }
        Vec3 way = ahead(caster);
        leaving.forEach(monster -> Targets.push(monster, way.scale(GUST_PUSH).add(0, 0.25, 0), strength.holdOn(Monsters.isBoss(monster))));
        Set<LivingEntity> flying = new HashSet<>(leaving);
        SpellZone.show(level, ZoneKind.UNSEEN, caster.position(), spell.colour(), 1, GUST_LASTS).following(caster)
                .acting(caster, (world, owner, zone) -> flying.removeIf(monster -> {
                    if (!monster.isAlive() || !monster.horizontalCollision) {
                        return !monster.isAlive();
                    }
                    SpellDamage.hurt(world, zone, owner, monster, strength.power());
                    Show.puff(world, ParticleTypes.CLOUD, Targets.middle(monster), 12, 0.3, 0.1);
                    Show.sound(world, monster.position(), SoundEvents.PLAYER_ATTACK_KNOCKBACK, 1, 0.7F);
                    return true;
                }));
        cone(level, caster, spell.colour(), 1);
        return true;
    }

    private static Vec3 ahead(ServerPlayer caster) {
        return Vec3.directionFromRotation(0, caster.getYRot());
    }

    private static void cone(ServerLevel level, ServerPlayer caster, int colour, double speed) {
        for (int i = 0; i < CONE_PUFFS; i++) {
            Vec3 aside = new Vec3(level.getRandom().nextGaussian(), level.getRandom().nextGaussian(), level.getRandom().nextGaussian());
            Vec3 way = caster.getLookAngle().add(aside.scale(0.18)).scale(speed);
            Show.drift(level, i % 2 == 0 ? SpellShow.mote(colour) : ParticleTypes.CLOUD, SpellShow.hand(caster), way);
        }
    }
}
