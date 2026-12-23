package dev.crawlmode.creature;

import dev.crawlmode.CrawlMode;
import dev.crawlmode.engine.faction.Creature;
import dev.crawlmode.engine.faction.Creatures;
import dev.crawlmode.engine.floorgen.FloorSpec;
import java.io.StringReader;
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
    public static final String DATA_KIND = "creatures";
    private static final double SEES_ITS_OWN_ROOM = 12;
    private static final double SEES_A_WHOLE_LAIR = 28;
    private static final DeferredRegister.Entities ENTITIES = DeferredRegister.createEntities(CrawlMode.MOD_ID);
    private static final Creatures CREATURES = Creatures.load(new StringReader(FloorSpec.readFactionData(DATA_KIND)));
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

    private static EntityType.EntityFactory<CrawlCreature> behaviour(String id) {
        return switch (id) {
            case "clockwork_skitter", "gearwork_sentinel", "sparkcaller", "clockwork_colossus" -> MachineCreature::new;
            case "dingo_rider", "dingo_packleader" -> RiderCreature::new;
            case "rust_wasp", "hornet_matron", "venom_caller", "hive_queen" -> FlyingCreature::new;
            case "ghost_cutthroat", "ghost_highwayman", "ghost_fence", "hollow_king" -> GhostCreature::new;
            case "brood_egg" -> StillCreature::new;
            default -> CrawlCreature::new;
        };
    }

    private static Map<String, DeferredHolder<EntityType<?>, EntityType<CrawlCreature>>> registerAll() {
        Map<String, DeferredHolder<EntityType<?>, EntityType<CrawlCreature>>> types = new LinkedHashMap<>();
        for (Creature creature : CREATURES.all()) {
            types.put(creature.id(), ENTITIES.registerEntityType(creature.id(), behaviour(creature.id()), MobCategory.MONSTER,
                    builder -> builder.sized((float) creature.width(), (float) creature.height())
                            .eyeHeight((float) creature.eyeHeight()).clientTrackingRange(8).notInPeaceful()));
        }
        return Map.copyOf(types);
    }
}
