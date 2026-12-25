package dev.crawlmode.arms;

import dev.crawlmode.combat.Show;
import dev.crawlmode.combat.Targets;
import dev.crawlmode.engine.Clock;
import dev.crawlmode.engine.arms.Aim;
import dev.crawlmode.engine.arms.ColdAbility;
import dev.crawlmode.engine.arms.FinaleAbility;
import dev.crawlmode.engine.arms.GardenAbility;
import dev.crawlmode.engine.arms.HeldAbility;
import dev.crawlmode.engine.arms.LastingAbility;
import dev.crawlmode.engine.arms.Sight;
import dev.crawlmode.engine.arms.StageAbility;
import dev.crawlmode.engine.arms.TrickAbility;
import dev.crawlmode.engine.arms.WeaponAbility;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

final class WeaponAbilities {
    private static final double LUNGE_SPEED_PER_BLOCK = 0.28;
    private static final double LUNGE_LIFT = 0.15;
    private static final double MUZZLE_BELOW_THE_EYE = 0.3;
    private static final double MUZZLE_AHEAD = 1.2;
    private static final int FROST_FLAKES = 90;
    private static final float HOOK_SPEED = 2.2F;
    private static final float BOOMERANG_SPEED = 1.3F;
    private static final float PEARL_SPEED = 1.2F;
    private static final float COIN_SPEED = 1.8F;
    private static final float COIN_SPREAD = 9.0F;

    private WeaponAbilities() {}

    static Outcome perform(WeaponAbility ability, ServerLevel level, ServerPlayer crawler, ItemStack stack) {
        return switch (ability) {
            case HeldAbility held -> throw new IllegalArgumentException("held, not performed at once: " + held);
            case TrickAbility trick -> Tricks.perform(trick, level, crawler, stack);
            case FinaleAbility finale -> Outcome.of(FinaleArms.perform(finale, level, crawler));
            case ColdAbility cold -> Outcome.of(ColdArms.perform(cold, level, crawler));
            case LastingAbility lasting -> LastingAbilities.perform(lasting, level, crawler, stack);
            case GardenAbility garden -> Outcome.of(GardenArms.perform(garden, level, crawler));
            case StageAbility stage -> Outcome.of(StageArms.perform(stage, level, crawler));
            case WeaponAbility.Slam slam -> Outcome.of(slam(slam, level, crawler));
            case WeaponAbility.Lunge lunge -> Outcome.of(lunge(lunge, level, crawler));
            case WeaponAbility.Reap reap -> Outcome.of(reap(reap, level, crawler));
            case WeaponAbility.Vent vent -> Outcome.of(vent(vent, level, crawler, stack));
            case WeaponAbility.Chain chain -> Outcome.of(chain(chain, level, crawler));
            case WeaponAbility.Frost frost -> Outcome.of(frost(frost, level, crawler));
            case WeaponAbility.Hook hook -> {
                Projectile.spawnProjectileFromRotation((l, owner, item) -> new HookProjectile(level, owner, hook),
                        level, stack, crawler, 0.0F, HOOK_SPEED, 0.0F);
                Show.sound(crawler, SoundEvents.FISHING_BOBBER_THROW, 1.0F, 0.6F);
                yield Outcome.SPENT;
            }
            case WeaponAbility.Boomerang boomerang -> {
                Projectile.spawnProjectileFromRotation((l, owner, item) -> new BoomerangProjectile(level, owner, item, boomerang),
                        level, stack, crawler, 0.0F, BOOMERANG_SPEED, 0.0F);
                Show.sound(crawler, SoundEvents.TRIDENT_THROW, 1.0F, 1.4F);
                yield Outcome.SPENT;
            }
            case WeaponAbility.Ricochet ricochet -> {
                Projectile.spawnProjectileFromRotation((l, owner, item) -> new RicochetProjectile(level, owner, ricochet),
                        level, stack, crawler, 0.0F, PEARL_SPEED, 0.0F);
                Show.sound(crawler, SoundEvents.AMETHYST_BLOCK_HIT, 1.0F, 0.8F);
                yield Outcome.SPENT;
            }
            case WeaponAbility.Scatter scatter -> {
                for (int i = 0; i < scatter.pieces(); i++) {
                    Projectile.spawnProjectileFromRotation((l, owner, item) -> new CoinProjectile(level, owner, scatter),
                            level, stack, crawler, 0.0F, COIN_SPEED, COIN_SPREAD);
                }
                Show.sound(crawler, SoundEvents.CHAIN_BREAK, 1.0F, 1.8F);
                yield Outcome.SPENT;
            }
        };
    }

