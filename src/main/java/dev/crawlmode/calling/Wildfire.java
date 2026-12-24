package dev.crawlmode.calling;

import dev.crawlmode.combat.Monsters;
import dev.crawlmode.combat.Show;
import dev.crawlmode.combat.Targets;
import dev.crawlmode.engine.Clock;
import dev.crawlmode.engine.calling.Passive;
import dev.crawlmode.magic.Magic;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

final class Wildfire {
    private static final String LIT = "lit_again_at";
    private static final String READY = "lights_again_at";
    private static final int SPREADS_EVERY = 10;
    private static final int COLD_FOR = 200;
    private static final double WATCHED = 16;
    private static final float SINGED = 1;

    private final Crew crew;

    private Wildfire(Crew crew) {
        this.crew = crew;
    }

    static void register(Crew crew) {
        Wildfire fire = new Wildfire(crew);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOW, fire::onBlow);
        NeoForge.EVENT_BUS.addListener(fire::onTick);
    }

    private void onBlow(LivingIncomingDamageEvent event) {
        Crew.striker(event).ifPresent(crawler -> crew.passive(crawler, Passive.Wildfire.class).ifPresent(fire -> {
            LivingEntity monster = event.getEntity();
            if (monster.isOnFire()) {
                flash(crawler, monster, fire);
            } else if (Holds.isDue(crawler, READY) && light(monster, fire)) {
                Holds.rest(crawler, READY, Clock.ticks(fire.every()));
            }
        }));
    }

    private static void flash(ServerPlayer crawler, LivingEntity monster, Passive.Wildfire fire) {
        double damage = fire.flashed(monster.getRemainingFireTicks());
        if (damage <= 0) {
            return;
        }
        monster.clearFire();
        Vec3 at = Targets.middle(monster);
        Passives.hurtOthers(crawler, null, at, fire.reach(), damage);
        Show.puff(crawler.level(), ParticleTypes.FLAME, at, 60, 0.3, 0.2);
        Show.puff(crawler.level(), ParticleTypes.EXPLOSION, at, 1, 0, 0);
        Show.sound(crawler.level(), at, SoundEvents.FIRECHARGE_USE, 1.6F, 0.7F);
    }

    private static boolean light(LivingEntity monster, Passive.Wildfire fire) {
        if (monster.fireImmune() || monster.isInWaterOrRain() || !Holds.isDue(monster, LIT)) {
            return false;
        }
        int ticks = Clock.ticks(fire.burn());
        Holds.rest(monster, LIT, ticks + COLD_FOR);
        monster.igniteForTicks(ticks);
        if (fire.panic()) {
            monster.addEffect(new MobEffectInstance(Magic.STAGE_FRIGHT, (int) (Monsters.isBoss(monster) ? ticks * Passive.BOSS_SHARE : ticks)));
        }
        return true;
    }

    private void onTick(PlayerTickEvent.Post event) {
        if (event.getEntity().tickCount % SPREADS_EVERY == 0) {
            crew.passive(event.getEntity(), Passive.Wildfire.class).ifPresent(fire -> spread((ServerPlayer) event.getEntity(), fire));
        }
    }

    private static void spread(ServerPlayer crawler, Passive.Wildfire fire) {
        ServerLevel level = crawler.level();
        List<LivingEntity> burning = Targets.monstersAround(level, crawler.position(), WATCHED).stream()
                .filter(monster -> monster.isOnFire() && !Holds.isDue(monster, LIT)).toList();
        for (LivingEntity torch : burning) {
            Vec3 at = Targets.middle(torch);
            for (LivingEntity next : Targets.monstersInTheOpen(level, at, fire.radius())) {
                if (!next.isOnFire() && light(next, fire)) {
                    next.hurtServer(level, Passives.harm(level, crawler), SINGED);
                    Show.line(level, ParticleTypes.FLAME, at, Targets.middle(next));
                    Show.sound(level, next.position(), SoundEvents.FIRE_AMBIENT, 1, 1.2F);
                }
            }
        }
    }
}
