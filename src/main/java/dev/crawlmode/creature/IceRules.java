package dev.crawlmode.creature;

import dev.crawlmode.engine.cold.IceBlock;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

final class IceRules {
    private IceRules() {}

    static void register() {
        NeoForge.EVENT_BUS.addListener(IceRules::standStill);
        NeoForge.EVENT_BUS.addListener(IceRules::shield);
    }

    private static void standStill(EntityTickEvent.Pre event) {
        if (event.getEntity() instanceof CrawlCreature monster && monster.isAlive() && monster.isInIce()) {
            monster.damageCooldownTime = Math.max(0, monster.damageCooldownTime - 1);
            monster.hurtTime = Math.max(0, monster.hurtTime - 1);
            monster.waitInTheIce();
            event.setCanceled(true);
        }
    }

    private static void shield(LivingIncomingDamageEvent event) {
        if (event.getEntity() instanceof CrawlCreature monster && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            monster.ice().ifPresent(ice -> {
                IceBlock left = ice.struck(monster.level().getGameTime(), event.getAmount());
                if (!ice.isKeepingFresh()) {
                    event.setAmount((float) ice.passesOn(event.getAmount()));
                    return;
                }
                event.setCanceled(true);
                monster.encase(left);
                monster.playSound(SoundEvents.GLASS_BREAK, 1, left.isKeepingFresh() ? 1.5F : 0.7F);
            });
        }
    }
}
