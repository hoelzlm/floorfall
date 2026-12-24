package dev.crawlmode.magic;

import com.mojang.serialization.MapCodec;
import dev.crawlmode.CrawlMode;
import dev.crawlmode.engine.magic.SpellDef;
import dev.crawlmode.engine.magic.SpellRules;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class Magic {
    private static final String TOME_SUFFIX = "_tome";
    private static final int STACK = 16;
    private static final int STAGE_FRIGHT_COLOUR = 0xFFD84A;
    private static final SpellRules RULES = SpellRules.shipped();

    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(CrawlMode.MOD_ID);
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, CrawlMode.MOD_ID);
    private static final DeferredRegister<ParticleType<?>> PARTICLES =
            DeferredRegister.create(Registries.PARTICLE_TYPE, CrawlMode.MOD_ID);
    private static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, CrawlMode.MOD_ID);
    private static final DeferredRegister<MobEffect> MOB_EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT, CrawlMode.MOD_ID);

    public static final Supplier<ParticleType<ColorParticleOption>> RUNE = PARTICLES.register("rune", TintedParticleType::new);
    public static final Supplier<ParticleType<ColorParticleOption>> MOTE = PARTICLES.register("mote", TintedParticleType::new);

    public static final Supplier<EntityType<SpellZone>> ZONE = entity("spell_zone",
            EntityType.Builder.<SpellZone>of(SpellZone::new, MobCategory.MISC).sized(0.5F, 0.5F).clientTrackingRange(6).updateInterval(20));
    public static final Supplier<EntityType<SpellBolt>> BOLT = entity("spell_bolt",
            EntityType.Builder.<SpellBolt>of(SpellBolt::new, MobCategory.MISC).sized(0.35F, 0.35F).clientTrackingRange(6).updateInterval(2));
    public static final Supplier<EntityType<LanternMoth>> MOTH = entity("lantern_moth",
            EntityType.Builder.<LanternMoth>of(LanternMoth::new, MobCategory.MISC).sized(0.4F, 0.4F).clientTrackingRange(6).updateInterval(1));
    public static final Supplier<EntityType<BorrowedHound>> HOUND = entity("borrowed_hound",
            EntityType.Builder.<BorrowedHound>of(BorrowedHound::new, MobCategory.MISC).sized(0.6F, 0.85F).eyeHeight(0.68F)
                    .clientTrackingRange(10));

    public static final Supplier<EntityType<StrayThought>> STRAY_THOUGHT = entity("stray_thought",
            EntityType.Builder.<StrayThought>of(StrayThought::new, MobCategory.MISC).sized(0.5F, 0.5F).clientTrackingRange(6).updateInterval(1));
    public static final Supplier<EntityType<CardboardColleague>> COLLEAGUE = entity("cardboard_colleague",
            EntityType.Builder.<CardboardColleague>of(CardboardColleague::new, MobCategory.MISC).sized(0.6F, 1.8F).eyeHeight(1.62F)
                    .clientTrackingRange(8));

    public static final Holder<MobEffect> STAGE_FRIGHT =
            MOB_EFFECTS.register("stage_fright", () -> new StageFrightEffect(STAGE_FRIGHT_COLOUR));

    static final Supplier<SoundEvent> FIZZLE = sound("spell.fizzle");
    static final Supplier<SoundEvent> LEARN = sound("spell.learn");
    static final Supplier<SoundEvent> RANK_UP = sound("spell.rank_up");
    private static final Map<String, DeferredHolder<SoundEvent, SoundEvent>> VOICES = RULES.spells().stream()
            .collect(Collectors.toUnmodifiableMap(SpellDef::id, spell -> sound("spell." + spell.id())));

    private static final class TintedParticleType extends ParticleType<ColorParticleOption> {
        private TintedParticleType() {
            super(false);
        }

        @Override
        public MapCodec<ColorParticleOption> codec() {
            return ColorParticleOption.codec(this);
        }

        @Override
        public StreamCodec<? super RegistryFriendlyByteBuf, ColorParticleOption> streamCodec() {
            return ColorParticleOption.streamCodec(this);
        }
    }

    private Magic() {}

    public static void register(IEventBus modBus, BiConsumer<UUID, String> tomeRead) {
        RULES.spells().forEach(spell -> ITEMS.registerItem(spell.id() + TOME_SUFFIX,
                properties -> new SpellTomeItem(spell, tomeRead, properties.stacksTo(STACK))));
        ITEMS.register(modBus);
        ENTITIES.register(modBus);
        PARTICLES.register(modBus);
        SOUNDS.register(modBus);
        MOB_EFFECTS.register(modBus);
        modBus.addListener((EntityAttributeCreationEvent event) -> {
            event.put(HOUND.get(), Wolf.createAttributes().build());
            event.put(COLLEAGUE.get(), CardboardColleague.attributes());
        });
        Hexes.register(modBus);
        HexRules.register();
        NeoForge.EVENT_BUS.addListener(StageFrightEffect::keepUntargeting);
        NeoForge.EVENT_BUS.addListener((EntityLeaveLevelEvent event) -> endSpellsOf(event.getEntity(), event.getLevel()));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent event) ->
                endSpellsOf(event.getEntity(), event.getEntity().level()));
    }

    private static void endSpellsOf(Entity leaving, Level left) {
        if (leaving instanceof ServerPlayer caster && left instanceof ServerLevel level) {
            SpellZone.leaveWith(level, caster);
            LanternMoth.leaveWith(level, caster);
            BorrowedHound.leaveWith(level, caster);
            StrayThought.leaveWith(level, caster);
        }
    }

    public static SpellRules rules() {
        return RULES;
    }

    public static Item tome(String spell) {
        return BuiltInRegistries.ITEM.getOptional(id(spell + TOME_SUFFIX)).orElseThrow();
    }

    static SoundEvent voice(String spell) {
        return VOICES.get(spell).get();
    }

    static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(CrawlMode.MOD_ID, path);
    }

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(id(name)));
    }

    private static <T extends Entity> Supplier<EntityType<T>> entity(String name,
            EntityType.Builder<T> builder) {
        return ENTITIES.register(name, () -> builder.noSave().noSummon().noLootTable().fireImmune()
                .build(ResourceKey.create(Registries.ENTITY_TYPE, id(name))));
    }
}
