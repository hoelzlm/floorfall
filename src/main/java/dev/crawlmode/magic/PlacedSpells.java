package dev.crawlmode.magic;

import dev.crawlmode.combat.Monsters;
import dev.crawlmode.combat.Show;
import dev.crawlmode.combat.Targets;
import dev.crawlmode.engine.magic.SpellDef;
import dev.crawlmode.engine.magic.SpellStrength;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

final class PlacedSpells {
    private static final double CRITIC_AHEAD = 2.2;
    private static final double CRITIC_HEIGHT = 2.6;
    private static final double CRITIC_ROOM = 0.5;
    private static final int CRITIC_SPEAKS_EVERY = 20;
    private static final int CRITIC_LOOKS_EVERY = 2;
    private static final int INK_DRIES_AFTER = 15;
    private static final double STEP_ON_IT = 1.2;
    private static final double AT_THE_FEET = 1;
    private static final double STUCK = 0.95;
    private static final int LOOK_AGAIN_EVERY = 5;

    private PlacedSpells() {}

    static boolean rentACritic(ServerLevel level, ServerPlayer caster, SpellDef spell, SpellStrength strength) {
        SpellZone.of(level, caster, spell.id()).forEach(SpellZone::discard);
        Vec3 chest = caster.position().add(0, 1, 0);
        Vec3 ahead = Vec3.directionFromRotation(0, caster.getYRot());
        Vec3 spot = Targets.untilBlocked(caster, chest, chest.add(ahead.scale(CRITIC_AHEAD))).subtract(ahead.scale(0.4));
        Vec3 floor = AreaSpells.ground(caster, spot);
        Vec3 seat = Targets.untilBlocked(caster, floor.add(0, 0.5, 0), floor.add(0, CRITIC_HEIGHT + CRITIC_ROOM, 0)).subtract(0, CRITIC_ROOM, 0);
        SpellZone.show(level, ZoneKind.CRITIC, seat, spell.colour(), 0.5, strength.ticks())
                .castAs(spell.id()).reaching(caster.getLookAngle()).acting(caster, (world, owner, critic) -> criticise(world, owner, critic, strength));
        return true;
    }

    private static void criticise(ServerLevel level, ServerPlayer owner, SpellZone critic, SpellStrength strength) {
        if (critic.tickCount % CRITIC_LOOKS_EVERY != 0) {
            return;
        }
        Vec3 eye = critic.position();
        Targets.monstersInTheOpen(level, eye, strength.range()).stream().filter(monster -> !Hexes.isLeftAlone(monster))
                .min(Comparator.comparingDouble(monster -> monster.distanceToSqr(eye))).ifPresent(monster -> {
                    Vec3 way = Targets.middle(monster).subtract(eye);
                    critic.reaching(way);
                    if (critic.tickCount % CRITIC_SPEAKS_EVERY == CRITIC_SPEAKS_EVERY / 2) {
                        SpellBolt.shoot(level, owner, critic.colour(), strength.power(), eye, way.normalize(), strength.range() + 2);
                        Show.sound(level, eye, SoundEvents.SHULKER_SHOOT, 0.5F, 1.7F);
                    }
                });
    }

    static boolean writeFinePrint(ServerLevel level, ServerPlayer caster, SpellDef spell, SpellStrength strength) {
        List<SpellZone> written = SpellZone.of(level, caster, spell.id());
        written.stream().sorted(Comparator.comparingInt(print -> -print.tickCount)).limit(Math.max(0, written.size() - strength.count() + 1))
                .forEach(SpellZone::discard);
        Vec3 spot = AreaSpells.ground(caster, AreaSpells.aimedSpot(caster, strength.range()));
        SpellZone.show(level, ZoneKind.PRINT, spot, spell.colour(), STEP_ON_IT, strength.ticks()).castAs(spell.id())
                .acting(caster, (world, owner, print) -> waitForASignature(world, owner, print, strength));
        return true;
    }

