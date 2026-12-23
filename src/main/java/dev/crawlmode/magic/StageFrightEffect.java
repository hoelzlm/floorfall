package dev.crawlmode.magic;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;

final class StageFrightEffect extends MobEffect {
    private static final int NEW_WAY_EVERY = 10;
    private static final double RUN = 1.45;
    private static final double AUDIENCE_RANGE = 24;

    StageFrightEffect(int colour) {
        super(MobEffectCategory.HARMFUL, colour);
        addAttributeModifier(Attributes.ATTACK_DAMAGE, Magic.id("stage_fright"), -1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    }

    static void keepUntargeting(LivingChangeTargetEvent event) {
        if (event.getNewAboutToBeSetTarget() != null && event.getEntity().hasEffect(Magic.STAGE_FRIGHT)) {
            event.setCanceled(true);
        }
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int ticksLeft, int amplifier) {
        return true;
    }

    @Override
    public boolean applyEffectTick(ServerLevel level, LivingEntity entity, int amplifier) {
        if (entity instanceof Mob mob) {
            mob.setTarget(null);
        }
        if (entity instanceof PathfinderMob mob && (mob.getNavigation().isDone() || mob.tickCount % NEW_WAY_EVERY == 0)) {
            Player audience = level.getNearestPlayer(mob, AUDIENCE_RANGE);
            Vec3 away = audience == null ? null : DefaultRandomPos.getPosAway(mob, 12, 5, audience.position());
            if (away != null) {
                mob.getNavigation().moveTo(away.x, away.y, away.z, RUN);
            }
        }
        return true;
    }
}
