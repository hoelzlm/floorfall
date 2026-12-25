package dev.crawlmode.arms;

import dev.crawlmode.combat.Monsters;
import dev.crawlmode.combat.Show;
import dev.crawlmode.combat.Targets;
import dev.crawlmode.engine.Clock;
import dev.crawlmode.engine.arms.StageAbility;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

final class Take {
    private static final int RATTLES_EVERY = 20;

    private final StageAbility.Replay terms;
    private final ServerLevel level;
    private final long cutsAt;
    private final Map<LivingEntity, Double> filmed = new LinkedHashMap<>();

    private Take(StageAbility.Replay terms, ServerLevel level) {
        this.terms = terms;
        this.level = level;
        this.cutsAt = level.getGameTime() + Clock.ticks(terms.seconds());
    }

    static void register() {
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, (LivingDamageEvent.Pre event) -> {
            LivingEntity victim = event.getEntity();
            if (event.getSource().getEntity() instanceof ServerPlayer crawler && Monsters.isMonster(victim)) {
                crawler.getExistingData(Arms.TAKE).ifPresent(take ->
                        take.filmed.merge(victim, (double) Math.min(event.getNewDamage(), victim.getHealth()), Double::sum));
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post event) -> {
            if (event.getEntity() instanceof ServerPlayer crawler) {
                crawler.getExistingData(Arms.TAKE).ifPresent(take -> take.tick(crawler));
            }
        });
    }

    static void roll(ServerLevel level, ServerPlayer crawler, StageAbility.Replay terms) {
        crawler.setData(Arms.TAKE, new Take(terms, level));
        crawler.sendOverlayMessage(Component.translatable("message.crawlmode.take.action").withStyle(ChatFormatting.GOLD));
        Show.sound(crawler, SoundEvents.WOODEN_TRAPDOOR_CLOSE, 1.2F, 1.6F);
    }

    private void tick(ServerPlayer crawler) {
        long left = cutsAt - level.getGameTime();
        if (left <= 0) {
            cut(crawler);
        } else if (left % RATTLES_EVERY == 0) {
            Show.sound(crawler, SoundEvents.NOTE_BLOCK_HAT, 0.7F, 1.6F);
        }
    }

    private void cut(ServerPlayer crawler) {
        crawler.removeData(Arms.TAKE);
        if (!crawler.isAlive() || crawler.level() != level) {
            return;
        }
        Vec3 from = Targets.middle(crawler);
        filmed.forEach((monster, dealt) -> {
            if (monster.isAlive() && monster.level() == level && Targets.distance(monster, from) <= terms.reach()) {
                WeaponAbilities.strike(level, monster, crawler, crawler, terms.again(dealt));
                Show.puff(level, ParticleTypes.CRIT, Targets.middle(monster), 25, 0.4, 0.4);
                Show.puff(level, ParticleTypes.ENCHANTED_HIT, Targets.middle(monster), 15, 0.4, 0.2);
            }
        });
        crawler.sendOverlayMessage(Component.translatable("message.crawlmode.take.cut").withStyle(ChatFormatting.RED));
        Show.sound(crawler, SoundEvents.WOODEN_TRAPDOOR_CLOSE, 1.5F, 0.9F);
    }
}
