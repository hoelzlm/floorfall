package dev.crawlmode.arms;

import dev.crawlmode.combat.Monsters;
import dev.crawlmode.combat.Show;
import dev.crawlmode.combat.Targets;
import dev.crawlmode.creature.CreatureCombat;
import dev.crawlmode.engine.Clock;
import dev.crawlmode.engine.arms.TrickAbility;
import dev.crawlmode.train.NightTrain;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

final class Tricks {
    private static final float DEADLY = 1.0e6F;
    private static final double CHEST_HIGH = 1.3;
    private static final double OFF_THE_WALL = 0.5;
    private static final double AIMED_AT = 0.4;
    private static final double DEEPEST = 6;
    private static final double SHORTEST_LINE = 2;
    private static final float SWAP_SPEED = 2.0F;
    private static final float[] NOTE_PITCHES = {0.5F, 0.75F, 1.0F, 1.5F};
    private static final String NOTE_SIGN = "\u266A ";

    record Beat(int note, long at, int ticksToNext) {}

    private Tricks() {}

    static void register() {
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post event) -> {
            if (event.getEntity() instanceof ServerPlayer crawler) {
                crawler.getExistingData(Arms.BEAT).filter(beat -> crawler.level().getGameTime() == beat.at() + beat.ticksToNext())
                        .ifPresent(beat -> Show.sound(crawler, SoundEvents.NOTE_BLOCK_HAT, 0.8F, 1.0F));
            }
        });
    }

    static Outcome perform(TrickAbility trick, ServerLevel level, ServerPlayer crawler, ItemStack stack) {
        return switch (trick) {
            case TrickAbility.Bowl bowl -> Outcome.of(bowl(bowl, level, crawler));
            case TrickAbility.Verdict verdict -> verdict(verdict, level, crawler);
            case TrickAbility.Hush hush -> Outcome.of(hush(hush, level, crawler));
            case TrickAbility.Updraft updraft -> updraft(updraft, level, crawler);
            case TrickAbility.Swap swap -> {
                Projectile.spawnProjectileFromRotation((l, owner, item) -> new SwapProjectile(level, owner, item, swap),
                        level, stack, crawler, 0.0F, SWAP_SPEED, 0.0F);
                Show.sound(crawler, SoundEvents.TRIDENT_THROW, 0.9F, 1.8F);
                yield Outcome.SPENT;
            }
            case TrickAbility.Recoil recoil -> recoil(recoil, level, crawler);
            case TrickAbility.Chord chord -> chord(chord, level, crawler);
            case TrickAbility.Dispatch dispatch -> dispatch(dispatch, level, crawler);
            case TrickAbility.Engulf engulf -> Outcome.of(engulf(engulf, level, crawler));
        };
    }

    private static boolean bowl(TrickAbility.Bowl bowl, ServerLevel level, ServerPlayer crawler) {
        Optional<LivingEntity> ball = WeaponAbilities.aimedAt(crawler, level, bowl.reach());
        ball.ifPresent(monster -> {
            WeaponAbilities.strike(level, monster, crawler, crawler, bowl.power());
            Flung.intoOthers(crawler, monster, TrickAbility.Bowl.SHOVE, bowl.pins());
            Show.puff(level, ParticleTypes.EXPLOSION, Targets.middle(monster), 1, 0, 0);
            Show.sound(crawler, SoundEvents.MACE_SMASH_AIR, 1.2F, 0.6F);
        });
        return ball.isPresent();
    }

    private static Outcome verdict(TrickAbility.Verdict verdict, ServerLevel level, ServerPlayer crawler) {
        Optional<LivingEntity> accused = WeaponAbilities.aimedAt(crawler, level, verdict.reach());
        if (accused.isEmpty()) {
            return Outcome.MISSED;
        }
        LivingEntity monster = accused.get();
        boolean last = verdict.isFinal(monster.getHealth() / monster.getMaxHealth(), Monsters.isBoss(monster));
        WeaponAbilities.strike(level, monster, crawler, crawler, last ? DEADLY : verdict.power());
        Vec3 head = monster.getEyePosition().add(0, 0.6, 0);
        Show.line(level, ParticleTypes.CRIT, head.add(0, 2, 0), head);
        Show.sound(monster, SoundEvents.ANVIL_LAND, 0.7F, last ? 0.5F : 1.1F);
        if (monster.isAlive()) {
            return Outcome.SPENT;
        }
        Show.puff(level, ParticleTypes.SOUL, head, 12, 0.3, 0.05);
        crawler.sendOverlayMessage(Component.translatable("message.crawlmode.next_case"));
        return Outcome.READY_AGAIN;
    }

    private static boolean hush(TrickAbility.Hush hush, ServerLevel level, ServerPlayer crawler) {
        Optional<LivingEntity> target = WeaponAbilities.aimedAt(crawler, level, hush.reach());
        target.ifPresent(monster -> {
            WeaponAbilities.strike(level, monster, crawler, crawler, hush.power());
            Vec3 tip = Targets.middle(monster);
            Show.line(level, ParticleTypes.CRIT, WeaponAbilities.muzzle(crawler), tip);
            if (monster instanceof Mob mob && CreatureCombat.hush(mob, Clock.ticks(hush.seconds()))) {
                Show.puff(level, ParticleTypes.SMOKE, monster.getEyePosition(), 12, 0.2, 0.02);
                Show.sound(monster, SoundEvents.FIRE_EXTINGUISH, 0.6F, 1.6F);
            }
            Show.sound(monster, SoundEvents.LEAD_BREAK, 1.4F, 1.6F);
            Show.sound(monster, SoundEvents.FIREWORK_ROCKET_BLAST, 0.7F, 1.9F);
        });
        return target.isPresent();
    }

    private static Outcome updraft(TrickAbility.Updraft updraft, ServerLevel level, ServerPlayer crawler) {
        for (LivingEntity monster : Targets.monstersSeen(crawler, level, updraft.reach())) {
            WeaponAbilities.strike(level, monster, crawler, crawler, updraft.power());
            Targets.push(monster, monster.position().subtract(crawler.position()), TrickAbility.Updraft.SHOVE);
        }
        Vec3 before = crawler.getDeltaMovement();
        crawler.setDeltaMovement(before.x, TrickAbility.Updraft.LIFT, before.z);
        crawler.syncVelocity = true;
        crawler.resetFallDistance();
        crawler.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, Clock.ticks(updraft.seconds()), 0, false, false, true));
        Vec3 ground = crawler.position().add(0, 0.2, 0);
        Show.ring(level, ParticleTypes.CLOUD, ground, 1.2);
        Show.ring(level, ParticleTypes.SPLASH, ground, updraft.reach());
        Show.puff(level, ParticleTypes.GUST, ground.add(0, 0.6, 0), 1, 0, 0);
        Show.sound(crawler, SoundEvents.WIND_CHARGE_BURST, 1.0F, 1.1F);
        return Outcome.SPENT;
    }

    private static Outcome recoil(TrickAbility.Recoil recoil, ServerLevel level, ServerPlayer crawler) {
        for (LivingEntity monster : Targets.monstersAhead(crawler, level, recoil.reach())) {
            double distance = Targets.distance(monster, crawler.getEyePosition());
            WeaponAbilities.strike(level, monster, crawler, crawler, recoil.damageAt(distance));
            Targets.push(monster, monster.position().subtract(crawler.position()), TrickAbility.Recoil.SHOVE);
        }
        Vec3 back = Vec3.directionFromRotation(0, crawler.getYRot()).scale(-recoil.kick());
        crawler.setDeltaMovement(back.x, TrickAbility.Recoil.LIFT, back.z);
        crawler.syncVelocity = true;
        Vec3 muzzle = WeaponAbilities.muzzle(crawler);
        Show.puff(level, ParticleTypes.EXPLOSION, muzzle, 1, 0, 0);
        for (int i = 0; i < 40; i++) {
            Vec3 spread = new Vec3(crawler.getRandom().triangle(0, 0.5), crawler.getRandom().triangle(0, 0.4), crawler.getRandom().triangle(0, 0.5));
            Show.drift(level, i % 3 == 0 ? ParticleTypes.FLAME : ParticleTypes.POOF, muzzle, crawler.getLookAngle().add(spread).scale(0.5));
        }
        Show.sound(crawler, SoundEvents.GENERIC_EXPLODE, 0.7F, 1.4F);
        return Outcome.SPENT;
    }

    private static Outcome dispatch(TrickAbility.Dispatch dispatch, ServerLevel level, ServerPlayer crawler) {
        Vec3 ahead = Vec3.directionFromRotation(0, crawler.getYRot());
        Vec3 from = crawler.position().add(0, CHEST_HIGH, 0);
        double way = Targets.untilBlocked(crawler, from, from.add(ahead.scale(dispatch.reach()))).distanceTo(from);
        if (way < SHORTEST_LINE) {
            return Outcome.MISSED;
        }
        NightTrain.call(level, crawler.position(), crawler.getYRot(), way, TrickAbility.Dispatch.HALF_WIDTH, monster -> {
            WeaponAbilities.strike(level, monster, crawler, crawler, dispatch.power());
            Targets.push(monster, ahead, TrickAbility.Dispatch.SHOVE);
            Show.puff(level, ParticleTypes.CLOUD, Targets.middle(monster), 10, 0.3, 0.1);
            Show.sound(monster, SoundEvents.IRON_GOLEM_DAMAGE, 1.0F, 0.6F);
        });
        Show.sound(crawler, SoundEvents.BELL_BLOCK, 1.0F, 1.6F);
        return Outcome.SPENT;
    }

    private static boolean engulf(TrickAbility.Engulf engulf, ServerLevel level, ServerPlayer crawler) {
        Vec3 eye = crawler.getEyePosition();
        Vec3 look = crawler.getLookAngle();
        Vec3 hit = Targets.untilBlocked(crawler, eye, eye.add(look.scale(engulf.reach())));
        Vec3 aimed = Targets.monstersBetween(level, eye, hit, AIMED_AT).stream().min(Comparator.comparingDouble(crawler::distanceToSqr))
                .map(Targets::middle).orElse(hit.subtract(look.scale(OFF_THE_WALL)));
        Vec3 throat = Targets.untilBlocked(crawler, aimed, aimed.subtract(0, DEEPEST, 0)).add(0, OFF_THE_WALL, 0);
        List<LivingEntity> sinking = Targets.monstersInTheOpen(level, throat, engulf.width());
        for (LivingEntity monster : sinking) {
            WeaponAbilities.strike(level, monster, crawler, crawler, engulf.power());
            Vec3 inwards = throat.subtract(monster.position());
            Targets.push(monster, inwards, engulf.pull(inwards.horizontalDistance()));
            if (!Monsters.isBoss(monster)) {
                monster.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, Clock.ticks(engulf.seconds()), TrickAbility.Engulf.SLOWNESS_LEVEL - 1));
            }
        }
        for (double radius = engulf.width(); radius > 0; radius -= 1) {
            Show.ring(level, new BlockParticleOption(ParticleTypes.BLOCK, Blocks.GRAVEL.defaultBlockState()), throat, radius);
        }
        Show.puff(level, ParticleTypes.DUST_PLUME, throat, 25, 0.5, 0.02);
        Show.sound(level, throat, SoundEvents.ROOTED_DIRT_BREAK, 2.0F, 0.5F);
        Show.sound(crawler, SoundEvents.ROOTED_DIRT_BREAK, 1.2F, 0.6F);
        return !sinking.isEmpty();
    }

    private static Outcome chord(TrickAbility.Chord chord, ServerLevel level, ServerPlayer crawler) {
        long now = level.getGameTime();
        Optional<Beat> before = crawler.getExistingData(Arms.BEAT);
        int note = chord.note(before.map(Beat::note).orElse(TrickAbility.Chord.WRONG), now - before.map(Beat::at).orElse(now));
        Show.sound(crawler, SoundEvents.NOTE_BLOCK_GUITAR, 1.5F, NOTE_PITCHES[note]);
        if (chord.endsWith(note)) {
            crawler.removeData(Arms.BEAT);
        } else {
            crawler.setData(Arms.BEAT, new Beat(note, now, Clock.ticks(chord.beat())));
        }
        if (note == TrickAbility.Chord.WRONG) {
            Show.sound(crawler, SoundEvents.NOTE_BLOCK_DIDGERIDOO, 1.5F, 0.5F);
            crawler.sendOverlayMessage(Component.translatable("message.crawlmode.wrong_note"));
            return Outcome.SPENT;
        }
        crawler.sendOverlayMessage(Component.literal(NOTE_SIGN.repeat(note).trim()));
        for (LivingEntity monster : Targets.monstersSeen(crawler, level, chord.radius(note))) {
            WeaponAbilities.strike(level, monster, crawler, crawler, chord.damage(note));
            if (note == TrickAbility.Chord.NOTES) {
                Targets.push(monster, monster.position().subtract(crawler.position()), TrickAbility.Chord.SHOVE);
            }
        }
        Vec3 stage = crawler.position().add(0, 0.8, 0);
        Show.ring(level, ParticleTypes.NOTE, stage, chord.radius(note));
        if (note < TrickAbility.Chord.NOTES) {
            return Outcome.READY_AGAIN;
        }
        Show.ring(level, ParticleTypes.ELECTRIC_SPARK, stage, chord.reach() * 0.8);
        Show.sound(crawler, SoundEvents.LIGHTNING_BOLT_IMPACT, 0.6F, 1.5F);
        return Outcome.SPENT;
    }
}
