package dev.crawlmode.enchanting;

import com.mojang.serialization.MapCodec;
import dev.crawlmode.CrawlMode;
import dev.crawlmode.combat.Monsters;
import dev.crawlmode.engine.homing.Homing;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.enchantment.ConditionalEffect;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.effects.EnchantmentEntityEffect;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingHealEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public final class Enchanting {
    private static final int SPOILED_COLOUR = 0x7A8B3C;

    private static final DeferredRegister<MapCodec<? extends EnchantmentEntityEffect>> ENTITY_EFFECTS =
            DeferredRegister.create(Registries.ENCHANTMENT_ENTITY_EFFECT_TYPE, CrawlMode.MOD_ID);
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, CrawlMode.MOD_ID);
    private static final DeferredRegister<MobEffect> MOB_EFFECTS =
            DeferredRegister.create(Registries.MOB_EFFECT, CrawlMode.MOD_ID);

    private static final DeferredRegister<MapCodec<? extends LootItemCondition>> CONDITIONS =
            DeferredRegister.create(Registries.LOOT_CONDITION_TYPE, CrawlMode.MOD_ID);
    private static final DeferredRegister.DataComponents EFFECT_COMPONENTS =
            DeferredRegister.createDataComponents(Registries.ENCHANTMENT_EFFECT_COMPONENT_TYPE, CrawlMode.MOD_ID);

    private static final Supplier<DataComponentType<List<ConditionalEffect<EnchantmentEntityEffect>>>> ON_KILL =
            EFFECT_COMPONENTS.registerComponentType("kill",
                    builder -> builder.persistent(ConditionalEffect.codec(EnchantmentEntityEffect.CODEC).listOf()));
    static final DeferredHolder<AttachmentType<?>, AttachmentType<Homing>> HOMING =
            ATTACHMENTS.register("homing", () -> AttachmentType.<Homing>builder(() -> {
                throw new IllegalStateException("A projectile homes only once something made it");
            }).build());
    private static final Holder<MobEffect> SPOILED =
            MOB_EFFECTS.register("spoiled", () -> new SpoiledEffect(MobEffectCategory.HARMFUL, SPOILED_COLOUR));

    private Enchanting() {}

    public static void register(IEventBus modBus) {
        ENTITY_EFFECTS.register("seek", () -> SeekEffect.CODEC);
        ENTITY_EFFECTS.register("mend", () -> MendEffect.CODEC);
        ENTITY_EFFECTS.register("shove_aside", () -> ShoveAsideEffect.CODEC);
        ENTITY_EFFECTS.register("confetti", () -> ConfettiEffect.CODEC);
        CONDITIONS.register("health", () -> HealthCondition.CODEC);
        ENTITY_EFFECTS.register(modBus);
        CONDITIONS.register(modBus);
        EFFECT_COMPONENTS.register(modBus);
        ATTACHMENTS.register(modBus);
        MOB_EFFECTS.register(modBus);
        NeoForge.EVENT_BUS.addListener(SeekingProjectiles::steer);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, SeekingProjectiles::stop);
        NeoForge.EVENT_BUS.addListener(Enchanting::keepSpoiledUnhealed);
        NeoForge.EVENT_BUS.addListener(EnchantmentDescriptions::describe);
        NeoForge.EVENT_BUS.addListener(Enchanting::afterKill);
    }

    private static void afterKill(LivingDeathEvent event) {
        if (event.getSource().getEntity() instanceof ServerPlayer killer && killer.isAlive() && Monsters.isMonster(event.getEntity())) {
            ServerLevel level = killer.level();
            EnchantmentHelper.runIterationOnEquipment(killer, (enchantment, enchantmentLevel, item) ->
                    enchantment.value().getEffects(ON_KILL.get()).stream()
                            .filter(effect -> effect.matches(Enchantment.entityContext(level, enchantmentLevel, killer, killer.position())))
                            .forEach(effect -> effect.effect().apply(level, enchantmentLevel, item, killer, killer.position())));
        }
    }

    public static void makeHoming(Projectile projectile, Homing homing) {
        projectile.setData(HOMING, homing);
    }

    private static void keepSpoiledUnhealed(LivingHealEvent event) {
        if (event.getEntity().hasEffect(SPOILED)) {
            event.setCanceled(true);
        }
    }

    private static final class SpoiledEffect extends MobEffect {
        SpoiledEffect(MobEffectCategory category, int colour) {
            super(category, colour);
        }
    }
}
