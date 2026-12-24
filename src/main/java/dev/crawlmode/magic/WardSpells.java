package dev.crawlmode.magic;

import dev.crawlmode.combat.Monsters;
import dev.crawlmode.combat.Show;
import dev.crawlmode.combat.Targets;
import dev.crawlmode.engine.magic.SpellDef;
import dev.crawlmode.engine.magic.SpellEffects;
import dev.crawlmode.engine.magic.SpellStrength;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;

final class WardSpells {
    private static final double RETURNED_FLIES = 40;
    private static final double POP_REACH = 3.5;
    private static final double POP_PUSH = 0.9;
    private static final double FORGOTTEN_WITHIN = 32;
    private static final int CUTS_EVERY = 10;
    private static final double SHEET_REACH = 0.4;
    private static final double AT_THE_CHEST = 1;

    private WardSpells() {}

    private static SpellZone around(ServerLevel level, ServerPlayer crawler, SpellDef spell, ZoneKind kind, double radius, int ticks) {
        SpellZone.of(level, crawler, spell.id()).forEach(SpellZone::discard);
        return SpellZone.show(level, kind, crawler.position(), spell.colour(), radius, ticks).castAs(spell.id()).following(crawler);
    }

    private static List<ServerPlayer> company(ServerLevel level, ServerPlayer caster, double radius) {
        return level.getPlayers(crawler -> crawler.isAlive() && !crawler.isSpectator() && crawler.distanceTo(caster) <= radius
                && (crawler == caster || Targets.isOpen(level, caster.getEyePosition(), crawler)));
    }

    static boolean refuseRefunds(ServerLevel level, ServerPlayer caster, SpellDef spell, SpellStrength strength) {
        around(level, caster, spell, ZoneKind.MIRRORS, strength.radius() / 2, strength.ticks()).counting(6)
                .acting(caster, (world, owner, zone) -> sendBack(world, owner, zone, strength));
        return true;
    }

    private static void sendBack(ServerLevel level, ServerPlayer owner, SpellZone zone, SpellStrength strength) {
        Vec3 chest = owner.position().add(0, AT_THE_CHEST, 0);
        for (Projectile missile : AreaSpells.hostileMissiles(level, chest, strength.radius())) {
            Vec3 at = missile.position();
            Vec3 way = Targets.middle(missile.getOwner()).subtract(at).normalize();
            missile.discard();
            SpellBolt.shoot(level, owner, zone.colour(), strength.power(), at, way, RETURNED_FLIES);
            Show.puff(level, SpellShow.mote(zone.colour()), at, 12, 0.1, 0.1);
            Show.sound(level, at, SoundEvents.SHIELD_BLOCK.value(), 0.8F, 1.6F);
        }
    }

    static boolean wrap(ServerLevel level, ServerPlayer caster, SpellDef spell, SpellStrength strength) {
        for (ServerPlayer crawler : company(level, caster, strength.radius())) {
            SpellZone wrapping = around(level, crawler, spell, ZoneKind.UNSEEN, 1, strength.ticks());
            float before = crawler.getAbsorptionAmount();
            AttributeInstance most = crawler.getAttribute(Attributes.MAX_ABSORPTION);
            Identifier id = Magic.id(spell.id());
            most.addOrUpdateTransientModifier(new AttributeModifier(id, strength.power(), AttributeModifier.Operation.ADD_VALUE));
            crawler.setAbsorptionAmount((float) (before + strength.power()));
            wrapping.ending(zone -> {
                most.removeModifier(id);
                crawler.setAbsorptionAmount(Math.min(before, crawler.getAbsorptionAmount()));
            }).acting(crawler, (world, wrapped, zone) -> {
                if (wrapped.getAbsorptionAmount() <= before) {
                    pop(world, wrapped, zone, strength);
                    zone.discard();
                } else if (zone.tickCount % 3 == 0) {
                    Show.puff(world, ParticleTypes.BUBBLE_POP, wrapped.position().add(0, 1, 0), 2, 0.45, 0.01);
                    Show.puff(world, SpellShow.mote(zone.colour()), wrapped.position().add(0, 1, 0), 1, 0.45, 0.01);
                }
            });
            Show.puff(level, ParticleTypes.BUBBLE_POP, crawler.position().add(0, 1, 0), 24, 0.5, 0.02);
        }
        return true;
    }

    private static void pop(ServerLevel level, ServerPlayer wrapped, SpellZone zone, SpellStrength strength) {
        Vec3 chest = wrapped.position().add(0, AT_THE_CHEST, 0);
        for (LivingEntity monster : Targets.monstersInTheOpen(level, chest, POP_REACH)) {
            Targets.push(monster, AreaSpells.outward(chest, monster).scale(POP_PUSH), strength.holdOn(Monsters.isBoss(monster)));
        }
        SpellZone.show(level, ZoneKind.SEAL, wrapped.position(), zone.colour(), POP_REACH, 12);
        Show.puff(level, SpellShow.mote(zone.colour()), chest, 40, 0.6, 0.2);
        Show.sound(level, chest, SoundEvents.BUBBLE_POP, 2, 0.6F);
    }

