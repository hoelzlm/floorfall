package dev.crawlmode.creature;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.Level;

public class StalkerCreature extends CrawlCreature {
    private static final int SIZES_UP_FOR = 10;

    public StalkerCreature(EntityType<? extends CrawlCreature> type, Level level) {
        super(type, level);
    }

    @Override
    public void setTarget(LivingEntity target) {
        if (target != null && getTarget() == null) {
            CreatureCombat.hush(this, SIZES_UP_FOR);
        }
        super.setTarget(target);
    }

    @Override
    protected Goal fightingGoal() {
        return new StalkGoal(this);
    }
}
