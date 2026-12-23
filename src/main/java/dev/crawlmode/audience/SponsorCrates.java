package dev.crawlmode.audience;

import dev.crawlmode.CrawlMode;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class SponsorCrates {
    private static final float WIDTH = 0.95F;
    private static final float HEIGHT = 0.95F;
    private static final int SEEN_FROM_CHUNKS = 8;

    private static final DeferredRegister.Entities ENTITIES = DeferredRegister.createEntities(CrawlMode.MOD_ID);

    public static final DeferredHolder<EntityType<?>, EntityType<SponsorCrate>> TYPE =
            ENTITIES.registerEntityType("sponsor_crate", SponsorCrate::new, MobCategory.MISC,
                    builder -> builder.sized(WIDTH, HEIGHT).clientTrackingRange(SEEN_FROM_CHUNKS).fireImmune().noLootTable());

    private SponsorCrates() {}

    public static void register(IEventBus modBus) {
        ENTITIES.register(modBus);
    }
}
