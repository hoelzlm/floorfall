package dev.crawlmode.creature;

import dev.crawlmode.engine.faction.Ability;
import dev.crawlmode.engine.marble.Spotless;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

final class MopUp extends Signature {
    private static final Component NOTICE = Component.translatable("crawlmode.boss.spotless");
    private static final double PUSH = 0.7;
    private static final double SHARE_OF_THE_BODY = 0.33;
    private static final int GLINTS_EVERY = 4;

    private final Spotless rules;
    private final Map<UUID, List<Vec3>> trails = new HashMap<>();
    private final Set<UUID> struck = new HashSet<>();

    MopUp(BossDriver boss, Ability ability) {
        super(boss, ability);
        this.rules = Spotless.of(ability);
    }

    @Override
    void windUp(ServerLevel level, int tick) {
        if (tick == 0) {
            tell(level, NOTICE);
        }
        if (!rules.printsAt(tick)) {
            return;
        }
        int print = tick / Spotless.PRINT_EVERY;
        for (LivingEntity walker : foes(level)) {
            Vec3 at = boss.onFloor(walker.position());
            trails.computeIfAbsent(walker.getUUID(), id -> new ArrayList<>()).add(at);
            mark(GroundMark.circle(level, GroundMark.Form.CIRCLE, at, rules.radius(), rules.scrubbedAt(print) - tick));
        }
        mob.playSound(SoundEvents.BUCKET_EMPTY, 0.6F, 1.6F);
    }

    @Override
    void strike(ServerLevel level) {
        scrub(level, rules.windup());
    }

    @Override
    void sustain(ServerLevel level, int tick) {
        scrub(level, rules.windup() + tick);
        if (tick == ability.active() - 1 && struck.isEmpty()) {
            boss.stagger(ability.specials().stun());
        }
    }

    private void scrub(ServerLevel level, int now) {
        for (int print = 0; print < rules.prints(); print++) {
            if (rules.scrubbedAt(print) != now) {
                continue;
            }
            for (List<Vec3> trail : trails.values()) {
                if (print < trail.size()) {
                    scrubAt(level, trail.get(print), now % GLINTS_EVERY == 0);
                }
            }
        }
    }

    private void scrubAt(ServerLevel level, Vec3 at, boolean loud) {
        level.sendParticles(ParticleTypes.SPLASH, at.x, at.y + 0.2, at.z, 30, rules.radius() / 2, 0.1, rules.radius() / 2, 0.1);
        level.sendParticles(ParticleTypes.BUBBLE_POP, at.x, at.y + 0.3, at.z, 10, rules.radius() / 2, 0.1, rules.radius() / 2, 0.02);
        if (loud) {
            level.playSound(null, at.x, at.y, at.z, SoundEvents.GENERIC_SPLASH, mob.getSoundSource(), 0.7F, 1.4F);
        }
        for (LivingEntity victim : foes(level)) {
            if (!struck.contains(victim.getUUID()) && rules.catches(at.x, at.z, victim.getX(), victim.getZ(),
                    victim.getBbWidth() * SHARE_OF_THE_BODY) && victim.getY() < at.y + 1) {
                struck.add(victim.getUUID());
                AbilityStrikes.push(level, mob, ability, victim, ability.damage(), PUSH);
            }
        }
    }
}
