package dev.crawlmode.lootbox;

import dev.crawlmode.CrawlMode;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class LootBoxShows {
    static final float WIDTH = 0.8F;
    static final float HEIGHT = 0.9F;
    private static final int SEEN_FROM_CHUNKS = 4;

    private static final DeferredRegister.Entities ENTITIES = DeferredRegister.createEntities(CrawlMode.MOD_ID);

    public static final DeferredHolder<EntityType<?>, EntityType<LootBoxShow>> TYPE =
            ENTITIES.registerEntityType("loot_box_show", LootBoxShow::new, MobCategory.MISC,
                    builder -> builder.sized(WIDTH, HEIGHT).clientTrackingRange(SEEN_FROM_CHUNKS).fireImmune().noSave().noSummon()
                            .noLootTable());

    private LootBoxShows() {}

    public static void register(IEventBus modBus) {
        ENTITIES.register(modBus);
    }
}
