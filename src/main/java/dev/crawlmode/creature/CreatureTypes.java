package dev.crawlmode.creature;

import dev.crawlmode.CrawlMode;
import dev.crawlmode.engine.faction.Behaviour;
import dev.crawlmode.engine.faction.Creature;
import dev.crawlmode.engine.faction.Creatures;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class CreatureTypes {
    private static final double SEES_ITS_OWN_ROOM = 12;
    private static final double SEES_A_WHOLE_LAIR = 28;
    private static final double A_STEP = 0.6;
    private static final double OUT_OF_A_BASIN = 1.1;
    private static final DeferredRegister.Entities ENTITIES = DeferredRegister.createEntities(CrawlMode.MOD_ID);
    private static final Creatures CREATURES = Creatures.shipped();
    private static final Map<String, DeferredHolder<EntityType<?>, EntityType<CrawlCreature>>> TYPES = registerAll();

    public static final DeferredHolder<EntityType<?>, EntityType<AbilityMissile>> MISSILE =
            ENTITIES.registerEntityType("ability_missile", AbilityMissile::new, MobCategory.MISC,
                    builder -> builder.sized(0.35F, 0.35F).clientTrackingRange(6).updateInterval(2).noSave().noLootTable());

    public static final DeferredHolder<EntityType<?>, EntityType<AbilityPuddle>> PUDDLE =
            ENTITIES.registerEntityType("ability_puddle", AbilityPuddle::new, MobCategory.MISC,
                    builder -> builder.sized(1, 0.1F).clientTrackingRange(6).updateInterval(20).noSave().noLootTable());

    public static final DeferredHolder<EntityType<?>, EntityType<GroundMark>> GROUND_MARK =
            ENTITIES.registerEntityType("ground_mark", GroundMark::new, MobCategory.MISC,
                    builder -> builder.sized(1, 0.1F).clientTrackingRange(6).updateInterval(1).noSave().noLootTable());

    public static final DeferredHolder<EntityType<?>, EntityType<FinaleProp>> FINALE_PROP =
            ENTITIES.registerEntityType("finale_prop", FinaleProp::new, MobCategory.MISC,
                    builder -> builder.sized(0.4F, 0.4F).clientTrackingRange(6).updateInterval(1).noSave().noLootTable());
    public static final DeferredHolder<EntityType<?>, EntityType<ColdProp>> COLD_PROP =
            ENTITIES.registerEntityType("cold_prop", ColdProp::new, MobCategory.MISC,
                    builder -> builder.sized(1, 1).clientTrackingRange(6).updateInterval(1).noSave().noLootTable());

    private CreatureTypes() {}

    public static void register(IEventBus modBus) {
        ENTITIES.register(modBus);
        modBus.addListener((EntityAttributeCreationEvent event) -> TYPES.forEach((id, type) -> {
            Creature traits = CREATURES.creature(id).orElseThrow();
            event.put(type.get(), Monster.createMonsterAttributes()
                    .add(Attributes.MOVEMENT_SPEED, traits.speed())
                    .add(Attributes.FLYING_SPEED, traits.speed() * FlyingCreature.SPEED_SHARE)
                    .add(Attributes.FOLLOW_RANGE, traits.keepsToItsLair() ? SEES_A_WHOLE_LAIR : SEES_ITS_OWN_ROOM)
                    .add(Attributes.KNOCKBACK_RESISTANCE, traits.steadiness())
                    .add(Attributes.WATER_MOVEMENT_EFFICIENCY, traits.wades() ? 1 : 0)
                    .add(Attributes.STEP_HEIGHT, traits.wades() ? OUT_OF_A_BASIN : A_STEP)
                    .build());
        }));
    }

    public static Map<String, DeferredHolder<EntityType<?>, EntityType<CrawlCreature>>> all() {
        return TYPES;
    }

    public static Creatures creatures() {
        return CREATURES;
    }

    static Creature traits(EntityType<?> type) {
        return CREATURES.creature(BuiltInRegistries.ENTITY_TYPE.getKey(type).getPath()).orElseThrow();
    }

    private static EntityType.EntityFactory<CrawlCreature> factory(Behaviour behaviour) {
        return switch (behaviour) {
            case WALKER -> CrawlCreature::new;
            case MACHINE -> MachineCreature::new;
            case RIDER -> RiderCreature::new;
            case FLYER -> FlyingCreature::new;
            case GHOST -> GhostCreature::new;
            case STILL -> StillCreature::new;
            case SHADE -> ShadeCreature::new;
            case PERFORMER -> PerformerCreature::new;
            case PROP -> PropCreature::new;
            case BLIND -> BlindCreature::new;
            case PARCEL -> ParcelCreature::new;
            case STALKER -> StalkerCreature::new;
            case CHAMPION -> ChampionCreature::new;
        };
    }

    private static Map<String, DeferredHolder<EntityType<?>, EntityType<CrawlCreature>>> registerAll() {
        Map<String, DeferredHolder<EntityType<?>, EntityType<CrawlCreature>>> types = new LinkedHashMap<>();
        for (Creature creature : CREATURES.all()) {
            types.put(creature.id(), ENTITIES.registerEntityType(creature.id(), factory(creature.behaviour()), MobCategory.MONSTER,
                    builder -> builder.sized((float) creature.width(), (float) creature.height())
                            .eyeHeight((float) creature.eyeHeight()).clientTrackingRange(8)));
        }
        return Map.copyOf(types);
    }
}