    static boolean cutAway(ServerLevel level, ServerPlayer caster, SpellDef spell, SpellStrength strength) {
        SpellZone advert = around(level, caster, spell, ZoneKind.UNSEEN, 1, strength.powerTicks());
        Hexes.lay(caster, Hex.VEILED, advert, strength.powerTicks(), strength);
        advert.ending(zone -> Show.puff(level, SpellShow.mote(spell.colour()), caster.position().add(0, 1, 0), 20, 0.4, 0.05))
                .acting(caster, (world, hidden, zone) -> {
                    forget(world, hidden);
                    if (zone.tickCount % 3 == 0) {
                        Show.puff(world, SpellShow.mote(zone.colour()), hidden.position().add(0, 0.9, 0), 2, 0.35, 0.01);
                    }
                });
        return true;
    }

    private static void forget(ServerLevel level, ServerPlayer hidden) {
        for (Mob monster : level.getEntitiesOfClass(Mob.class, hidden.getBoundingBox().inflate(FORGOTTEN_WITHIN), Monsters::isMonster)) {
            if (monster.getTarget() == hidden && !Monsters.isBoss(monster)) {
                monster.setTarget(null);
                monster.setLastHurtByMob(null);
                monster.getNavigation().stop();
            }
        }
    }

    static boolean stretch(ServerLevel level, ServerPlayer caster, SpellDef spell, SpellStrength strength) {
        Vec3 pin = caster.position();
        double health = caster.getHealth();
        SpellZone band = around(level, caster, spell, ZoneKind.UNSEEN, 1, strength.ticks());
        band.alongside(SpellZone.show(level, ZoneKind.SEAL, pin, spell.colour(), 1, strength.ticks()));
        band.acting(caster, (world, owner, zone) -> {
            if (zone.tickCount == zone.life()) {
                snapBack(world, owner, zone, pin, SpellEffects.givenBack(strength, health, owner.getHealth()));
            }
        });
        return true;
    }

    private static void snapBack(ServerLevel level, ServerPlayer owner, SpellZone band, Vec3 pin, double health) {
        Vec3 chest = new Vec3(0, AT_THE_CHEST, 0);
        if (Spells.fits(level, owner, pin)) {
            Show.line(level, SpellShow.mote(band.colour()), owner.position().add(chest), pin.add(chest), 0.35, 0.05);
            owner.stopRiding();
            owner.teleportTo(pin.x, pin.y, pin.z);
            owner.resetFallDistance();
        }
        owner.heal((float) health);
        SpellZone.show(level, ZoneKind.SEAL, owner.position(), band.colour(), 1.4, 16);
        Show.sound(level, owner.position(), SoundEvents.SLIME_BLOCK_BREAK, 1, 1.6F);
    }

    static boolean fileCuts(ServerLevel level, ServerPlayer caster, SpellDef spell, SpellStrength strength) {
        around(level, caster, spell, ZoneKind.PAPERS, strength.radius(), strength.ticks()).counting(strength.count())
                .acting(caster, (world, owner, zone) -> {
                    if (zone.tickCount % CUTS_EVERY != 0) {
                        return;
                    }
                    Vec3 chest = owner.position().add(0, AT_THE_CHEST, 0);
                    for (LivingEntity monster : Targets.monstersInTheOpen(world, chest, strength.radius() + SHEET_REACH)) {
                        SpellDamage.hurt(world, zone, owner, monster, strength.power());
                        Show.puff(world, ParticleTypes.SWEEP_ATTACK, Targets.middle(monster), 1, 0.1, 0);
                        Show.sound(world, monster.position(), SoundEvents.BOOK_PAGE_TURN, 1, 1.5F);
                    }
                });
        return true;
    }

    static boolean clearTheRecord(ServerLevel level, ServerPlayer caster, SpellDef spell, SpellStrength strength) {
        for (ServerPlayer crawler : company(level, caster, strength.radius())) {
            List.copyOf(crawler.getActiveEffects()).stream().map(MobEffectInstance::getEffect)
                    .filter(effect -> effect.value().getCategory() == MobEffectCategory.HARMFUL).forEach(crawler::removeEffect);
            SpellZone record = around(level, crawler, spell, ZoneKind.UNSEEN, 1, strength.powerTicks())
                    .acting(crawler, (world, clean, zone) -> {
                        clean.clearFire();
                        if (zone.tickCount % 6 == 0) {
                            Show.puff(world, SpellShow.mote(zone.colour()), clean.position().add(0, 1, 0), 2, 0.4, 0.01);
                        }
                    });
            Hexes.lay(crawler, Hex.SPOTLESS, record, strength.powerTicks(), strength);
            SpellZone.show(level, ZoneKind.BEAM, crawler.position(), spell.colour(), 0.7, 20);
        }
        return true;
    }
}