    private static void waitForASignature(ServerLevel level, ServerPlayer owner, SpellZone print, SpellStrength strength) {
        if (print.tickCount < INK_DRIES_AFTER || onTheGround(level, print, STEP_ON_IT).isEmpty()) {
            return;
        }
        Vec3 centre = print.position().add(0, 0.5, 0);
        for (LivingEntity monster : Targets.monstersInTheOpen(level, centre, strength.radius())) {
            SpellDamage.hurt(level, print, owner, monster, strength.power());
            Targets.push(monster, new Vec3(0, 0.45, 0), strength.holdOn(Monsters.isBoss(monster)));
        }
        Show.puff(level, SpellShow.rune(print.colour()), centre, 30, strength.radius() / 3, 0.15);
        Show.puff(level, ParticleTypes.POOF, centre, 20, strength.radius() / 4, 0.08);
        SpellZone.show(level, ZoneKind.SEAL, print.position(), print.colour(), strength.radius(), 14);
        Show.sound(level, centre, SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, 1.2F, 0.8F);
        print.discard();
    }

    private static List<LivingEntity> onTheGround(ServerLevel level, SpellZone patch, double radius) {
        Vec3 middle = patch.position().add(0, 0.5, 0);
        return Targets.monstersInTheOpen(level, middle, radius).stream()
                .filter(monster -> Math.abs(monster.getY() - patch.getY()) <= AT_THE_FEET).toList();
    }

    static boolean spitOutGum(ServerLevel level, ServerPlayer caster, SpellDef spell, SpellStrength strength) {
        Vec3 spot = SpellDamage.aimedAt(caster, level, strength.range()).map(LivingEntity::position)
                .orElseGet(() -> AreaSpells.ground(caster, AreaSpells.aimedSpot(caster, strength.range())));
        SpellZone.show(level, ZoneKind.GUM, spot, spell.colour(), strength.radius(), strength.powerTicks()).acting(caster, (world, owner, gum) -> {
            for (LivingEntity monster : onTheGround(world, gum, gum.radius())) {
                double pace = 1 - STUCK * strength.holdOn(Monsters.isBoss(monster));
                monster.makeStuckInBlock(Blocks.COBWEB.defaultBlockState(), new Vec3(pace, 0.3, pace));
                if (gum.tickCount % 8 == 0) {
                    Show.puff(world, SpellShow.mote(gum.colour()), monster.position().add(0, 0.2, 0), 3, 0.25, 0.01);
                }
            }
        });
        return true;
    }

    static boolean putUpAColleague(ServerLevel level, ServerPlayer caster, SpellDef spell, SpellStrength strength) {
        SpellZone.of(level, caster, spell.id()).forEach(SpellZone::discard);
        CardboardColleague colleague = CardboardColleague.putUp(level, caster, AreaSpells.ground(caster, caster.position().add(0, 0.5, 0)),
                strength.power());
        SpellZone.show(level, ZoneKind.UNSEEN, colleague.position(), spell.colour(), 1, strength.ticks()).castAs(spell.id())
                .ending(zone -> colleague.fallOver(level, spell.colour()))
                .acting(caster, (world, owner, zone) -> {
                    if (!colleague.isAlive()) {
                        zone.discard();
                    } else if (zone.tickCount % LOOK_AGAIN_EVERY == 1) {
                        lure(world, zone, colleague, strength);
                    }
                });
        return true;
    }

    private static void lure(ServerLevel level, SpellZone zone, CardboardColleague colleague, SpellStrength strength) {
        for (LivingEntity monster : Targets.monstersInTheOpen(level, colleague.getEyePosition(), strength.radius())) {
            if (monster instanceof Mob fooled && !Monsters.isBoss(fooled) && !Hexes.isLeftAlone(fooled)) {
                Hexes.lay(fooled, Hex.LURED, zone, 2 * LOOK_AGAIN_EVERY, strength, colleague);
                fooled.setTarget(colleague);
            }
        }
    }
}
