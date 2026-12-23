package dev.crawlmode.arms;

import com.mojang.serialization.Codec;
import dev.crawlmode.CrawlMode;
import dev.crawlmode.engine.arms.Arsenal;
import dev.crawlmode.engine.arms.Draught;
import java.util.List;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.equipment.ArmorType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class Arms {
    static final Arsenal ARSENAL = Arsenal.shipped();

    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(CrawlMode.MOD_ID);
    private static final DeferredRegister.Entities ENTITIES = DeferredRegister.createEntities(CrawlMode.MOD_ID);
    private static final DeferredRegister.DataComponents COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, CrawlMode.MOD_ID);
    private static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT, CrawlMode.MOD_ID);

    public static final DeferredHolder<EntityType<?>, EntityType<ThrownExplosive>> THROWN_EXPLOSIVE =
            thrown("thrown_explosive", ThrownExplosive::new);
    public static final DeferredHolder<EntityType<?>, EntityType<HookProjectile>> HOOK = thrown("hook", HookProjectile::new);
    public static final DeferredHolder<EntityType<?>, EntityType<CoinProjectile>> COIN = thrown("coin", CoinProjectile::new);
    public static final DeferredHolder<EntityType<?>, EntityType<BoomerangProjectile>> BOOMERANG =
            thrown("boomerang", BoomerangProjectile::new);

    static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> GRUDGES =
            COMPONENTS.registerComponentType("grudges",
                    builder -> builder.persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT));
    static final DeferredHolder<MobEffect, MobEffect> SMOKE_BLIND =
            EFFECTS.register("smoke_blind", () -> new SmokeBlindEffect(MobEffectCategory.HARMFUL, 0x4A4A52));

    static final ResourceKey<DamageType> SIGNATURE_DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE, id("signature"));
    public static final ResourceKey<DamageType> BLAST_DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE, id("blast"));

    private Arms() {}

    static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(CrawlMode.MOD_ID, path);
    }

    private static <T extends Entity> DeferredHolder<EntityType<?>, EntityType<T>> thrown(
            String name, EntityType.EntityFactory<T> factory) {
        return ENTITIES.registerEntityType(name, factory, MobCategory.MISC,
                builder -> builder.sized(0.25F, 0.25F).clientTrackingRange(6).updateInterval(2).noLootTable());
    }

    public static void register(IEventBus modBus, CrawlHooks hooks) {
        ARSENAL.weapons().forEach(weapon ->
                ITEMS.registerItem(weapon.id(), properties -> new SignatureWeaponItem(weapon, properties)));
        ARSENAL.explosives().forEach(explosive ->
                ITEMS.registerItem(explosive.id(), properties -> new ExplosiveItem(explosive, properties)));
        ARSENAL.draughts().forEach(draught -> ITEMS.registerItem(draught.id(), properties ->
                new DraughtItem(draught, ARSENAL.draughtCooldownSeconds(), poolFor(draught.restores(), hooks), properties)));
        for (ArmorType type : List.of(ArmorType.HELMET, ArmorType.CHESTPLATE, ArmorType.LEGGINGS, ArmorType.BOOTS)) {
            ITEMS.registerItem(ARSENAL.armour().id() + "_" + type.getName(), properties -> new StuntDouble.Piece(type, properties));
        }
        COMPONENTS.register(modBus);
        EFFECTS.register(modBus);
        ENTITIES.register(modBus);
        ITEMS.register(modBus);
        StuntDouble.register(hooks::rescue);
        LastingCooldowns.register();
        NeoForge.EVENT_BUS.addListener(Arms::keepSmokedMonstersBlind);
    }

    private static void keepSmokedMonstersBlind(LivingChangeTargetEvent event) {
        if (event.getNewAboutToBeSetTarget() != null && event.getEntity().hasEffect(SMOKE_BLIND)) {
            event.setCanceled(true);
        }
    }

    private static DraughtItem.Pool poolFor(Draught.Restores restores, CrawlHooks hooks) {
        return switch (restores) {
            case HEALTH -> DraughtItem.HEALTH;
            case MANA -> new DraughtItem.Pool() {
                @Override
                public double current(ServerPlayer crawler) {
                    return hooks.mana(crawler.getUUID());
                }

                @Override
                public double most(ServerPlayer crawler) {
                    return hooks.maxMana(crawler.getUUID());
                }

                @Override
                public void add(ServerPlayer crawler, double amount) {
                    hooks.restoreMana(crawler.getUUID(), amount);
                }
            };
        };
    }

    private static final class SmokeBlindEffect extends MobEffect {
        SmokeBlindEffect(MobEffectCategory category, int colour) {
            super(category, colour);
        }
    }
}
