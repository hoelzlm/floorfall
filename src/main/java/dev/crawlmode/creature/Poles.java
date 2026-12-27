package dev.crawlmode.creature;

import dev.crawlmode.engine.faction.Ability;
import dev.crawlmode.engine.works.Polarity;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

final class Poles extends Signature {
    private static final double BADGE = 0.8;
    private static final double THROWN_UP = 0.6;
    private static final double THROWN_OUT = 1.1;

    private final Map<UUID, Polarity.Pole> charges = new HashMap<>();
    private final Map<UUID, GroundMark> badges = new HashMap<>();
    private Polarity split;

    Poles(BossDriver boss, Ability ability) {
        super(boss, ability);
    }

    @Override
    void windUp(ServerLevel level, int tick) {
        if (tick == 0) {
            split = Polarity.of(boss.lair(), mob.getRandom()::nextInt);
            for (Polarity.Pole pole : Polarity.Pole.values()) {
                GroundMark.Form form = pole == Polarity.Pole.RED ? GroundMark.Form.RED_HALF : GroundMark.Form.BLUE_HALF;
                mark(GroundMark.half(level, form, split.half(pole), boss.floorHeight(), ability.windup()));
            }
        }
        for (LivingEntity crawler : foes(level)) {
            if (!charges.containsKey(crawler.getUUID())) {
                charge(level, crawler, ability.windup() - tick);
            }
            badges.get(crawler.getUUID()).setPos(boss.onFloor(crawler.position()));
        }
    }

    private void charge(ServerLevel level, LivingEntity crawler, int ticks) {
        Polarity.Pole pole = split.at(crawler.getX(), crawler.getZ());
        charges.put(crawler.getUUID(), pole);
        boolean red = pole == Polarity.Pole.RED;
        badges.put(crawler.getUUID(), mark(GroundMark.circle(level, red ? GroundMark.Form.RED_CHARGE : GroundMark.Form.BLUE_CHARGE,
                boss.onFloor(crawler.position()), BADGE, ticks)));
        if (crawler instanceof ServerPlayer player) {
            player.sendOverlayMessage(Component.translatable(red ? "crawlmode.boss.polarity.red" : "crawlmode.boss.polarity.blue")
                    .withStyle(red ? ChatFormatting.RED : ChatFormatting.BLUE));
        }
    }

    @Override
    void strike(ServerLevel level) {
        for (LivingEntity victim : foes(level)) {
            Polarity.Pole charge = charges.get(victim.getUUID());
            if (charge != null && split.hurls(charge, victim.getX(), victim.getZ()) && hurt(level, victim)) {
                hurl(victim, charge);
            }
        }
        for (Polarity.Pole pole : Polarity.Pole.values()) {
            var half = split.half(pole);
            Vec3 middle = new Vec3(half.x() + half.towardsX() * half.length() / 2, boss.floorHeight() + 0.5,
                    half.z() + half.towardsZ() * half.length() / 2);
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, middle.x, middle.y, middle.z, 120, 3, 0.5, 3, 0.3);
        }
        mob.playSound(SoundEvents.LIGHTNING_BOLT_IMPACT, 2, 1.6F);
        end(level);
    }

    private void hurl(LivingEntity victim, Polarity.Pole charge) {
        var half = split.half(charge);
        Vec3 out = new Vec3(victim.getX() - boss.lair().centreX(), 0, victim.getZ() - boss.lair().centreZ());
        Vec3 way = half.towardsX() == 0 ? new Vec3(Math.signum(out.x), 0, 0) : new Vec3(0, 0, Math.signum(out.z));
        victim.setDeltaMovement(way.scale(THROWN_OUT).add(0, THROWN_UP, 0));
        victim.syncVelocity = true;
    }
}
