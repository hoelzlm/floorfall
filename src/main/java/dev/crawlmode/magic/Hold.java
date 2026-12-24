package dev.crawlmode.magic;

import dev.crawlmode.engine.magic.SpellStrength;
import net.minecraft.world.entity.LivingEntity;

record Hold(SpellZone by, long until, SpellStrength strength, LivingEntity focus) {
    boolean isRunning() {
        return !by.isRemoved() && by.level().getGameTime() <= until;
    }
}
