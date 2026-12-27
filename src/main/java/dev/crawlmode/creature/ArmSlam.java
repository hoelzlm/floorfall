package dev.crawlmode.creature;

import dev.crawlmode.engine.arcade.EightArms;
import dev.crawlmode.engine.boss.Lane;
import dev.crawlmode.engine.faction.Ability;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

final class ArmSlam extends Signature {
    private static final Component NOTICE = Component.translatable("crawlmode.boss.eight_arms");
    private static final double SHARE_OF_THE_BODY = 0.33;
    private static final double BETWEEN_SPLASHES = 0.6;
    private static final double LIFT = 0.35;

    private final List<GroundMark> shown = new ArrayList<>();
    private EightArms arms;
    private boolean struck;

    ArmSlam(BossDriver boss, Ability ability) {
        super(boss, ability);
    }

    @Override
    void windUp(ServerLevel level, int tick) {
        if (tick == 0) {
            arms = EightArms.of(ability, boss.lair(), mob.getX(), mob.getZ(), mob.getRandom().nextInt(90));
            tell(level, NOTICE);
            show(level, 0, ability.windup());
        }
    }

    private void show(ServerLevel level, int wave, int ticks) {
        arms.wave(wave).forEach(arm -> shown.add(mark(GroundMark.lane(level, arm, boss.floorHeight(), ticks))));
        if (wave + 1 < EightArms.WAVES) {
            arms.wave(wave + 1).forEach(arm -> shown.add(mark(GroundMark.safeLane(level, arm, boss.floorHeight(), ticks))));
        } else {
            arms.wave(wave - 1).forEach(arm -> shown.add(mark(GroundMark.safeLane(level, arm, boss.floorHeight(), ticks))));
        }
        mob.playSound(SoundEvents.NOTE_BLOCK_BASEDRUM.value(), 3, 0.6F + wave * 0.3F);
    }

    @Override
    void strike(ServerLevel level) {
        slam(level, 0);
        show(level, 1, arms.strikesAt(1) - arms.strikesAt(0));
    }

    @Override
    void sustain(ServerLevel level, int tick) {
        if (ability.windup() + tick == arms.strikesAt(1)) {
            slam(level, 1);
        }
        if (tick == ability.active() - 1 && !struck) {
            boss.stagger(ability.specials().stun());
        }
    }

    private void slam(ServerLevel level, int wave) {
        shown.forEach(GroundMark::discard);
        shown.clear();
        arms.wave(wave).forEach(arm -> splash(level, arm));
        mob.playSound(SoundEvents.SQUID_SQUIRT, 3, 0.6F);
        mob.playSound(SoundEvents.GENERIC_SPLASH, 3, 0.7F);
        for (LivingEntity victim : foes(level)) {
            if (arms.catches(wave, victim.getX(), victim.getZ(), victim.getBbWidth() * SHARE_OF_THE_BODY) && hurt(level, victim)) {
                struck = true;
                RuinActs.fling(victim, new Vec3(0, LIFT, 0));
            }
        }
    }

    private void splash(ServerLevel level, Lane arm) {
        for (double along = 0.5; along <= arm.length(); along += BETWEEN_SPLASHES) {
            double x = arm.x() + arm.towardsX() * along;
            double z = arm.z() + arm.towardsZ() * along;
            level.sendParticles(ParticleTypes.SQUID_INK, x, boss.floorHeight() + 0.4, z, 3, 0.3, 0.3, 0.3, 0.02);
        }
    }
}
