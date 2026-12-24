package dev.crawlmode.creature;

import dev.crawlmode.engine.faction.Ability;
import dev.crawlmode.engine.faction.AppliedEffect;
import dev.crawlmode.magic.Hexes;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ServerExplosion;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

final class AbilityStrikes {
    private static final int DAZED = 9;

    private AbilityStrikes() {}

    static boolean hurt(ServerLevel level, LivingEntity attacker, LivingEntity victim, DamageSource source, Ability ability, double damage) {
        if (damage > 0 && victim.hurtServer(level, source, (float) damage)) {
            applyEffects(attacker, victim, ability);
            rust(victim, ability.specials().rust());
            return true;
        }
        return false;
    }

    private static void rust(LivingEntity victim, int wear) {
        if (wear > 0) {
            for (EquipmentSlot slot : EquipmentSlotGroup.ARMOR) {
                victim.getItemBySlot(slot).hurtAndBreak(wear, victim, slot);
            }
        }
    }

    static void push(ServerLevel level, Mob mob, Ability ability, LivingEntity victim, double damage, double strength) {
        if (hurt(level, mob, victim, level.damageSources().mobAttack(mob), ability, damage)) {
            victim.knockback(strength, mob.getX() - victim.getX(), mob.getZ() - victim.getZ(),
                    level.damageSources().mobAttack(mob), (float) damage);
        }
    }

    static Vec3 groundBelow(ServerLevel level, LivingEntity owner, Vec3 at, double deepest) {
        Vec3 from = at.add(0, 0.2, 0);
        return level.clip(new ClipContext(from, from.add(0, -deepest, 0), ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, owner)).getLocation();
    }

    static Optional<Holder.Reference<MobEffect>> effect(AppliedEffect effect) {
        return BuiltInRegistries.MOB_EFFECT.get(Identifier.parse(effect.effect()));
    }

    static void daze(LivingEntity who, int ticks) {
        who.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, ticks, DAZED));
        who.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, ticks, DAZED));
    }

    static void applyEffects(LivingEntity from, LivingEntity to, Ability ability) {
        for (AppliedEffect effect : ability.effects()) {
            effect(effect).ifPresent(holder ->
                    to.addEffect(new MobEffectInstance(holder, effect.ticks(), effect.level() - 1), from));
        }
    }

    static void blast(ServerLevel level, LivingEntity owner, Entity bomb, Vec3 centre, Ability ability) {
        for (LivingEntity victim : foesIn(level, owner, new AABB(centre, centre).inflate(ability.radius()))) {
            double distance = victim.getBoundingBox().distanceToSqr(centre);
            if (ServerExplosion.getSeenPercent(centre.add(0, 0.1, 0), victim) > 0) {
                hurt(level, owner, victim, level.damageSources().explosion(bomb, owner), ability,
                        ability.damageAt(Math.sqrt(distance)));
            }
        }
        particles(level, ability, centre.add(0, 0.3, 0), 40, ability.radius() / 3, 0.15);
        if (ability.explodes()) {
            level.sendParticles(ParticleTypes.EXPLOSION, centre.x, centre.y + 0.3, centre.z,
                    (int) Math.ceil(ability.radius()), ability.radius() / 3, 0.2, ability.radius() / 3, 0);
            level.playSound(null, centre.x, centre.y, centre.z, SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 0.8F, 1.4F);
        } else {
            level.playSound(null, centre.x, centre.y, centre.z, SoundEvents.SPLASH_POTION_BREAK, SoundSource.HOSTILE, 1, 1);
        }
    }

    static List<LivingEntity> foesIn(ServerLevel level, LivingEntity owner, AABB box) {
        return level.getEntitiesOfClass(LivingEntity.class, box,
                foe -> foe != owner && foe.isAlive() && !foe.isSpectator() && !Allegiance.sameFaction(owner, foe)
                        && Hexes.mayHarm(owner, foe));
    }

    static void particles(ServerLevel level, Ability ability, Vec3 at, int count, double spread, double speed) {
        if (BuiltInRegistries.PARTICLE_TYPE.getValue(Identifier.parse(ability.particle())) instanceof SimpleParticleType particle) {
            level.sendParticles(particle, at.x, at.y, at.z, count, spread, spread, spread, speed);
        }
    }
}
