package dev.crawlmode.adapter;

import dev.crawlmode.creature.Allegiance;
import dev.crawlmode.engine.faction.Ability;
import dev.crawlmode.engine.faction.AppliedEffect;
import dev.crawlmode.engine.faction.Faction;
import dev.crawlmode.engine.faction.Factions;
import dev.crawlmode.engine.faction.GearSlot;
import dev.crawlmode.engine.faction.MobDef;
import dev.crawlmode.engine.faction.PlannedSpawn;
import dev.crawlmode.engine.floorgen.FloorSpec;
import java.io.StringReader;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;

final class FactionMobs {
    private static final int MOST_STEPS_UP = 3;

    private static Factions factions;

    private FactionMobs() {}

    static Factions factions() {
        if (factions == null) {
            Factions loaded = Factions.load(new StringReader(FloorSpec.readFactionData("factions")));
            checkIds(loaded);
            factions = loaded;
        }
        return factions;
    }

    private static void checkIds(Factions loaded) {
        for (Ability ability : loaded.abilities()) {
            Identifier particle = Identifier.parse(ability.particle());
            require(BuiltInRegistries.PARTICLE_TYPE.getOptional(particle).filter(SimpleParticleType.class::isInstance).isPresent(),
                    ability.id(), ability.particle());
            require(BuiltInRegistries.SOUND_EVENT.containsKey(Identifier.parse(ability.sound())), ability.id(), ability.sound());
            for (AppliedEffect effect : ability.effects()) {
                require(BuiltInRegistries.MOB_EFFECT.containsKey(Identifier.parse(effect.effect())), ability.id(), effect.effect());
            }
        }
        for (Faction faction : loaded.all()) {
            for (MobDef mob : faction.mobs().values()) {
                require(BuiltInRegistries.ENTITY_TYPE.containsKey(Identifier.parse(mob.entity())), mob.name(), mob.entity());
            }
        }
    }

    private static void require(boolean known, String user, String id) {
        if (!known) {
            throw new IllegalStateException("Unknown id " + id + " in the Faction data of " + user);
        }
    }

    static void clear() {
        factions = null;
    }

    static void spawnAll(ServerLevel level, List<PlannedSpawn> spawns) {
        for (PlannedSpawn spawn : spawns) {
            spawn(level, spawn);
        }
    }

    static Mob spawn(ServerLevel level, PlannedSpawn spawn) {
        MobDef def = spawn.mob();
        var type = BuiltInRegistries.ENTITY_TYPE.get(Identifier.parse(def.entity()));
        if (type.isEmpty()) {
            return null;
        }
        Object created = type.get().value().create(level, EntitySpawnReason.EVENT);
        if (!(created instanceof Mob mob)) {
            return null;
        }
        float turn = level.getRandom().nextFloat() * 360f;
        mob.snapTo(spawn.x() + 0.5, spawn.y(), spawn.z() + 0.5, turn, 0f);
        for (int i = 0; i < MOST_STEPS_UP && !level.noCollision(mob); i++) {
            mob.snapTo(mob.getX(), mob.getY() + 1, mob.getZ(), turn, 0f);
        }
        if (!level.noCollision(mob)) {
            return null;
        }
        mob.setCustomName(Component.literal(def.name()));
        mob.setCustomNameVisible(true);
        mob.setPersistenceRequired();
        stat(mob, Attributes.MAX_HEALTH, def.health());
        mob.setHealth(def.health());
        stat(mob, Attributes.ATTACK_DAMAGE, def.damage());
        def.gear().forEach((slot, itemId) -> equip(mob, slot, itemId));
        Allegiance.enlist(mob, def);
        mob.addTag(AchievementAdapter.TAG_RANK + def.rank().key());
        level.addFreshEntity(mob);
        return mob;
    }

    private static void stat(Mob mob, Holder<Attribute> attribute, double value) {
        var instance = mob.getAttribute(attribute);
        if (instance != null) {
            instance.setBaseValue(value);
        }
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
