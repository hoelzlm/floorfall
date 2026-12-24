package dev.crawlmode.arms;

import com.mojang.serialization.Codec;
import dev.crawlmode.CrawlMode;
import dev.crawlmode.combat.Monsters;
import dev.crawlmode.engine.arms.Arsenal;
import dev.crawlmode.engine.arms.Draught;
import dev.crawlmode.engine.arms.Explosive;
import dev.crawlmode.engine.arms.Payload;
import dev.crawlmode.engine.arms.Role;
import java.util.List;
import java.util.function.Supplier;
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
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.ArmorType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public final class Arms {
    static final Arsenal ARSENAL = Arsenal.shipped();

    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(CrawlMode.MOD_ID);
    private static final DeferredRegister.Entities ENTITIES = DeferredRegister.createEntities(CrawlMode.MOD_ID);
    private static final DeferredRegister.DataComponents COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, CrawlMode.MOD_ID);
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, CrawlMode.MOD_ID);
    private static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT, CrawlMode.MOD_ID);

    public static final DeferredHolder<EntityType<?>, EntityType<ThrownExplosive>> THROWN_EXPLOSIVE =
            thrown("thrown_explosive", ThrownExplosive::new);
    public static final DeferredHolder<EntityType<?>, EntityType<HookProjectile>> HOOK = thrown("hook", HookProjectile::new);
    public static final DeferredHolder<EntityType<?>, EntityType<CoinProjectile>> COIN = thrown("coin", CoinProjectile::new);
    public static final DeferredHolder<EntityType<?>, EntityType<BoomerangProjectile>> BOOMERANG =
            thrown("boomerang", BoomerangProjectile::new);
    public static final DeferredHolder<EntityType<?>, EntityType<YoYoProjectile>> YOYO = thrown("yoyo", YoYoProjectile::new);
    public static final DeferredHolder<EntityType<?>, EntityType<SwapProjectile>> SWAP = thrown("swap", SwapProjectile::new);

    static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> GRUDGES =
            COMPONENTS.registerComponentType("grudges",
                    builder -> builder.persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT));
    static final DeferredHolder<DataComponentType<?>, DataComponentType<Role>> ROLE =
            COMPONENTS.registerComponentType("role", builder -> builder.persistent(Codec.STRING.xmap(Role::of, Role::key))
                    .networkSynchronized(ByteBufCodecs.STRING_UTF8.map(Role::of, Role::key)));
    static final Supplier<AttachmentType<HeldAbilities.Grip>> GRIP =
            ATTACHMENTS.register("grip", () -> AttachmentType.builder(HeldAbilities.Grip::new).build());
    static final Supplier<AttachmentType<Flung>> FLUNG = momentary("flung");
    static final Supplier<AttachmentType<Bond>> BOND = momentary("bond");
    static final Supplier<AttachmentType<Tricks.Beat>> BEAT = momentary("beat");
    static final Supplier<AttachmentType<Loan>> LOAN = ATTACHMENTS.register("loan",
            () -> AttachmentType.<Loan>builder(Arms::nothingByDefault).serialize(Loan.CODEC).build());
    static final DeferredHolder<MobEffect, MobEffect> MARKED =
            EFFECTS.register("marked", () -> new PlainEffect(MobEffectCategory.HARMFUL, 0xFF4A3D));
    static final DeferredHolder<MobEffect, MobEffect> VANISHED =
            EFFECTS.register("vanished", () -> new PlainEffect(MobEffectCategory.BENEFICIAL, 0x6A5A8C));
    static final DeferredHolder<MobEffect, MobEffect> SMOKE_BLIND =
            EFFECTS.register("smoke_blind", () -> new PlainEffect(MobEffectCategory.HARMFUL, 0x4A4A52));

    public static final DeferredHolder<MobEffect, MobEffect> DAZZLED = EFFECTS.register("dazzled", DazzledEffect::new);
    public static final DeferredHolder<MobEffect, MobEffect> RUBBER_PROPS =
            EFFECTS.register("rubber_props", () -> new PlainEffect(MobEffectCategory.HARMFUL, 0xF2A0C8));
    static final ResourceKey<DamageType> SIGNATURE_DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE, id("signature"));
    public static final ResourceKey<DamageType> BLAST_DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE, id("blast"));

    private Arms() {}

    static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(CrawlMode.MOD_ID, path);
    }

    private static <T> Supplier<AttachmentType<T>> momentary(String name) {
        return ATTACHMENTS.register(name, () -> AttachmentType.<T>builder(Arms::nothingByDefault).build());
    }

    private static <T> T nothingByDefault() {
        throw new IllegalStateException("There only once something set it");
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
        ATTACHMENTS.register(modBus);
        EFFECTS.register(modBus);
        ENTITIES.register(modBus);
        ITEMS.register(modBus);
        StuntDouble.register(hooks::rescue);
        LastingCooldowns.register();
        HeldAbilities.register();
        LastingAbilities.register();
        Tricks.register();
        Flung.register();
        Bond.register();
        Loan.register();
        NeoForge.EVENT_BUS.addListener(Arms::keepBlindMonstersBlind);
        NeoForge.EVENT_BUS.addListener(Arms::softenRubberBlows);
    }

    private static void keepBlindMonstersBlind(LivingChangeTargetEvent event) {
        if (event.getNewAboutToBeSetTarget() != null
                && (event.getEntity().hasEffect(SMOKE_BLIND) || event.getEntity().hasEffect(DAZZLED))) {
            event.setCanceled(true);
        }
    }

    private static void softenRubberBlows(LivingIncomingDamageEvent event) {
        if (event.getSource().getEntity() instanceof LivingEntity attacker && attacker.hasEffect(RUBBER_PROPS)) {
            ARSENAL.explosives().stream().map(Explosive::payload).filter(Payload.Disarm.class::isInstance).map(Payload.Disarm.class::cast)
                    .findFirst().ifPresent(props ->
                            event.setAmount((float) props.blow(event.getAmount(), Monsters.isBoss(attacker))));
        }
    }

    static void wasted(ServerPlayer thrower, ItemStack explosive) {}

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

    private static final class PlainEffect extends MobEffect {
        PlainEffect(MobEffectCategory category, int colour) {
            super(category, colour);
        }
    }
}