    static Optional<LivingEntity> aimedAt(ServerPlayer crawler, ServerLevel level, double reach) {
        return Targets.aimedAt(crawler, Targets.monstersSeen(crawler, level, reach), reach, Sight.WEAPON);
    }

    static Vec3 muzzle(LivingEntity crawler) {
        return crawler.getEyePosition().add(0, -MUZZLE_BELOW_THE_EYE, 0).add(crawler.getLookAngle().scale(MUZZLE_AHEAD));
    }

    static boolean strike(ServerLevel level, LivingEntity monster, Entity direct, Entity crawler, double damage) {
        return monster.hurtServer(level, level.damageSources().source(Arms.SIGNATURE_DAMAGE, direct, crawler), (float) damage);
    }

    private static boolean slam(WeaponAbility.Slam slam, ServerLevel level, ServerPlayer crawler) {
        for (LivingEntity monster : Targets.monstersSeen(crawler, level, slam.reach())) {
            strike(level, monster, crawler, crawler, slam.power());
            Targets.push(monster, monster.position().subtract(crawler.position()), WeaponAbility.Slam.SHOVE);
        }
        Vec3 ground = crawler.position().add(0, 0.15, 0);
        for (double radius = 1.5; radius <= slam.reach(); radius += 1.5) {
            Show.ring(level, new BlockParticleOption(ParticleTypes.BLOCK, Blocks.STONE.defaultBlockState()), ground, radius);
        }
        Show.ring(level, ParticleTypes.CRIT, ground.add(0, 0.2, 0), slam.reach());
        Show.puff(level, ParticleTypes.EXPLOSION, ground, 1, 0, 0);
        Show.sound(crawler, SoundEvents.BELL_BLOCK, 1.5F, 0.6F);
        Show.sound(crawler, SoundEvents.MACE_SMASH_GROUND_HEAVY, 1.0F, 0.8F);
        return true;
    }

    private static boolean lunge(WeaponAbility.Lunge lunge, ServerLevel level, ServerPlayer crawler) {
        Vec3 ahead = Vec3.directionFromRotation(0, crawler.getYRot());
        Vec3 path = ahead.scale(lunge.reach());
        for (LivingEntity monster : Targets.monstersAlong(level, crawler, path, WeaponAbility.Lunge.MARGIN)) {
            strike(level, monster, crawler, crawler, lunge.power());
            Show.puff(level, ParticleTypes.CRIT, monster.getBoundingBox().getCenter(), 12, 0.3, 0.2);
        }
        Vec3 from = crawler.getBoundingBox().getCenter();
        Show.line(level, ParticleTypes.CLOUD, from, from.add(path.scale(0.5)));
        Show.puff(level, ParticleTypes.SWEEP_ATTACK, from.add(ahead.scale(1.5)), 1, 0, 0);
        crawler.setDeltaMovement(ahead.scale(lunge.reach() * LUNGE_SPEED_PER_BLOCK).add(0, LUNGE_LIFT, 0));
        crawler.syncVelocity = true;
        Show.sound(crawler, SoundEvents.TRIDENT_RIPTIDE_1, 0.7F, 1.5F);
        return true;
    }

