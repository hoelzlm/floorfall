package dev.crawlmode.calling;

import dev.crawlmode.combat.Show;
import dev.crawlmode.combat.Targets;
import dev.crawlmode.engine.calling.Passive;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

final class Swoop {
    private static final double DOWN = -0.9;

    private static final class Air {
        private int blows;
    }

    private final Crew crew;
    private final Memory<Air> airs;

    private Swoop(Crew crew) {
        this.crew = crew;
        this.airs = crew.memory(Air::new);
    }

    static void register(Crew crew) {
        Swoop swoop = new Swoop(crew);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOW, swoop::onBlow);
        NeoForge.EVENT_BUS.addListener(swoop::onTick);
    }

    private static boolean isFlying(ServerPlayer crawler) {
        return !crawler.onGround() && !crawler.isInWater() && !crawler.onClimbable() && !crawler.isPassenger()
                && !crawler.getAbilities().flying;
    }

    private void onTick(PlayerTickEvent.Post event) {
        crew.passive(event.getEntity(), Passive.Swoop.class).filter(swoop -> !isFlying((ServerPlayer) event.getEntity()))
                .ifPresent(swoop -> airs.of(event.getEntity()).blows = 0);
    }

    private void onBlow(LivingIncomingDamageEvent event) {
        Crew.striker(event).filter(Swoop::isFlying).ifPresent(crawler -> crew.passive(crawler, Passive.Swoop.class).ifPresent(swoop -> {
            Air air = airs.of(crawler);
            event.setAmount((float) (event.getAmount() * swoop.times(air.blows)));
            air.blows++;
            Vec3 speed = crawler.getDeltaMovement();
            crawler.setDeltaMovement(speed.x, swoop.bounce() > 0 ? swoop.bounce() : DOWN, speed.z);
            crawler.syncVelocity = true;
            crawler.resetFallDistance();
            Holds.hold(event.getEntity(), swoop.pin());
            Vec3 at = Targets.middle(event.getEntity());
            Show.puff(crawler.level(), ParticleTypes.CLOUD, at, 12, 0.3, 0.12);
            Show.puff(crawler.level(), ParticleTypes.CRIT, at, 8 * Math.min(4, air.blows), 0.3, 0.3);
            Show.sound(crawler, SoundEvents.SLIME_BLOCK_FALL, 1.3F, Math.min(2, 0.9F + 0.2F * air.blows));
        }));
    }
}
