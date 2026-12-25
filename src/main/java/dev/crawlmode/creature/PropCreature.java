package dev.crawlmode.creature;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

public class PropCreature extends CrawlCreature {
    private static final double COMES_ALIVE_WITHIN = 5;

    private boolean partOfTheSet;

    public PropCreature(EntityType<? extends CrawlCreature> type, Level level) {
        super(type, level);
    }

    @Override
    protected Goal noticingGoal() {
        return new NearestAttackableTargetGoal<>(this, Player.class, true, (prey, level) -> distanceTo(prey) <= COMES_ALIVE_WITHIN);
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        boolean unnoticed = getTarget() == null;
        if (unnoticed != partOfTheSet) {
            partOfTheSet = unnoticed;
            hold(unnoticed);
            setCustomNameVisible(!unnoticed);
            if (!unnoticed) {
                playSound(SoundEvents.ARMOR_STAND_HIT, 1.4F, 0.6F);
            }
        }
    }

    @Override
    public boolean isPushable() {
        return !partOfTheSet && super.isPushable();
    }
}
