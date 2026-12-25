package dev.crawlmode.magic;

import dev.crawlmode.combat.Monsters;
import dev.crawlmode.combat.Show;
import dev.crawlmode.combat.Targets;
import dev.crawlmode.creature.Territory;
import dev.crawlmode.engine.magic.SpellDef;
import dev.crawlmode.engine.magic.SpellEffects;
import dev.crawlmode.engine.magic.SpellStrength;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.phys.Vec3;

final class HexSpells {
    private static final int SIGN_SIZE = 1;
    private static final String STAFF = "calling:staff";
    private static final int CHICKEN_WANDERS_EVERY = 30;
    private static final double CHICKEN_WADDLES = 0.7;
    private static final int CONTRACT_LOOKS_EVERY = 5;
    private static final double CONTRACT_REACH = 16;
    private static final double GROUP_REACH = 14;
    private static final double COUGH_REACH = 2.5;
    private static final int COUGH_EVERY = 20;
    private static final int LONGEST_FALL = 20;
    private static final double CABLE_GOES = -1.1;
    private static final int TAKES_A_MOMENT = 25;

    private HexSpells() {}

    private static Optional<LivingEntity> aimedAtNoBoss(ServerPlayer caster, ServerLevel level, double range) {
        return SpellDamage.aimedAt(caster, level, range).filter(monster -> !Monsters.isBoss(monster));
    }

    private static SpellZone runner(ServerLevel level, ServerPlayer caster, SpellDef spell, int ticks) {
        return SpellZone.show(level, ZoneKind.UNSEEN, caster.position(), spell.colour(), 1, ticks).castAs(spell.id()).following(caster);
    }

    private static void label(ServerLevel level, SpellZone runner, Sign sign, LivingEntity monster, int ticks) {
        runner.alongside(SpellZone.show(level, ZoneKind.SIGN, monster.position(), runner.colour(), SIGN_SIZE, ticks)
                .counting(sign.ordinal()).following(monster));
    }

    static boolean openTheSeason(ServerLevel level, ServerPlayer caster, SpellDef spell, SpellStrength strength) {
        Optional<LivingEntity> game = SpellDamage.aimedAt(caster, level, strength.range());
        game.ifPresent(monster -> {
            SpellZone.of(level, caster, spell.id()).forEach(SpellZone::discard);
            SpellZone season = runner(level, caster, spell, strength.ticks()).acting(caster, (world, owner, zone) -> {
                if (!monster.isAlive()) {
                    zone.discard();
                }
            });
            Hexes.lay(monster, Hex.MARKED, season, strength.ticks(), strength);
            label(level, season, Sign.TARGET, monster, strength.ticks());
        });
        return game.isPresent();
    }

    static boolean takeABreak(ServerLevel level, ServerPlayer caster, SpellDef spell, SpellStrength strength) {
        List<LivingEntity> workers = Targets.monstersInTheOpen(level, caster.getEyePosition(), strength.radius());
        if (workers.isEmpty()) {
            return false;
        }
        SpellZone clock = runner(level, caster, spell, strength.powerTicks()).acting(caster, (world, owner, zone) -> {});
        for (LivingEntity worker : workers) {
            int ticks = (int) (strength.powerTicks() * strength.holdOn(Monsters.isBoss(worker)));
            Hexes.lay(worker, Hex.PAUSED, clock, ticks, strength);
            label(level, clock, Sign.CLOCK, worker, ticks);
        }
        SpellZone.show(level, ZoneKind.SEAL, caster.position(), spell.colour(), strength.radius(), 24);
        return true;
    }

