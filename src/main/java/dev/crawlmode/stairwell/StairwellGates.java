package dev.crawlmode.stairwell;

import dev.crawlmode.CrawlMode;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class StairwellGates {
    private static final float SIZE = 0.5F;
    private static final int SEEN_FROM_CHUNKS = 4;

    private static final DeferredRegister.Entities ENTITIES = DeferredRegister.createEntities(CrawlMode.MOD_ID);

    public static final DeferredHolder<EntityType<?>, EntityType<StairwellGate>> TYPE =
            ENTITIES.registerEntityType("stairwell_gate", StairwellGate::new, MobCategory.MISC,
                    builder -> builder.sized(SIZE, SIZE).clientTrackingRange(SEEN_FROM_CHUNKS).fireImmune().noSave().noSummon().noLootTable());

    private StairwellGates() {}

    public static void register(IEventBus modBus) {
        ENTITIES.register(modBus);
    }
}
