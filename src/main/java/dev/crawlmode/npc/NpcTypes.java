package dev.crawlmode.npc;

import dev.crawlmode.CrawlMode;
import dev.crawlmode.engine.npc.Npc;
import dev.crawlmode.engine.npc.Npcs;
import dev.crawlmode.engine.pet.PetRules;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.component.ItemLore;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class NpcTypes {
    public static final Npcs NPCS = Npcs.shipped();
    public static final PetRules PET_RULES = PetRules.shipped();
    private static final int MOST_COINS_IN_A_STACK = 99;
    private static final double PET_SIGHT = 24;
    private static final double PET_STEADINESS = 0.4;

    private static final DeferredRegister.Entities ENTITIES = DeferredRegister.createEntities(CrawlMode.MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(CrawlMode.MOD_ID);
    private static final Map<String, DeferredHolder<EntityType<?>, EntityType<CrawlNpc>>> TYPES = registerNpcs();

    public static final DeferredHolder<EntityType<?>, EntityType<CrawlPet>> PET = ENTITIES.registerEntityType(PET_RULES.id(),
            CrawlPet::new, MobCategory.MISC, builder -> builder.sized((float) PET_RULES.width(), (float) PET_RULES.height())
                    .eyeHeight((float) PET_RULES.eyeHeight()).clientTrackingRange(8).noSave().noLootTable());
    public static final DeferredItem<Item> COIN = ITEMS.registerItem("crawl_coin",
            properties -> new Item(properties.stacksTo(MOST_COINS_IN_A_STACK)));
    public static final DeferredItem<Item> PET_EGG = ITEMS.registerItem("pet_egg",
            properties -> new Item(properties.stacksTo(1).rarity(Rarity.RARE).component(DataComponents.LORE,
                    new ItemLore(List.of(Component.translatable("item.crawlmode.pet_egg.desc"))))));

    private NpcTypes() {}

    public static void register(IEventBus modBus) {
        ENTITIES.register(modBus);
        ITEMS.register(modBus);
        modBus.addListener((EntityAttributeCreationEvent event) -> {
            TYPES.values().forEach(type -> event.put(type.get(), Mob.createMobAttributes()
                    .add(Attributes.MOVEMENT_SPEED, 0).add(Attributes.KNOCKBACK_RESISTANCE, 1).build()));
            event.put(PET.get(), Animal.createAnimalAttributes()
                    .add(Attributes.MOVEMENT_SPEED, PET_RULES.speed())
                    .add(Attributes.ATTACK_DAMAGE, PET_RULES.damage())
                    .add(Attributes.MAX_HEALTH, PET_RULES.health())
                    .add(Attributes.FOLLOW_RANGE, PET_SIGHT)
                    .add(Attributes.KNOCKBACK_RESISTANCE, PET_STEADINESS).build());
        });
    }

    public static Map<String, DeferredHolder<EntityType<?>, EntityType<CrawlNpc>>> all() {
        return TYPES;
    }

    static Npc traits(EntityType<?> type) {
        return NPCS.npc(BuiltInRegistries.ENTITY_TYPE.getKey(type).getPath()).orElseThrow();
    }

    private static Map<String, DeferredHolder<EntityType<?>, EntityType<CrawlNpc>>> registerNpcs() {
        Map<String, DeferredHolder<EntityType<?>, EntityType<CrawlNpc>>> types = new LinkedHashMap<>();
        for (Npc npc : NPCS.all()) {
            types.put(npc.id(), ENTITIES.registerEntityType(npc.id(), CrawlNpc::new, MobCategory.MISC,
                    builder -> builder.sized((float) npc.width(), (float) npc.height()).eyeHeight((float) npc.eyeHeight())
                            .clientTrackingRange(8).fireImmune().noLootTable()));
        }
        return Map.copyOf(types);
    }
}
