package dev.crawlmode.calling;

import dev.crawlmode.combat.Monsters;
import dev.crawlmode.combat.Show;
import dev.crawlmode.engine.Clock;
import dev.crawlmode.engine.calling.Passive;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

final class Grudges {
    private static final int GLOWS = 25;
    private static final int SHOWN_EVERY = 20;

    private static final class Enemy {
        private final LivingEntity monster;
        private double harm;
        private long until;

        private Enemy(LivingEntity monster) {
            this.monster = monster;
        }
    }

    private final Crew crew;
    private final Memory<List<Enemy>> lists;

    private Grudges(Crew crew) {
        this.crew = crew;
        this.lists = crew.memory(ArrayList::new);
    }

    static void register(Crew crew) {
        Grudges grudges = new Grudges(crew);
        NeoForge.EVENT_BUS.addListener(grudges::onHurt);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOW, grudges::onIncoming);
        NeoForge.EVENT_BUS.addListener(grudges::onDeath);
        NeoForge.EVENT_BUS.addListener(grudges::onTick);
    }

    private void onHurt(LivingDamageEvent.Post event) {
        crew.passive(event.getEntity(), Passive.Grudge.class).ifPresent(grudge -> Crew.culprit(event).ifPresent(monster -> {
            List<Enemy> list = lists.of(event.getEntity());
            Enemy enemy = list.stream().filter(known -> known.monster == monster).findFirst().orElseGet(() -> new Enemy(monster));
            enemy.harm += event.getHealthDamage();
            enemy.until = monster.level().getGameTime() + Clock.ticks(grudge.seconds());
            list.remove(enemy);
            list.add(enemy);
            while (list.size() > grudge.most()) {
                list.removeFirst();
            }
            point(monster);
        }));
    }

    private static void point(LivingEntity monster) {
        monster.addEffect(new MobEffectInstance(MobEffects.GLOWING, GLOWS, 0, false, false));
    }

    private void onTick(PlayerTickEvent.Post event) {
        crew.passive(event.getEntity(), Passive.Grudge.class).ifPresent(grudge -> {
            List<Enemy> list = lists.of(event.getEntity());
            long now = event.getEntity().level().getGameTime();
            list.removeIf(enemy -> !enemy.monster.isAlive() || now > enemy.until || enemy.monster.level() != event.getEntity().level());
            if (event.getEntity().tickCount % SHOWN_EVERY == 0) {
                list.forEach(enemy -> point(enemy.monster));
            }
        });
    }

    private void onIncoming(LivingIncomingDamageEvent event) {
        LivingEntity victim = event.getEntity();
        Entity attacker = event.getSource().getEntity();
        crew.passive(attacker, Passive.Grudge.class).filter(grudge -> isEnemy(attacker, victim))
                .ifPresent(grudge -> event.setAmount((float) (event.getAmount() * grudge.times())));
        crew.passive(victim, Passive.Grudge.class).filter(grudge -> Monsters.isMonster(attacker) && !lists.of(victim).isEmpty()
                && !isEnemy(victim, attacker)).ifPresent(grudge -> event.setAmount((float) (event.getAmount() * (1 - grudge.softer()))));
    }

    private boolean isEnemy(Entity crawler, Entity monster) {
        return lists.of(crawler).stream().anyMatch(enemy -> enemy.monster == monster);
    }

    private void onDeath(LivingDeathEvent event) {
        Crew.killer(event).ifPresent(crawler -> crew.passive(crawler, Passive.Grudge.class).ifPresent(grudge ->
                lists.of(crawler).stream().filter(enemy -> enemy.monster == event.getEntity()).findFirst().ifPresent(enemy -> {
                    lists.of(crawler).remove(enemy);
                    if (grudge.heals() > 0) {
                        crawler.heal((float) (enemy.harm * grudge.heals()));
                        Show.puff(crawler.level(), ParticleTypes.HEART, crawler.getEyePosition(), 4, 0.4, 0.05);
                    }
                    Show.sound(crawler, SoundEvents.VILLAGER_YES, 1, 0.7F);
                })));
    }
}