    private static boolean reap(WeaponAbility.Reap reap, ServerLevel level, ServerPlayer crawler) {
        int struck = 0;
        Vec3 heart = crawler.getBoundingBox().getCenter();
        for (LivingEntity monster : Targets.monstersSeen(crawler, level, reap.reach())) {
            if (strike(level, monster, crawler, crawler, reap.power())) {
                struck++;
                Show.line(level, ParticleTypes.SOUL, monster.getBoundingBox().getCenter(), heart);
            }
        }
        crawler.heal((float) reap.healed(struck));
        for (int quarter = 0; quarter < 8; quarter++) {
            Vec3 edge = Vec3.directionFromRotation(0, crawler.getYRot() + quarter * 45).scale(reap.reach() * 0.6);
            Show.puff(level, ParticleTypes.SWEEP_ATTACK, heart.add(edge), 1, 0, 0);
        }
        Show.sound(crawler, SoundEvents.PLAYER_ATTACK_SWEEP, 1.2F, 0.5F);
        Show.sound(crawler, SoundEvents.SOUL_ESCAPE, 1.5F, 0.8F);
        return true;
    }

    private static boolean vent(WeaponAbility.Vent vent, ServerLevel level, ServerPlayer crawler, ItemStack stack) {
        int grudges = stack.getOrDefault(Arms.GRUDGES.get(), 0);
        Optional<LivingEntity> target = aimedAt(crawler, level, vent.reach());
        if (grudges == 0 || target.isEmpty()) {
            return false;
        }
        strike(level, target.get(), crawler, crawler, vent.blow(grudges));
        stack.set(Arms.GRUDGES.get(), 0);
        Vec3 wound = target.get().getBoundingBox().getCenter();
        Show.puff(level, ParticleTypes.ANGRY_VILLAGER, wound, grudges, 0.4, 0);
        Show.puff(level, ParticleTypes.CRIT, wound, 10 * grudges, 0.4, 0.5);
        Show.sound(crawler, SoundEvents.RAVAGER_ROAR, 0.8F, 1.3F);
        Show.sound(crawler, SoundEvents.PLAYER_ATTACK_CRIT, 1.0F, 0.6F);
        return true;
    }

    private static boolean chain(WeaponAbility.Chain chain, ServerLevel level, ServerPlayer crawler) {
        Optional<LivingEntity> aimed = aimedAt(crawler, level, chain.reach());
        if (aimed.isEmpty()) {
            return false;
        }
        LivingEntity first = aimed.get();
        List<LivingEntity> monsters = Stream.concat(Stream.of(first),
                Targets.monstersSeen(first, level, chain.jump() * chain.most()).stream().filter(m -> m != first)).toList();
        Vec3 from = muzzle(crawler);
        for (int index : Aim.chain(monsters.stream().map(Targets::centre).toList(), 0, chain.jump(), chain.most())) {
            LivingEntity monster = monsters.get(index);
            Vec3 to = monster.getBoundingBox().getCenter();
            Show.line(level, ParticleTypes.ELECTRIC_SPARK, from, to);
            strike(level, monster, crawler, crawler, chain.power());
            from = to;
        }
        Show.sound(crawler, SoundEvents.LIGHTNING_BOLT_IMPACT, 0.5F, 1.8F);
        return true;
    }

    private static boolean frost(WeaponAbility.Frost frost, ServerLevel level, ServerPlayer crawler) {
        int ticks = Clock.ticks(frost.seconds());
        for (LivingEntity monster : Targets.monstersAhead(crawler, level, frost.reach())) {
            strike(level, monster, crawler, crawler, frost.power());
            monster.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, ticks, WeaponAbility.Frost.SLOWNESS_LEVEL - 1), crawler);
            Show.puff(level, ParticleTypes.SNOWFLAKE, monster.getBoundingBox().getCenter(), 15, 0.4, 0.05);
        }
        Vec3 mouth = muzzle(crawler);
        for (int i = 0; i < FROST_FLAKES; i++) {
            Vec3 flight = crawler.getLookAngle().add(crawler.getRandom().triangle(0, 0.6),
                    crawler.getRandom().triangle(0, 0.35), crawler.getRandom().triangle(0, 0.6)).scale(0.6);
            level.sendParticles(ParticleTypes.SNOWFLAKE, mouth.x, mouth.y, mouth.z, 0, flight.x, flight.y, flight.z, 1);
        }
        Show.sound(crawler, SoundEvents.PLAYER_HURT_FREEZE, 1.0F, 0.6F);
        Show.sound(crawler, SoundEvents.POWDER_SNOW_BREAK, 1.2F, 0.5F);
        return true;
    }
}
