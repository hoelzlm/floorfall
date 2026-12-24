package dev.crawlmode.arms;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.crawlmode.combat.Monsters;
import dev.crawlmode.combat.Show;
import dev.crawlmode.engine.Clock;
import dev.crawlmode.engine.arms.LastingAbility;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

record Loan(LastingAbility.Postpone terms, double owed, int kills, long until) {
    private static final int TICK_TOCK = 10;
    private static final int DIAL_POINTS = 8;

    private static final MapCodec<LastingAbility.Postpone> TERMS = RecordCodecBuilder.mapCodec(fields -> fields.group(
            Codec.DOUBLE.fieldOf("seconds").forGetter(LastingAbility.Postpone::seconds),
            Codec.DOUBLE.fieldOf("share").forGetter(LastingAbility.Postpone::share),
            Codec.DOUBLE.fieldOf("forgives").forGetter(LastingAbility.Postpone::forgives)
    ).apply(fields, LastingAbility.Postpone::new));
    static final MapCodec<Loan> CODEC = RecordCodecBuilder.mapCodec(fields -> fields.group(
            TERMS.forGetter(Loan::terms),
            Codec.DOUBLE.fieldOf("owed").forGetter(Loan::owed),
            Codec.INT.fieldOf("kills").forGetter(Loan::kills),
            Codec.LONG.fieldOf("until").forGetter(Loan::until)
    ).apply(fields, Loan::new));

    static void register() {
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, (LivingDamageEvent.Pre event) -> {
            if (event.getEntity() instanceof ServerPlayer crawler && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
                crawler.getExistingData(Arms.LOAN).ifPresent(loan -> {
                    crawler.setData(Arms.LOAN, new Loan(loan.terms, loan.owed + event.getNewDamage(), loan.kills, loan.until));
                    event.setNewDamage(0);
                });
            }
        });
        NeoForge.EVENT_BUS.addListener((LivingDeathEvent event) -> {
            if (event.getSource().getEntity() instanceof ServerPlayer crawler && Monsters.isMonster(event.getEntity())) {
                crawler.getExistingData(Arms.LOAN).ifPresent(loan ->
                        crawler.setData(Arms.LOAN, new Loan(loan.terms, loan.owed, loan.kills + 1, loan.until)));
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post event) -> {
            if (event.getEntity() instanceof ServerPlayer crawler) {
                crawler.getExistingData(Arms.LOAN).ifPresent(loan -> loan.tick(crawler));
            }
        });
    }

    static void take(ServerPlayer crawler, LastingAbility.Postpone terms) {
        crawler.setData(Arms.LOAN, new Loan(terms, 0, 0, now(crawler) + Clock.ticks(terms.seconds())));
    }

    private static long now(ServerPlayer crawler) {
        return crawler.level().getServer().overworld().getGameTime();
    }

    private void tick(ServerPlayer crawler) {
        long left = until - now(crawler);
        if (left <= 0) {
            settle(crawler);
        } else if (left % TICK_TOCK == 0) {
            Show.sound(crawler, SoundEvents.NOTE_BLOCK_HAT, 0.7F, left / TICK_TOCK % 2 == 0 ? 0.8F : 1.2F);
            Show.puff(crawler.level(), ParticleTypes.WAX_ON, crawler.position().add(0, 1, 0)
                    .add(Show.onCircle((int) (left / TICK_TOCK), DIAL_POINTS)), 3, 0.05, 0);
        }
    }

    private void settle(ServerPlayer crawler) {
        crawler.removeData(Arms.LOAN);
        double bill = terms.bill(owed, kills, crawler.getHealth());
        if (!crawler.isAlive() || bill <= 0) {
            crawler.sendOverlayMessage(Component.translatable("message.crawlmode.debt_forgiven"));
            return;
        }
        crawler.setHealth((float) (crawler.getHealth() - bill));
        crawler.level().broadcastDamageEvent(crawler, crawler.damageSources().generic());
        crawler.sendOverlayMessage(Component.translatable("message.crawlmode.debt_paid", Math.round(bill)));
        Show.sound(crawler, SoundEvents.BELL_BLOCK, 1.0F, 0.6F);
    }
}
