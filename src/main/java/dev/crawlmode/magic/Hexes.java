package dev.crawlmode.magic;

import dev.crawlmode.CrawlMode;
import dev.crawlmode.combat.Monsters;
import dev.crawlmode.engine.magic.SpellStrength;
import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public final class Hexes {
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, CrawlMode.MOD_ID);
    private static final Supplier<AttachmentType<Map<Hex, Hold>>> HOLDS = ATTACHMENTS.register("hexes",
            () -> AttachmentType.<Map<Hex, Hold>>builder(() -> new EnumMap<>(Hex.class)).build());
    private static final Supplier<AttachmentType<Boolean>> LOOKS_LIKE_A_CHICKEN = ATTACHMENTS.register("looks_like_a_chicken",
            () -> AttachmentType.builder(() -> false).sync(ByteBufCodecs.BOOL).build());

    private Hexes() {}

    static void register(IEventBus modBus) {
        ATTACHMENTS.register(modBus);
    }

    static void lay(LivingEntity on, Hex hex, SpellZone by, int ticks, SpellStrength strength) {
        lay(on, hex, by, ticks, strength, null);
    }

    static void lay(LivingEntity on, Hex hex, SpellZone by, int ticks, SpellStrength strength, LivingEntity focus) {
        on.getData(HOLDS).put(hex, new Hold(by, on.level().getGameTime() + ticks, strength, focus));
    }

    static Optional<Hold> on(Entity entity, Hex hex) {
        return entity == null ? Optional.empty()
                : entity.getExistingData(HOLDS).map(holds -> holds.get(hex)).filter(Hold::isRunning);
    }

    static boolean has(Entity entity, Hex hex) {
        return on(entity, hex).isPresent();
    }

    public static boolean isTurned(Entity entity) {
        return has(entity, Hex.TURNED);
    }

    public static Optional<UUID> hiredBy(Entity entity) {
        return on(entity, Hex.TURNED).map(hold -> hold.by().caster()).map(Entity::getUUID);
    }

    public static boolean isHarmless(Entity entity) {
        return has(entity, Hex.CRITTER);
    }

    public static boolean mayHarm(Entity attacker, Entity victim) {
        return !isHarmless(attacker) && (!isTurned(attacker) || Monsters.isMonster(victim));
    }

    static boolean isLeftAlone(Entity entity) {
        return isTurned(entity) || isHarmless(entity);
    }

    static void disguise(LivingEntity monster, boolean asAChicken) {
        if (asAChicken) {
            monster.setData(LOOKS_LIKE_A_CHICKEN, true);
        } else {
            monster.removeData(LOOKS_LIKE_A_CHICKEN);
        }
    }

    public static boolean looksLikeAChicken(Entity entity) {
        return entity.getExistingData(LOOKS_LIKE_A_CHICKEN).orElse(false);
    }
}
