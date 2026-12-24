package dev.crawlmode.arms;

import dev.crawlmode.combat.Monsters;
import dev.crawlmode.combat.Show;
import dev.crawlmode.combat.Targets;
import dev.crawlmode.engine.Clock;
import dev.crawlmode.engine.arms.HeldAbility;
import dev.crawlmode.engine.arms.Turns;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

final class HeldAbilities {
    private static final DustParticleOptions LIGHT = new DustParticleOptions(0xFFF2B0, 0.9F);
    private static final double LIGHT_STEP = 0.6;
    private static final int LIGHT_EVERY = 2;

    static final class Grip {
        private final Turns turns = new Turns(HeldAbility.Brace.PAUSE_TICKS);
        private int lit;
        private int streak;
        private boolean parried;

        private int streakOn(LivingEntity monster) {
            streak = lit == monster.getId() ? streak + 1 : 0;
            lit = monster.getId();
            return streak;
        }

        private void lose() {
            lit = 0;
        }
    }

    private HeldAbilities() {}

    static void register() {
        NeoForge.EVENT_BUS.addListener(HeldAbilities::parry);
    }

    static void begin(HeldAbility held, ServerLevel level, ServerPlayer crawler, ItemStack stack) {
        crawler.setData(Arms.GRIP, new Grip());
        switch (held) {
            case HeldAbility.Brace brace -> Show.sound(crawler, SoundEvents.TRIDENT_RETURN, 0.8F, 0.7F);
            case HeldAbility.Parry parry -> Show.sound(crawler, SoundEvents.ARMOR_EQUIP_IRON, 1.0F, 1.5F);
            case HeldAbility.Evict evict -> Show.sound(crawler, SoundEvents.WOODEN_DOOR_CLOSE, 0.8F, 0.8F);
            case HeldAbility.Beam beam -> Show.sound(crawler, SoundEvents.BEACON_ACTIVATE, 0.7F, 1.8F);
            case HeldAbility.YoYo yoyo -> {
                level.addFreshEntity(new YoYoProjectile(level, crawler, stack, yoyo));
                Show.sound(crawler, SoundEvents.FISHING_BOBBER_THROW, 1.0F, 1.4F);
            }
        }
    }

    static void tick(HeldAbility held, ServerLevel level, ServerPlayer crawler, int heldTicks) {
        switch (held) {
            case HeldAbility.Brace brace -> brace(brace, level, crawler);
            case HeldAbility.Beam beam -> beam(beam, level, crawler, heldTicks);
            case HeldAbility.Parry parry -> {}
            case HeldAbility.Evict evict -> {}
            case HeldAbility.YoYo yoyo -> {}
        }
    }

    static boolean end(HeldAbility held, ServerLevel level, ServerPlayer crawler) {
        return held instanceof HeldAbility.Evict evict ? evict(evict, level, crawler) : true;
    }

    static int cooldownTicks(HeldAbility held, ServerPlayer crawler, int ordinary) {
        return held instanceof HeldAbility.Parry parry
                ? parry.cooldownTicks(ordinary, crawler.getExistingData(Arms.GRIP).filter(grip -> grip.parried).isPresent())
                : ordinary;
    }

    private static void brace(HeldAbility.Brace brace, ServerLevel level, ServerPlayer crawler) {
        Turns turns = crawler.getData(Arms.GRIP).turns;
        for (LivingEntity monster : Targets.monstersAhead(crawler, level, brace.reach())) {
            if (turns.take(monster.getId(), level.getGameTime())) {
                WeaponAbilities.strike(level, monster, crawler, crawler, brace.power());
                Targets.push(monster, monster.position().subtract(crawler.position()), HeldAbility.Brace.SHOVE);
                Show.line(level, ParticleTypes.CRIT, WeaponAbilities.muzzle(crawler), Targets.middle(monster));
                Show.sound(monster, SoundEvents.TRIDENT_HIT, 0.9F, 1.2F);
            }
        }
    }

