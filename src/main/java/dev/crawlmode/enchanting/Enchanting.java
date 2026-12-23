package dev.crawlmode.enchanting;

import com.mojang.serialization.MapCodec;
import dev.crawlmode.CrawlMode;
import dev.crawlmode.engine.homing.Homing;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.enchantment.effects.EnchantmentEntityEffect;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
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

    static final DeferredHolder<AttachmentType<?>, AttachmentType<Homing>> HOMING =
            ATTACHMENTS.register("homing", () -> AttachmentType.<Homing>builder(() -> {
                throw new IllegalStateException("A projectile homes only once something made it");
            }).build());
    private static final Holder<MobEffect> SPOILED =
            MOB_EFFECTS.register("spoiled", () -> new SpoiledEffect(MobEffectCategory.HARMFUL, SPOILED_COLOUR));

    private Enchanting() {}

    public static void register(IEventBus modBus) {
        ENTITY_EFFECTS.register("seek", () -> SeekEffect.CODEC);
        ENTITY_EFFECTS.register(modBus);
        ATTACHMENTS.register(modBus);
        MOB_EFFECTS.register(modBus);
        NeoForge.EVENT_BUS.addListener(SeekingProjectiles::steer);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, SeekingProjectiles::stop);
        NeoForge.EVENT_BUS.addListener(Enchanting::keepSpoiledUnhealed);
        NeoForge.EVENT_BUS.addListener(EnchantmentDescriptions::describe);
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
