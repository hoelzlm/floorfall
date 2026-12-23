package dev.crawlmode.creature;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

public class RiderCreature extends CrawlCreature {
    public RiderCreature(EntityType<? extends CrawlCreature> type, Level level) {
        super(type, level);
    }

    @Override
    protected Goal fightingGoal() {
        return new CircleGoal(this, traits().keepDistance(), traits().flight());
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.WOLF_STEP.value(), 0.3F, 0.8F);
    }
}
