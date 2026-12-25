package dev.crawlmode.creature;

import java.util.stream.Stream;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

final class FinaleHabits {
    private FinaleHabits() {}

    static void register() {
        NeoForge.EVENT_BUS.addListener((LivingIncomingDamageEvent event) -> {
            if (!event.isCanceled() && event.getEntity() instanceof CrawlCreature creature && creature.level() instanceof ServerLevel level
                    && SecondMask.takes(level, creature, event.getSource())) {
                event.setCanceled(true);
            }
        });
        NeoForge.EVENT_BUS.addListener((LivingDamageEvent.Post event) -> {
            if (event.getEntity().level() instanceof ServerLevel level && event.getSource().getEntity() instanceof LivingEntity striker) {
                LitCandle.passOn(level, striker, event.getEntity());
            }
        });
    }

    static <T extends FinaleProp.Part> Stream<T> parts(ServerLevel level, LivingEntity around, double within, Class<T> type) {
        return level.getEntitiesOfClass(FinaleProp.class, around.getBoundingBox().inflate(within), prop -> type.isInstance(prop.part())).stream()
                .map(prop -> type.cast(prop.part()));
    }
}
