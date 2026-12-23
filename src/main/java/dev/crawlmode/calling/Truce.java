package dev.crawlmode.calling;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.OwnableEntity;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

final class Truce {
    private final CallingHooks hooks;

    private Truce(CallingHooks hooks) {
        this.hooks = hooks;
    }

    static void register(CallingHooks hooks) {
        Truce truce = new Truce(hooks);
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, truce::keepUnhurt);
        NeoForge.EVENT_BUS.addListener(truce::keepUntargeted);
        NeoForge.EVENT_BUS.addListener(truce::keepUnseen);
    }

    private boolean isChoosing(Entity entity) {
        return entity instanceof ServerPlayer crawler && hooks.isChoosing(crawler.getUUID());
    }

    private boolean actsForAChooser(Entity entity) {
        return isChoosing(entity) || entity instanceof OwnableEntity pet && pet.getOwnerReference() != null
                && hooks.isChoosing(pet.getOwnerReference().getUUID());
    }

    private void keepUnhurt(LivingIncomingDamageEvent event) {
        if (!event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)
                && (isChoosing(event.getEntity()) || actsForAChooser(event.getSource().getEntity()))) {
            event.setCanceled(true);
        }
    }

    private void keepUntargeted(LivingChangeTargetEvent event) {
        if (isChoosing(event.getNewAboutToBeSetTarget())) {
            event.setCanceled(true);
        }
    }

    private void keepUnseen(LivingEvent.LivingVisibilityEvent event) {
        if (isChoosing(event.getEntity())) {
            event.modifyVisibility(0);
        }
    }
}