    static boolean changeCareer(ServerLevel level, ServerPlayer caster, SpellDef spell, SpellStrength strength) {
        Optional<LivingEntity> applicant = aimedAtNoBoss(caster, level, strength.range());
        applicant.ifPresent(monster -> {
            int ticks = strength.powerTicks();
            Show.puff(level, ParticleTypes.POOF, Targets.middle(monster), 24, 0.4, 0.05);
            Hexes.disguise(monster, true);
            SpellZone job = runner(level, caster, spell, ticks).ending(zone -> {
                Hexes.disguise(monster, false);
                Show.puff(level, ParticleTypes.POOF, Targets.middle(monster), 24, 0.4, 0.05);
            }).acting(caster, (world, owner, zone) -> {
                if (!monster.isAlive()) {
                    zone.discard();
                } else if (zone.tickCount % CHICKEN_WANDERS_EVERY == 1) {
                    peck(world, monster);
                }
            });
            Hexes.lay(monster, Hex.CRITTER, job, ticks, strength);
            if (monster instanceof Mob mob) {
                mob.setTarget(null);
            }
            job.alongside(SpellZone.show(level, ZoneKind.CHICKEN, monster.position(), spell.colour(), 1, ticks).following(monster));
        });
        return applicant.isPresent();
    }

    private static void peck(ServerLevel level, LivingEntity monster) {
        Show.sound(level, monster.position(), SoundEvents.EGG_THROW, 0.4F, 1.4F);
        if (monster instanceof PathfinderMob chicken) {
            Vec3 way = DefaultRandomPos.getPos(chicken, 5, 2);
            if (way != null) {
                chicken.getNavigation().moveTo(way.x, way.y, way.z, CHICKEN_WADDLES);
            }
        }
    }

    static boolean takeOver(ServerLevel level, ServerPlayer caster, SpellDef spell, SpellStrength strength) {
        Optional<Mob> hired = aimedAtNoBoss(caster, level, strength.range()).filter(Mob.class::isInstance).map(Mob.class::cast);
        hired.ifPresent(worker -> {
            int ticks = strength.powerTicks();
            SpellZone.of(level, caster, spell.id()).forEach(SpellZone::discard);
            employ(level, caster, worker, spell.id(), spell.colour(), ticks, strength);
        });
        return hired.isPresent();
    }

    static void hire(ServerLevel level, ServerPlayer employer, Mob worker, int colour, int ticks, int most) {
        List<SpellZone> staff = SpellZone.of(level, employer, STAFF);
        staff.stream().sorted(Comparator.comparingInt((SpellZone contract) -> contract.tickCount).reversed())
                .limit(Math.max(0, staff.size() - most + 1)).forEach(SpellZone::discard);
        employ(level, employer, worker, STAFF, colour, ticks, new SpellStrength(0, 0, 0, 0, 0, 0, 0));
    }

    private static void employ(ServerLevel level, ServerPlayer caster, Mob worker, String as, int colour, int ticks,
            SpellStrength strength) {
        SpellZone contract = SpellZone.show(level, ZoneKind.UNSEEN, caster.position(), colour, 1, ticks).castAs(as)
                .following(caster).acting(caster, (world, owner, zone) -> {
            if (!worker.isAlive()) {
                zone.discard();
            } else if (zone.tickCount % CONTRACT_LOOKS_EVERY == 1) {
                giveOrders(world, worker);
            }
        });
        Hexes.lay(worker, Hex.TURNED, contract, ticks, strength);
        contract.ending(zone -> {
            worker.setTarget(null);
            level.getEntitiesOfClass(Mob.class, worker.getBoundingBox().inflate(CONTRACT_REACH), rival -> rival.getTarget() == worker)
                    .forEach(rival -> rival.setTarget(null));
        });
        worker.setTarget(null);
        label(level, contract, Sign.HANDSHAKE, worker, ticks);
    }

    private static void giveOrders(ServerLevel level, Mob worker) {
        if (worker.getTarget() != null && worker.getTarget().isAlive() && Monsters.isMonster(worker.getTarget())) {
            return;
        }
        worker.setTarget(null);
        Targets.monstersInTheOpen(level, worker.getEyePosition(), CONTRACT_REACH).stream()
                .filter(rival -> rival != worker && !Hexes.isLeftAlone(rival))
                .min(Comparator.comparingDouble(worker::distanceToSqr)).ifPresent(worker::setTarget);
    }

