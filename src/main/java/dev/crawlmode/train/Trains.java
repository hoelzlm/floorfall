package dev.crawlmode.train;

import dev.crawlmode.CrawlMode;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class Trains {
    private static final DeferredRegister.Entities ENTITIES = DeferredRegister.createEntities(CrawlMode.MOD_ID);

    public static final DeferredHolder<EntityType<?>, EntityType<NightTrain>> NIGHT_TRAIN =
            ENTITIES.registerEntityType("night_train", NightTrain::new, MobCategory.MISC,
                    builder -> builder.sized(1, 1).clientTrackingRange(10).updateInterval(20).noSave().noLootTable());

    private Trains() {}

    public static void register(IEventBus modBus) {
        ENTITIES.register(modBus);
    }
}
