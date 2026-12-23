package dev.crawlmode.adapter;

import dev.crawlmode.creature.Allegiance;
import dev.crawlmode.creature.Muster;
import dev.crawlmode.creature.Territory;
import dev.crawlmode.engine.boss.BossDef;
import dev.crawlmode.engine.boss.Bosses;
import dev.crawlmode.engine.faction.Factions;
import dev.crawlmode.engine.faction.GearSlot;
import dev.crawlmode.engine.faction.MobDef;
import dev.crawlmode.engine.faction.PlannedSpawn;
import dev.crawlmode.engine.floorgen.FloorSpec;
import dev.crawlmode.engine.space.Body;
import java.io.StringReader;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;

final class FactionMobs {
    static final String DATA_KIND = "factions";
    private static final int MOST_STEPS_UP = 3;

    private static Factions factions;

    private FactionMobs() {}

    static Factions factions() {
        if (factions == null) {
            factions = Factions.load(new StringReader(FloorSpec.readFactionData(DATA_KIND)));
        }
        return factions;
    }

    static void clear() {
        factions = null;
    }

    static Body bodyOf(String entity) {
        EntityDimensions size = BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.parse(entity)).getDimensions();
        return new Body(size.width(), size.height());
    }

    static void spawnAll(ServerLevel level, List<PlannedSpawn> spawns) {
        for (PlannedSpawn spawn : spawns) {
            spawn(level, spawn);
        }
    }

    static Mob spawn(ServerLevel level, PlannedSpawn spawn) {
        MobDef def = spawn.mob();
        return raise(level, def.entity(), spawn.x(), spawn.y(), spawn.z(), mob -> {
            Muster.outfit(mob, def.name(), def.health(), def.damage());
            def.gear().forEach((slot, itemId) -> equip(mob, slot, itemId));
            Allegiance.enlist(mob, def);
            mob.addTag(AchievementAdapter.TAG_RANK + def.rank().key());
        }).orElse(null);
    }

    static Optional<Mob> spawnBoss(ServerLevel level, BossDef def, int x, int y, int z) {
        return raise(level, def.entity(), x, y, z, mob -> {
            Muster.outfit(mob, def.name(), def.health(), def.damage());
            def.gear().forEach((slot, itemId) -> equip(mob, slot, itemId));
            Allegiance.join(mob, def.factionId());
            mob.addTag(AchievementAdapter.TAG_RANK + Bosses.RANK_KEY);
            mob.addTag(Bosses.MOB_TAG + def.factionId());
        });
    }

    private static Optional<Mob> raise(ServerLevel level, String entity, int x, int y, int z, Consumer<Mob> outfit) {
        var type = BuiltInRegistries.ENTITY_TYPE.get(Identifier.parse(entity));
        if (type.isEmpty() || !(type.get().value().create(level, EntitySpawnReason.EVENT) instanceof Mob mob)) {
            return Optional.empty();
        }
        float turn = level.getRandom().nextFloat() * 360f;
        mob.snapTo(x + 0.5, y, z + 0.5, turn, 0f);
        for (int i = 0; i < MOST_STEPS_UP && !level.noCollision(mob); i++) {
            mob.snapTo(mob.getX(), mob.getY() + 1, mob.getZ(), turn, 0f);
        }
        if (!level.noCollision(mob)) {
            return Optional.empty();
        }
        outfit.accept(mob);
        Territory.settle(mob, mob.blockPosition());
        level.addFreshEntity(mob);
        return Optional.of(mob);
    }

    private static void equip(Mob mob, GearSlot slot, String itemId) {
        var item = BuiltInRegistries.ITEM.get(Identifier.parse(itemId));
        if (item.isEmpty()) {
            return;
        }
        EquipmentSlot target = switch (slot) {
            case MAINHAND -> EquipmentSlot.MAINHAND;
            case OFFHAND -> EquipmentSlot.OFFHAND;
            case HEAD -> EquipmentSlot.HEAD;
            case CHEST -> EquipmentSlot.CHEST;
            case LEGS -> EquipmentSlot.LEGS;
            case FEET -> EquipmentSlot.FEET;
        };
        mob.setItemSlot(target, new ItemStack(item.get().value()));
        mob.setDropChance(target, 0.05f);
    }
}
