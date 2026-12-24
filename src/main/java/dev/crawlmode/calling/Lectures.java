package dev.crawlmode.calling;

import dev.crawlmode.combat.Monsters;
import dev.crawlmode.combat.Show;
import dev.crawlmode.combat.Targets;
import dev.crawlmode.engine.Clock;
import dev.crawlmode.engine.calling.Passive;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

final class Lectures {
    private static final String ASLEEP = "asleep_until";
    private static final int TALKS_EVERY = 8;

    private static final class Talk {
        private int ticks;
    }

    private final Crew crew;
    private final Memory<Talk> talks;

    private Lectures(Crew crew) {
        this.crew = crew;
        this.talks = crew.memory(Talk::new);
    }

    static void register(Crew crew) {
        Lectures lectures = new Lectures(crew);
        NeoForge.EVENT_BUS.addListener(lectures::onTick);
        NeoForge.EVENT_BUS.addListener(lectures::onIncoming);
    }

    private void onTick(PlayerTickEvent.Post event) {
        crew.passive(event.getEntity(), Passive.Lecture.class).ifPresent(lecture -> {
            ServerPlayer crawler = (ServerPlayer) event.getEntity();
            Talk talk = talks.of(crawler);
            List<LivingEntity> audience = crawler.isShiftKeyDown() ? listeners(crawler, lecture) : List.of();
            talk.ticks = audience.isEmpty() ? 0 : talk.ticks + 1;
            if (talk.ticks > 0 && talk.ticks % TALKS_EVERY == 0) {
                Show.puff(crawler.level(), ParticleTypes.ENCHANT, crawler.getEyePosition().add(crawler.getLookAngle()), 4, 0.3, 0.3);
                Show.sound(crawler, SoundEvents.VILLAGER_AMBIENT, 0.6F, 1.1F);
            }
            if (talk.ticks >= Clock.ticks(lecture.after())) {
                talk.ticks = 0;
                audience.forEach(monster -> sendToSleep(crawler, monster, lecture.seconds()));
            }
        });
    }

    private static List<LivingEntity> listeners(ServerPlayer crawler, Passive.Lecture lecture) {
        return lecture.around() ? Targets.monstersInTheOpen(crawler.level(), crawler.getEyePosition(), lecture.reach())
                : Targets.monstersAhead(crawler, crawler.level(), lecture.reach());
    }

    private static void sendToSleep(ServerPlayer crawler, LivingEntity monster, double seconds) {
        if (Holds.hold(monster, seconds)) {
            Holds.rest(monster, ASLEEP, Clock.ticks(Monsters.isBoss(monster) ? seconds * Passive.BOSS_SHARE : seconds));
            Show.puff(crawler.level(), ParticleTypes.CLOUD, monster.getEyePosition().add(0, 0.4, 0), 8, 0.2, 0.01);
            Show.sound(monster, SoundEvents.FOX_SLEEP, 1.4F, 0.7F);
        }
    }

    private void onIncoming(LivingIncomingDamageEvent event) {
        LivingEntity monster = event.getEntity();
        if (event.getAmount() <= 0 || !Monsters.isMonster(monster) || !Holds.isRunning(monster, ASLEEP)) {
            return;
        }
        Holds.end(monster, ASLEEP);
        Holds.release(monster);
        crew.passive(event.getSource().getEntity(), Passive.Lecture.class).filter(lecture -> lecture.rude() > 0).ifPresent(lecture -> {
            event.setAmount((float) (event.getAmount() * lecture.rude()));
            ServerPlayer crawler = (ServerPlayer) event.getSource().getEntity();
            Show.puff(crawler.level(), ParticleTypes.CRIT, Targets.middle(monster), 30, 0.3, 0.4);
            Show.sound(crawler, SoundEvents.PLAYER_ATTACK_CRIT, 1.3F, 0.7F);
        });
    }
}
