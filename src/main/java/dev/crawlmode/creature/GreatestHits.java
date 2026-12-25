package dev.crawlmode.creature;

import dev.crawlmode.engine.faction.Ability;
import dev.crawlmode.engine.finale.Medley;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

final class GreatestHits extends Signature {
    private static final Component RULES = Component.translatable("message.crawlmode.finale.medley");
    private static final int GAP = 4;
    private static final int JUMP_COUNTS_FOR = 5;
    private static final double TO_THE_WALLS = 11.5;

    private final List<Medley.Hit> hits;
    private final Map<UUID, Integer> airborne = new HashMap<>();
    private int performed;

    GreatestHits(BossDriver boss, Ability ability) {
        super(boss, ability);
        this.hits = Medley.compose(ability.specials().count(), mob.getRandom()::nextInt);
    }

    List<Medley.Hit> hits() {
        return hits;
    }

    @Override
    void windUp(ServerLevel level, int tick) {
        if (tick == 0) {
            tell(level, RULES);
        }
        int next = tick / Medley.SHOWN;
        if (tick % Medley.SHOWN == 0 && next < hits.size()) {
            show(level, hits.get(next), Medley.SHOWN - GAP);
            sing(hits.get(next), 0.7F);
        }
    }

    private void show(ServerLevel level, Medley.Hit hit, int ticks) {
        Vec3 centre = boss.onFloor(mob.position());
        mark(switch (hit) {
            case NEAR -> GroundMark.circle(level, GroundMark.Form.CIRCLE, centre, ability.radius(), ticks);
            case WIDE -> GroundMark.ring(level, GroundMark.Form.RING, centre, ability.radius(), TO_THE_WALLS, ticks);
            case JUMP -> GroundMark.ring(level, GroundMark.Form.HOP, centre, 0, TO_THE_WALLS, ticks);
        });
    }

    private void sing(Medley.Hit hit, float volume) {
        mob.playSound(switch (hit) {
            case NEAR -> SoundEvents.NOTE_BLOCK_BASEDRUM.value();
            case WIDE -> SoundEvents.NOTE_BLOCK_DIDGERIDOO.value();
            case JUMP -> SoundEvents.NOTE_BLOCK_BELL.value();
        }, 3, volume);
    }

    @Override
    void strike(ServerLevel level) {
        show(level, hits.getFirst(), Medley.BEAT);
        sing(hits.getFirst(), 1.1F);
    }

    @Override
    void sustain(ServerLevel level, int tick) {
        for (LivingEntity foe : foes(level)) {
            if (!foe.onGround()) {
                airborne.put(foe.getUUID(), tick);
            }
        }
        if (tick % Medley.BEAT != 0 || performed >= hits.size()) {
            return;
        }
        perform(level, hits.get(performed), tick);
        performed++;
        if (performed < hits.size()) {
            show(level, hits.get(performed), Medley.BEAT);
            sing(hits.get(performed), 1.1F);
        } else {
            boss.stagger(ability.specials().stun());
        }
    }

    private void perform(ServerLevel level, Medley.Hit hit, int tick) {
        for (LivingEntity victim : foes(level)) {
            boolean onTheGround = tick - airborne.getOrDefault(victim.getUUID(), -JUMP_COUNTS_FOR) >= JUMP_COUNTS_FOR;
            if (hit.strikes(victim.position().subtract(mob.position()).horizontalDistance(), ability.radius(), onTheGround)) {
                hurt(level, victim);
            }
        }
        double from = hit == Medley.Hit.WIDE ? ability.radius() : 1;
        double to = hit == Medley.Hit.NEAR ? ability.radius() : TO_THE_WALLS;
        for (double away = from; away <= to; away += 1.5) {
            for (int i = 0; i < away * 3; i++) {
                double turn = i * 2 * Math.PI / (away * 3);
                Vec3 at = boss.onFloor(mob.position()).add(Math.cos(turn) * away, 0.2, Math.sin(turn) * away);
                level.sendParticles(hit == Medley.Hit.JUMP ? ParticleTypes.WAX_ON : ParticleTypes.CLOUD, at.x, at.y, at.z, 1, 0.1, 0.05, 0.1, 0.03);
            }
        }
        burst(level, mob.position().add(0, 0.4, 0), 20, 1);
        mob.playSound(hit == Medley.Hit.JUMP ? SoundEvents.BELL_BLOCK : SoundEvents.MACE_SMASH_GROUND_HEAVY, 2, hit == Medley.Hit.WIDE ? 0.6F : 0.9F);
    }
}
