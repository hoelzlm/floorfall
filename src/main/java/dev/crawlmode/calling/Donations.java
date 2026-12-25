package dev.crawlmode.calling;

import dev.crawlmode.CrawlMode;
import dev.crawlmode.combat.Show;
import dev.crawlmode.combat.Targets;
import dev.crawlmode.engine.Clock;
import dev.crawlmode.engine.calling.Passive;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

public final class Donations {
    private static final String DEBT = CrawlMode.MOD_ID + ":blood_debt";
    private static final String RATE = CrawlMode.MOD_ID + ":blood_rate";
    private static final int PAYS_EVERY = 10;
    private static final float LEFT = 1;

    private final Crew crew;

    private Donations(Crew crew) {
        this.crew = crew;
    }

    static void register(Crew crew) {
        Donations donations = new Donations(crew);
        NeoForge.EVENT_BUS.addListener(donations::onTick);
        NeoForge.EVENT_BUS.addListener((LivingDeathEvent event) -> Crew.killer(event)
                .filter(crawler -> debt(crawler) > 0).ifPresent(crawler -> {
                    donations.forgiveSome(crawler);
                    Show.puff(crawler.level(), ParticleTypes.HEART, crawler.getEyePosition(), 3, 0.4, 0.05);
                }));
    }

    private void forgiveSome(ServerPlayer crawler) {
        double left = debt(crawler) - crew.passive(crawler, Passive.Donor.class).map(Passive.Donor::forgives).orElse(0.0);
        if (left > 0) {
            crawler.getPersistentData().putDouble(DEBT, left);
        } else {
            forgive(crawler);
        }
    }

    public static double spendable(Player crawler) {
        return crawler.getHealth() - debt(crawler);
    }

    private static double debt(Player crawler) {
        return crawler.getPersistentData().getDoubleOr(DEBT, 0);
    }

    private static void forgive(Player crawler) {
        crawler.getPersistentData().remove(DEBT);
        crawler.getPersistentData().remove(RATE);
    }

    public static void pay(ServerPlayer crawler, double health, double seconds) {
        if (seconds > 0) {
            double debt = debt(crawler) + health;
            crawler.getPersistentData().putDouble(DEBT, debt);
            crawler.getPersistentData().putDouble(RATE, debt * PAYS_EVERY / Clock.ticks(seconds));
        } else {
            draw(crawler, health);
        }
        Show.sound(crawler, SoundEvents.PLAYER_HURT, 0.7F, 0.7F);
    }

    private static void draw(ServerPlayer crawler, double health) {
        crawler.setHealth((float) Math.max(Math.min(LEFT, crawler.getHealth()), crawler.getHealth() - health));
        Show.puff(crawler.level(), new DustParticleOptions(0xC02848, 1), Targets.middle(crawler), 14, 0.3, 0.02);
    }

    private void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer crawler) || crawler.tickCount % PAYS_EVERY != 0 || debt(crawler) <= 0) {
            return;
        }
        if (crew.passive(crawler, Passive.Donor.class).isEmpty()) {
            forgive(crawler);
            return;
        }
        double part = Math.min(debt(crawler), crawler.getPersistentData().getDoubleOr(RATE, 0));
        draw(crawler, part);
        crawler.getPersistentData().putDouble(DEBT, debt(crawler) - part);
    }
}
