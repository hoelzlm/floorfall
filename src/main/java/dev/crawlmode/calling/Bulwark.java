package dev.crawlmode.calling;

import dev.crawlmode.combat.Monsters;
import dev.crawlmode.combat.Show;
import dev.crawlmode.combat.Targets;
import dev.crawlmode.engine.calling.Passive;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingShieldBlockEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

final class Bulwark {
    private static final int REPLY_WITHIN = 200;
    private static final int BECKONS_EVERY = 60;
    private static final String BECKONS = "beckons_again_at";
    private static final double PUSH = 0.9;

    private static final class Savings {
        private double saved;
        private long until;
        private boolean raised;
    }

    private final Crew crew;
    private final Memory<Savings> accounts;

    private Bulwark(Crew crew) {
        this.crew = crew;
        this.accounts = crew.memory(Savings::new);
    }

    static void register(Crew crew) {
        Bulwark bulwark = new Bulwark(crew);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOW, bulwark::onBlock);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOW, bulwark::onBlow);
        NeoForge.EVENT_BUS.addListener(bulwark::onTick);
    }

    private void onBlock(LivingShieldBlockEvent event) {
        if (!event.getBlocked() || event.getBlockedDamage() <= 0 || !Monsters.isMonster(event.getDamageSource().getEntity())) {
            return;
        }
        crew.passive(event.getEntity(), Passive.Bulwark.class).ifPresent(shield -> {
            ServerPlayer crawler = (ServerPlayer) event.getEntity();
            Savings savings = accounts.of(crawler);
            savings.saved = shield.saved(savings.saved, event.getBlockedDamage());
            savings.until = crawler.level().getGameTime() + REPLY_WITHIN;
            crawler.sendOverlayMessage(Component.translatable("message.crawlmode.calling.saved", Math.round(savings.saved))
                    .withStyle(ChatFormatting.GOLD));
            Show.sound(crawler, SoundEvents.NOTE_BLOCK_CHIME, 0.8F, 0.6F + (float) (savings.saved / shield.most()));
        });
    }

    private void onTick(PlayerTickEvent.Post event) {
        crew.passive(event.getEntity(), Passive.Bulwark.class).ifPresent(shield -> {
            ServerPlayer crawler = (ServerPlayer) event.getEntity();
            Savings savings = accounts.of(crawler);
            boolean raised = crawler.isBlocking();
            if (raised && !savings.raised && shield.beckon() > 0 && Holds.isDue(crawler, BECKONS)) {
                beckon(crawler, shield.beckon());
            }
            if (!raised && savings.saved > 0 && shield.reply() == 0) {
                payOut(crawler, shield, savings.saved);
                savings.saved = 0;
            }
            if (crawler.level().getGameTime() > savings.until) {
                savings.saved = 0;
            }
            savings.raised = raised;
        });
    }

    private static void beckon(ServerPlayer crawler, double reach) {
        Holds.rest(crawler, BECKONS, BECKONS_EVERY);
        for (LivingEntity monster : Targets.monstersInTheOpen(crawler.level(), crawler.getEyePosition(), reach)) {
            if (monster instanceof Mob mob && !Monsters.isBoss(mob)) {
                mob.setTarget(crawler);
                Show.puff(crawler.level(), ParticleTypes.ANGRY_VILLAGER, mob.getEyePosition().add(0, 0.5, 0), 2, 0.2, 0);
            }
        }
        Show.sound(crawler, SoundEvents.ANVIL_LAND, 0.4F, 1.8F);
    }

    private static void payOut(ServerPlayer crawler, Passive.Bulwark shield, double saved) {
        ServerLevel level = crawler.level();
        for (LivingEntity monster : Targets.monstersAhead(crawler, level, shield.reach())) {
            monster.hurtServer(level, Passives.harm(level, crawler), (float) saved);
            Passives.throwAway(crawler, monster, PUSH);
        }
        Vec3 chest = Targets.middle(crawler);
        Vec3 look = Vec3.directionFromRotation(0, crawler.getYRot());
        for (int i = -4; i <= 4; i++) {
            Show.drift(level, ParticleTypes.CLOUD, chest, look.yRot(i * 0.16F).scale(0.7));
            Show.drift(level, ParticleTypes.CRIT, chest, look.yRot(i * 0.16F).scale(0.9));
        }
        Show.sound(crawler, SoundEvents.WARDEN_SONIC_BOOM, 0.7F, 1.5F);
    }

    private void onBlow(LivingIncomingDamageEvent event) {
        Crew.striker(event).ifPresent(crawler -> crew.passive(crawler, Passive.Bulwark.class).filter(shield -> shield.reply() > 0)
                .ifPresent(shield -> {
                    Savings savings = accounts.of(crawler);
                    if (savings.saved > 0) {
                        event.setAmount((float) (event.getAmount() + savings.saved * shield.reply()));
                        savings.saved = 0;
                        Show.puff(crawler.level(), ParticleTypes.ENCHANTED_HIT, Targets.middle(event.getEntity()), 40, 0.4, 0.5);
                        Show.sound(crawler, SoundEvents.ANVIL_LAND, 0.8F, 0.8F);
                    }
                }));
    }
}