    static boolean bookAGroup(ServerLevel level, ServerPlayer caster, SpellDef spell, SpellStrength strength) {
        Optional<LivingEntity> first = aimedAtNoBoss(caster, level, strength.range());
        if (first.isEmpty()) {
            return false;
        }
        LivingEntity leader = first.get();
        Vec3 at = Targets.middle(leader);
        List<LivingEntity> group = Targets.monstersInTheOpen(level, at, strength.radius()).stream()
                .filter(monster -> !Monsters.isBoss(monster)).sorted(Comparator.comparingDouble(leader::distanceToSqr))
                .limit(strength.count()).toList();
        if (group.size() < 2) {
            return false;
        }
        SpellZone.of(level, caster, spell.id()).forEach(SpellZone::discard);
        SpellZone booking = runner(level, caster, spell, strength.ticks()).acting(caster, (world, owner, zone) -> {});
        for (LivingEntity member : group) {
            Hexes.lay(member, Hex.LINKED, booking, strength.ticks(), strength);
            label(level, booking, Sign.CHAIN, member, strength.ticks());
            SpellZone.show(level, ZoneKind.ARC, at, spell.colour(), 0.08, 16).reaching(Targets.middle(member).subtract(at));
        }
        return true;
    }

    static void share(ServerLevel level, Hold booking, LivingEntity hurt, double harm) {
        Vec3 from = Targets.middle(hurt);
        for (LivingEntity member : Targets.monstersInTheOpen(level, from, GROUP_REACH)) {
            if (member != hurt && Hexes.on(member, Hex.LINKED).filter(hold -> hold.by() == booking.by()).isPresent()) {
                SpellZone.show(level, ZoneKind.ARC, from, booking.by().colour(), 0.06, 6).reaching(Targets.middle(member).subtract(from));
                SpellDamage.hurt(level, booking.by(), booking.by().caster(), member, SpellEffects.sharedHarm(booking.strength(), harm));
            }
        }
    }

    static boolean cough(ServerLevel level, ServerPlayer caster, SpellDef spell, SpellStrength strength) {
        Optional<LivingEntity> first = SpellDamage.aimedAt(caster, level, strength.range());
        first.ifPresent(patient -> {
            Map<LivingEntity, Integer> illUntil = new LinkedHashMap<>();
            SpellZone epidemic = runner(level, caster, spell, strength.ticks() * strength.count());
            infect(level, epidemic, illUntil, patient, strength);
            epidemic.acting(caster, (world, owner, zone) -> spread(world, owner, zone, illUntil, strength));
        });
        return first.isPresent();
    }

    private static void infect(ServerLevel level, SpellZone epidemic, Map<LivingEntity, Integer> illUntil, LivingEntity patient,
            SpellStrength strength) {
        illUntil.put(patient, epidemic.tickCount + strength.ticks());
        label(level, epidemic, Sign.COUGH, patient, strength.ticks());
    }

    private static void spread(ServerLevel level, ServerPlayer owner, SpellZone epidemic, Map<LivingEntity, Integer> illUntil,
            SpellStrength strength) {
        if (epidemic.tickCount % COUGH_EVERY != 0) {
            return;
        }
        List<LivingEntity> ill = illUntil.entrySet().stream()
                .filter(patient -> patient.getValue() >= epidemic.tickCount && patient.getKey().isAlive() && patient.getKey().level() == level)
                .map(Map.Entry::getKey).toList();
        if (ill.isEmpty()) {
            epidemic.discard();
            return;
        }
        for (LivingEntity patient : ill) {
            Vec3 mouth = Targets.middle(patient);
            for (LivingEntity near : Targets.monstersInTheOpen(level, mouth, COUGH_REACH)) {
                if (illUntil.size() < strength.count() && !illUntil.containsKey(near)) {
                    infect(level, epidemic, illUntil, near, strength);
                }
            }
            Show.puff(level, SpellShow.mote(epidemic.colour()), mouth, 10, 0.4, 0.04);
            SpellDamage.hurt(level, epidemic, owner, patient, strength.power());
        }
    }

