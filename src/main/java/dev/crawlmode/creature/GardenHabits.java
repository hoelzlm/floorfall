package dev.crawlmode.creature;

import dev.crawlmode.engine.faction.AbilityKind;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityMountEvent;
import net.neoforged.neoforge.event.entity.living.LivingEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

final class GardenHabits {
    private static final double CLINGS_WITHIN = 3;

    private GardenHabits() {}

    static void register() {
        NeoForge.EVENT_BUS.addListener((EntityTickEvent.Post event) -> {
            if (event.getEntity() instanceof LivingEntity victim && victim.level() instanceof ServerLevel level) {
                victim.getExistingData(CreatureCombat.SCENT).ifPresent(scent -> scent.tick(level, victim));
            }
        });
        NeoForge.EVENT_BUS.addListener((LivingEvent.LivingJumpEvent event) -> {
            LivingEntity crawler = event.getEntity();
            if (!crawler.level().isClientSide()) {
                crawler.level().getEntitiesOfClass(Mob.class, crawler.getBoundingBox().inflate(CLINGS_WITHIN),
                        mob -> CreatureCombat.ridesOn(mob, crawler)).forEach(CreatureCombat::shakeOff);
            }
        });
        NeoForge.EVENT_BUS.addListener((EntityMountEvent event) -> {
            if (event.isDismounting() && event.getEntityMounting() instanceof Player crawler && crawler.isShiftKeyDown()
                    && crawler.isAlive() && isSwallowing(event.getEntityBeingMounted())) {
                event.setCanceled(true);
            }
        });
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, (PlayerEvent.PlayerLoggedOutEvent event) -> {
            if (event.getEntity().getVehicle() instanceof CrawlCreature) {
                event.getEntity().stopRiding();
            }
        });
    }

    private static boolean isSwallowing(Entity vehicle) {
        return vehicle instanceof CrawlCreature creature && creature.isAlive() && !creature.isWindingUp()
                && creature.act().filter(AbilityKind.HOTHOUSE_SWALLOW::equals).isPresent();
    }
}
