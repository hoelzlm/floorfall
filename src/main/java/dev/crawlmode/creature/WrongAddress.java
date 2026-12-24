package dev.crawlmode.creature;

import dev.crawlmode.combat.Targets;
import dev.crawlmode.engine.cold.Misdelivery;
import dev.crawlmode.engine.faction.Ability;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.Vec3;

final class WrongAddress extends Signature {
    private static final int NOTICE = 26;
    private static final double DROPS_FROM = 9;
    private static final double CRATE = 1.1;
    private static final double PUSH = 0.6;

    private record Drop(Vec3 place, double height, ColdProp crate, int sentAt) {}

    private final List<Drop> drops = new ArrayList<>();
    private Misdelivery round;

    WrongAddress(BossDriver boss, Ability ability) {
        super(boss, ability);
    }

    @Override
    void windUp(ServerLevel level, int tick) {
        if (tick == 0) {
            round = Misdelivery.within(ability.active() - 1, ability.specials().count(), NOTICE);
            for (LivingEntity crawler : foes(level)) {
                if (crawler instanceof ServerPlayer player) {
                    player.sendOverlayMessage(Component.translatable("crawlmode.floor_7.notice.delivery")
                            .withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
                }
            }
        }
    }

    @Override
    boolean turnsWithItsTarget() {
        return true;
    }

    @Override
    void strike(ServerLevel level) {
        sustain(level, 0);
    }

    @Override
    void sustain(ServerLevel level, int tick) {
        round.addressedAt(tick).ifPresent(parcel -> address(level, parcel, tick));
        for (Drop drop : drops) {
            double share = (double) (tick - drop.sentAt()) / round.notice();
            drop.crate().moveTo(drop.place().add(0, drop.height() * (1 - share * share), 0), CRATE, 0);
        }
        if (round.landsAt(tick).isPresent() && !drops.isEmpty()) {
            land(level, drops.removeFirst());
        }
    }

    private void address(ServerLevel level, int parcel, int tick) {
        List<LivingEntity> crawlers = foes(level).stream().filter(ServerPlayer.class::isInstance).toList();
        Vec3 place = boss.onFloor(crawlers.isEmpty() ? aim() : crawlers.get(parcel % crawlers.size()).position());
        Vec3 sky = place.add(0, DROPS_FROM, 0);
        double height = level.clip(new ClipContext(place.add(0, 1, 0), sky, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mob))
                .getLocation().y - place.y - CRATE;
        mark(GroundMark.circle(level, GroundMark.Form.CIRCLE, place, ability.radius(), round.notice()));
        drops.add(new Drop(place, Math.max(1, height), ColdProp.show(level, ColdProp.Form.CRATE, place.add(0, height, 0), CRATE, 0), tick));
        mob.playSound(SoundEvents.CROSSBOW_LOADING_END.value(), 2, 0.6F);
    }

    private void land(ServerLevel level, Drop drop) {
        drop.crate().discard();
        Vec3 at = drop.place();
        for (LivingEntity victim : foes(level)) {
            if (isWithin(victim, at, ability.radius()) && Targets.isOpen(level, at.add(0, CRATE, 0), victim) && hurt(level, victim)) {
                victim.knockback(PUSH, at.x - victim.getX(), at.z - victim.getZ(), level.damageSources().mobAttack(mob), (float) ability.damage());
            }
        }
        burst(level, at.add(0, 0.5, 0), 40, ability.radius() / 3);
        level.sendParticles(ParticleTypes.POOF, at.x, at.y + 0.3, at.z, 12, 0.6, 0.2, 0.6, 0.05);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.WOOD_BREAK, mob.getSoundSource(), 2, 0.5F);
        if (Misdelivery.returnsToSender(mob.position().subtract(at).horizontalDistance(), ability.radius(), mob.getBbWidth())) {
            boss.stagger(ability.specials().stun());
        }
    }

    @Override
    void end(ServerLevel level) {
        super.end(level);
        drops.forEach(drop -> drop.crate().discard());
        drops.clear();
    }
}
