package dev.crawlmode.creature;

import dev.crawlmode.engine.faction.Ability;
import dev.crawlmode.engine.works.Press;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

final class StampingPress extends Signature {
    private static final Component NOTICE = Component.translatable("crawlmode.boss.press");
    private static final double SHARE_OF_THE_BODY = 0.33;

    private final Press rules;
    private final List<Vec3> walked = new ArrayList<>();
    private GroundMark stamp;
    private Vec3 spot = Vec3.ZERO;
    private int slam;

    StampingPress(BossDriver boss, Ability ability) {
        super(boss, ability);
        this.rules = Press.of(ability);
    }

    @Override
    void windUp(ServerLevel level, int tick) {
        if (tick == 0) {
            tell(level, NOTICE);
        }
        follow(level, tick);
    }

    @Override
    void strike(ServerLevel level) {
        follow(level, rules.windup());
    }

    @Override
    void sustain(ServerLevel level, int tick) {
        follow(level, rules.windup() + tick);
    }

    private void follow(ServerLevel level, int now) {
        walked.add(boss.onFloor(aim()));
        if (slam >= Press.SLAMS) {
            return;
        }
        if (now == rules.markedAt(slam)) {
            spot = rules.followed(walked, now);
            stamp = mark(GroundMark.circle(level, GroundMark.Form.STAMP, spot, rules.radius(), rules.fallsAt(slam) - now));
        } else if (now <= rules.locksAt(slam)) {
            spot = rules.followed(walked, now);
            stamp.setPos(spot);
        }
        if (now == rules.locksAt(slam)) {
            level.playSound(null, spot.x, spot.y + 1, spot.z, SoundEvents.PISTON_EXTEND, mob.getSoundSource(), 2, 0.6F);
        }
        if (now == rules.fallsAt(slam)) {
            stamp.discard();
            fall(level);
            slam++;
        }
    }

    private void fall(ServerLevel level) {
        level.sendParticles(ParticleTypes.DUST_PLUME, spot.x, spot.y + 0.2, spot.z, 40, rules.radius() / 2, 0.1, rules.radius() / 2, 0.1);
        level.sendParticles(ParticleTypes.LAVA, spot.x, spot.y + 0.2, spot.z, 8, rules.radius() / 2, 0.1, rules.radius() / 2, 0);
        level.playSound(null, spot.x, spot.y, spot.z, SoundEvents.ANVIL_LAND, mob.getSoundSource(), 1.5F, 0.7F + slam * 0.2F);
        for (LivingEntity victim : foes(level)) {
            if (rules.crushes(spot.x, spot.z, victim.getX(), victim.getZ(), victim.getBbWidth() * SHARE_OF_THE_BODY)) {
                hurt(level, victim);
            }
        }
    }
}