    private static void beam(HeldAbility.Beam beam, ServerLevel level, ServerPlayer crawler, int heldTicks) {
        Optional<LivingEntity> target = WeaponAbilities.aimedAt(crawler, level, beam.reach());
        if (heldTicks % LIGHT_EVERY == 0) {
            Vec3 eye = crawler.getEyePosition();
            Vec3 end = target.map(Targets::middle)
                    .orElseGet(() -> Targets.untilBlocked(crawler, eye, eye.add(crawler.getLookAngle().scale(beam.reach()))));
            Show.line(level, LIGHT, WeaponAbilities.muzzle(crawler), end, LIGHT_STEP, 0.02);
        }
        if (heldTicks % HeldAbility.Beam.EVERY_TICKS != 0) {
            return;
        }
        Grip grip = crawler.getData(Arms.GRIP);
        target.ifPresentOrElse(monster -> {
            int streak = grip.streakOn(monster);
            WeaponAbilities.strike(level, monster, crawler, crawler, beam.blow(streak));
            Show.puff(level, ParticleTypes.END_ROD, Targets.middle(monster), 3 + 2 * streak, 0.3, 0.05);
            Show.sound(monster, SoundEvents.NOTE_BLOCK_BIT, 0.6F, 0.6F + 0.15F * streak);
        }, grip::lose);
    }

    private static boolean evict(HeldAbility.Evict evict, ServerLevel level, ServerPlayer crawler) {
        List<LivingEntity> monsters = Targets.monstersAhead(crawler, level, evict.reach());
        for (LivingEntity monster : monsters) {
            WeaponAbilities.strike(level, monster, crawler, crawler, evict.power());
            Flung.againstWalls(crawler, monster, HeldAbility.Evict.SHOVE, evict.crash());
        }
        if (!monsters.isEmpty()) {
            Vec3 door = crawler.getEyePosition().add(crawler.getLookAngle().scale(1.5));
            Show.puff(level, ParticleTypes.SWEEP_ATTACK, door, 3, 0.4, 0);
            Show.puff(level, ParticleTypes.CLOUD, door, 14, 0.5, 0.15);
            Show.sound(crawler, SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR, 0.8F, 0.8F);
            Show.sound(crawler, SoundEvents.PLAYER_ATTACK_KNOCKBACK, 1.2F, 0.6F);
        }
        return !monsters.isEmpty();
    }

    private static void parry(LivingIncomingDamageEvent event) {
        DamageSource source = event.getSource();
        if (!(event.getEntity() instanceof ServerPlayer crawler) || !crawler.isUsingItem()
                || !(SignatureWeaponItem.abilityOf(crawler.getUseItem()) instanceof HeldAbility.Parry parry)
                || !(source.getEntity() instanceof LivingEntity attacker) || !Monsters.isMonster(attacker)
                || source.is(DamageTypeTags.BYPASSES_SHIELD) || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)
                || !isAhead(crawler, source)) {
            return;
        }
        event.setCanceled(true);
        crawler.getData(Arms.GRIP).parried = true;
        ServerLevel level = crawler.level();
        Vec3 palm = crawler.getEyePosition().add(crawler.getLookAngle());
        Show.puff(level, ColorParticleOption.create(ParticleTypes.FLASH, 0xFFFFFFFF), palm, 1, 0, 0);
        Show.puff(level, ParticleTypes.CRIT, palm, 15, 0.2, 0.4);
        Show.sound(crawler, SoundEvents.SHIELD_BLOCK, 1.0F, 1.6F);
        if (crawler.hasLineOfSight(attacker)) {
            WeaponAbilities.strike(level, attacker, crawler, crawler, parry.blow(event.getAmount()));
            if (!Monsters.isBoss(attacker)) {
                int ticks = Clock.ticks(parry.stun());
                attacker.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, ticks, HeldAbility.Parry.SLOWNESS_LEVEL - 1), crawler);
                attacker.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, ticks, HeldAbility.Parry.WEAKNESS_LEVEL - 1), crawler);
            }
        }
    }

    private static boolean isAhead(ServerPlayer crawler, DamageSource source) {
        Vec3 from = source.getSourcePosition();
        Vec3 look = Vec3.directionFromRotation(0, crawler.getYHeadRot());
        return from != null && from.subtract(crawler.position()).multiply(1, 0, 1).dot(look) > 0;
    }
}
