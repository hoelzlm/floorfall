package dev.crawlmode.creature;

import dev.crawlmode.engine.faction.Ability;
import dev.crawlmode.engine.rail.BaggageClaim;
import dev.crawlmode.engine.rail.LuggageTag;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;

final class ClaimsCounter extends Signature {
    private static final int REPEATS_EVERY = 20;
    private static final int DUST_EVERY = 4;
    private static final float DUST_SIZE = 1.5F;
    private static final double SHARE_OF_THE_BODY = 0.33;

    private final Map<UUID, LuggageTag> tags = new LinkedHashMap<>();
    private final List<Vec3> circles = new ArrayList<>();
    private BaggageClaim claim;
    private boolean struck;

    ClaimsCounter(BossDriver boss, Ability ability) {
        super(boss, ability);
    }

    @Override
    void windUp(ServerLevel level, int tick) {
        if (tick == 0) {
            open(level);
        }
        for (ServerPlayer crawler : crawlers(level)) {
            LuggageTag tag = tagged(level, crawler, ability.windup() - tick);
            if (tick % REPEATS_EVERY == 0) {
                crawler.sendOverlayMessage(notice(tag));
                level.playSound(null, crawler.getX(), crawler.getY(), crawler.getZ(), SoundEvents.NOTE_BLOCK_BELL.value(),
                        mob.getSoundSource(), 0.8F, 0.8F + tag.ordinal() * 0.2F);
            }
        }
        if (tick % DUST_EVERY == 0) {
            dust(level);
        }
    }

    @Override
    void strike(ServerLevel level) {
        for (ServerPlayer crawler : crawlers(level)) {
            LuggageTag tag = tagged(level, crawler, 1);
            if (!claim.keeps(tag, crawler.getX(), crawler.getZ(), crawler.getBbWidth() * SHARE_OF_THE_BODY)) {
                struck |= hurt(level, crawler);
                burst(level, crawler.position().add(0, 1, 0), 20, 0.5);
            }
        }
        circles.forEach(circle -> burst(level, circle.add(0, 0.5, 0), 25, ability.radius() / 2));
        mob.playSound(SoundEvents.ANVIL_LAND, 2, 0.6F);
        end(level);
    }

    @Override
    void sustain(ServerLevel level, int tick) {
        if (tick == ability.active() - 1 && !struck) {
            boss.stagger(ability.specials().stun());
        }
    }

    private void open(ServerLevel level) {
        claim = BaggageClaim.of(boss.openSpots(level), ability.specials().count(), ability.radius(), mob.getRandom()::nextInt);
        for (int circle = 0; circle < claim.circles().size(); circle++) {
            circles.add(on(claim.circles().get(circle)));
            mark(GroundMark.luggage(level, circles.get(circle), claim.radius(), circle, ability.windup()));
        }
        crawlers(level).stream().sorted(Comparator.comparing(ServerPlayer::getUUID))
                .forEach(crawler -> tagged(level, crawler, ability.windup()));
    }

    private LuggageTag tagged(ServerLevel level, ServerPlayer crawler, int ticks) {
        return tags.computeIfAbsent(crawler.getUUID(), id -> {
            LuggageTag tag = claim.tagOf(tags.size());
            mark(GroundMark.claim(level, circles.get(tag.ordinal()), claim.radius(), tag.ordinal(), crawler.getId(), ticks));
            return tag;
        });
    }

    private List<ServerPlayer> crawlers(ServerLevel level) {
        return foes(level).stream().filter(ServerPlayer.class::isInstance).map(ServerPlayer.class::cast).toList();
    }

    private static Component notice(LuggageTag tag) {
        return Component.translatable("crawlmode.boss.claim." + tag.name().toLowerCase(Locale.ROOT))
                .withColor(tag.colour());
    }

    private void dust(ServerLevel level) {
        for (int circle = 0; circle < circles.size(); circle++) {
            Vec3 at = circles.get(circle);
            level.sendParticles(new DustParticleOptions(LuggageTag.values()[circle].colour(), DUST_SIZE), at.x, at.y + 1.6, at.z,
                    4, 0.15, 0.3, 0.15, 0);
        }
    }
}
