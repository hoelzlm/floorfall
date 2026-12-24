package dev.crawlmode.calling;

import dev.crawlmode.combat.Monsters;
import dev.crawlmode.combat.Show;
import dev.crawlmode.combat.Targets;
import dev.crawlmode.engine.Clock;
import dev.crawlmode.engine.calling.Passive;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

final class Tether {
    private static final int HURTS_EVERY = 20;
    private static final int SHOWN_EVERY = 4;
    private static final double DRAG = 0.55;
    private static final double LIFT = 0.12;
    private static final double YANK = 0.24;
    private static final double YANK_LIFT = 0.35;

    private static final class Tied {
        private final LivingEntity monster;
        private long until;
        private long hurtsAt;

        private Tied(LivingEntity monster) {
            this.monster = monster;
        }
    }

    private static final class Bundle {
        private final List<Tied> ends = new ArrayList<>();
        private boolean crouched;
    }

    private final Crew crew;
    private final Memory<Bundle> strings;

    private Tether(Crew crew) {
        this.crew = crew;
        this.strings = crew.memory(Bundle::new);
    }

    static void register(Crew crew) {
        Tether tether = new Tether(crew);
        NeoForge.EVENT_BUS.addListener(tether::onBlow);
        NeoForge.EVENT_BUS.addListener(tether::onTick);
    }

    private void onBlow(LivingIncomingDamageEvent event) {
        Crew.striker(event).ifPresent(crawler -> crew.passive(crawler, Passive.Tether.class).ifPresent(tether -> {
            List<Tied> ends = strings.of(crawler).ends;
            Tied tied = ends.stream().filter(end -> end.monster == event.getEntity()).findFirst().orElseGet(() -> {
                Show.sound(crawler, SoundEvents.LEAD_TIED, 1.2F, 1);
                return new Tied(event.getEntity());
            });
            ends.remove(tied);
            ends.add(tied);
            tied.until = crawler.level().getGameTime() + Clock.ticks(tether.seconds());
            while (ends.size() > tether.most()) {
                ends.removeFirst();
            }
        }));
    }

    private void onTick(PlayerTickEvent.Post event) {
        crew.passive(event.getEntity(), Passive.Tether.class).ifPresent(tether -> {
            ServerPlayer crawler = (ServerPlayer) event.getEntity();
            Bundle string = strings.of(crawler);
            long now = crawler.level().getGameTime();
            string.ends.removeIf(end -> !end.monster.isAlive() || end.monster.level() != crawler.level() || now > end.until);
            boolean pulls = tether.yank() && crawler.isShiftKeyDown() && !string.crouched;
            string.crouched = crawler.isShiftKeyDown();
            for (Tied end : List.copyOf(string.ends)) {
                hold(crawler, end, tether, now);
                if (pulls) {
                    yank(crawler, end.monster, tether);
                    string.ends.remove(end);
                }
            }
        });
    }

    private static void hold(ServerPlayer crawler, Tied end, Passive.Tether tether, long now) {
        ServerLevel level = crawler.level();
        LivingEntity monster = end.monster;
        if (crawler.tickCount % SHOWN_EVERY == 0) {
            Show.line(level, ParticleTypes.WAX_OFF, Targets.middle(crawler), Targets.middle(monster), 0.7, 0);
        }
        Vec3 way = crawler.position().subtract(monster.position());
        if (way.length() <= tether.length()) {
            return;
        }
        if (!Monsters.isBoss(monster) && monster.getDeltaMovement().dot(way.normalize()) < DRAG) {
            Targets.push(monster, way.normalize().scale(DRAG).add(0, LIFT, 0));
        }
        if (now >= end.hurtsAt) {
            end.hurtsAt = now + HURTS_EVERY;
            monster.hurtServer(level, Passives.harm(level, crawler), (float) tether.power());
            Show.puff(level, ParticleTypes.CRIT, monster.position(), 10, 0.3, 0.2);
        }
    }

    private static void yank(ServerPlayer crawler, LivingEntity monster, Passive.Tether tether) {
        Vec3 way = crawler.position().subtract(monster.position()).horizontal();
        if (!Monsters.isBoss(monster)) {
            Targets.push(monster, way.scale(YANK).add(0, YANK_LIFT, 0));
        }
        monster.hurtServer(crawler.level(), Passives.harm(crawler.level(), crawler), (float) tether.power());
        Show.sound(crawler, SoundEvents.FISHING_BOBBER_RETRIEVE, 1.5F, 0.7F);
    }
}
