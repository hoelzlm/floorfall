package dev.crawlmode.calling;

import dev.crawlmode.combat.Show;
import dev.crawlmode.combat.Targets;
import dev.crawlmode.engine.Clock;
import dev.crawlmode.engine.calling.Passive;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

final class Gathering {
    private static final String AGAIN = "gathers_again_at";
    private static final int ARRIVED_AFTER = 9;
    private static final double OUT = 1.3;

    private final Crew crew;

    private Gathering(Crew crew) {
        this.crew = crew;
    }

    static void register(Crew crew) {
        NeoForge.EVENT_BUS.addListener(new Gathering(crew)::onKill);
    }

    private void onKill(LivingDeathEvent event) {
        Crew.killer(event).filter(crawler -> Holds.isDue(crawler, AGAIN)).ifPresent(crawler ->
                crew.passive(crawler, Passive.Gather.class).ifPresent(party -> {
                    Holds.rest(crawler, AGAIN, Clock.ticks(party.every()));
                    Vec3 spot = Targets.middle(event.getEntity());
                    crew.later().in(1, () -> {
                        if (party.outward() > 0) {
                            Passives.hurtAround(crawler, party.radius(), party.outward(), OUT);
                            Show.ring(crawler.level(), ParticleTypes.CLOUD, Targets.middle(crawler), 1.5);
                            Show.sound(crawler, SoundEvents.RAVAGER_ROAR, 1, 1.5F);
                        } else {
                            call(crawler, spot, party);
                        }
                    });
                }));
    }

    private void call(ServerPlayer crawler, Vec3 spot, Passive.Gather party) {
        ServerLevel level = crawler.level();
        List<LivingEntity> guests = Targets.monstersInTheOpen(level, spot, party.radius());
        Passives.pull(level, spot, party.radius(), party.pull());
        Show.sound(level, spot, SoundEvents.FIREWORK_ROCKET_TWINKLE, 1.5F, 1.2F);
        if (party.hold() > 0) {
            crew.later().in(ARRIVED_AFTER, () -> {
                guests.stream().filter(LivingEntity::isAlive).forEach(guest -> Holds.hold(guest, party.hold()));
                Show.puff(level, ParticleTypes.END_ROD, spot.add(0, 1.5, 0), 30, 0.2, 0.3);
                Show.sound(level, spot, SoundEvents.UI_BUTTON_CLICK.value(), 1, 2);
            });
        }
    }
}