    static boolean pitchAnElevator(ServerLevel level, ServerPlayer caster, SpellDef spell, SpellStrength strength) {
        Vec3 spot = SpellDamage.aimedAt(caster, level, strength.range()).map(Targets::middle)
                .orElseGet(() -> AreaSpells.aimedSpot(caster, strength.range()));
        List<LivingEntity> riders = new ArrayList<>(Targets.monstersInTheOpen(level, spot, strength.radius()));
        if (riders.isEmpty()) {
            return false;
        }
        int up = strength.ticks();
        for (LivingEntity rider : riders) {
            if (!Monsters.isBoss(rider)) {
                rider.addEffect(new MobEffectInstance(MobEffects.LEVITATION, up, 1, false, false), caster);
            }
        }
        SpellZone.show(level, ZoneKind.SEAL, AreaSpells.ground(caster, spot), spell.colour(), strength.radius(), up + 10);
        runner(level, caster, spell, up + LONGEST_FALL).acting(caster, (world, owner, zone) -> {
            if (zone.tickCount == up) {
                riders.forEach(rider -> {
                    rider.removeEffect(MobEffects.LEVITATION);
                    rider.resetFallDistance();
                    Targets.push(rider, new Vec3(0, CABLE_GOES, 0), strength.holdOn(Monsters.isBoss(rider)));
                });
            } else if (zone.tickCount > up) {
                riders.removeIf(rider -> arrives(world, owner, zone, rider, strength));
            }
        });
        return true;
    }

    private static boolean arrives(ServerLevel level, ServerPlayer owner, SpellZone zone, LivingEntity rider, SpellStrength strength) {
        if (rider.isAlive() && !rider.onGround() && zone.tickCount < zone.life()) {
            return false;
        }
        if (rider.isAlive()) {
            SpellDamage.hurt(level, zone, owner, rider, strength.power());
            Show.puff(level, ParticleTypes.CLOUD, rider.position(), 14, 0.4, 0.06);
            Show.sound(level, rider.position(), SoundEvents.PLAYER_BIG_FALL, 1, 0.8F);
        }
        return true;
    }

    static boolean changeChairs(ServerLevel level, ServerPlayer caster, SpellDef spell, SpellStrength strength) {
        Optional<LivingEntity> seated = aimedAtNoBoss(caster, level, strength.power())
                .filter(monster -> Territory.mayBeMovedTo(monster, caster.position())
                        && Spells.fits(level, caster, monster.position()) && Spells.fits(level, monster, caster.position()));
        seated.ifPresent(monster -> {
            Vec3 mine = caster.position();
            Vec3 theirs = monster.position();
            caster.stopRiding();
            caster.teleportTo(theirs.x, theirs.y, theirs.z);
            caster.resetFallDistance();
            monster.teleportTo(mine.x, mine.y, mine.z);
            monster.setDeltaMovement(Vec3.ZERO);
            SpellZone music = runner(level, caster, spell, TAKES_A_MOMENT).acting(caster, (world, owner, zone) -> {});
            Hexes.lay(monster, Hex.PAUSED, music, TAKES_A_MOMENT, strength);
            for (Vec3 chair : List.of(mine, theirs)) {
                SpellZone.show(level, ZoneKind.SEAL, chair, spell.colour(), 1.2, 16);
                Show.puff(level, ParticleTypes.NOTE, chair.add(0, 1.5, 0), 6, 0.4, 1);
            }
        });
        return seated.isPresent();
    }
}
