package dev.crawlmode.creature;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.Level;

public class StalkerCreature extends CrawlCreature {
    public StalkerCreature(EntityType<? extends CrawlCreature> type, Level level) {
        super(type, level);
    }

    @Override
    protected Goal fightingGoal() {
        return new StalkGoal(this);
    }
}
