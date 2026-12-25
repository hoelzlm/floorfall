package dev.crawlmode.calling;

import dev.crawlmode.combat.Monsters;
import dev.crawlmode.creature.Allegiance;
import dev.crawlmode.engine.calling.Passive;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

final class Crew {
    private static final int HURT_AGAIN_BELOW = 10;
    private static final int LOOKS_EVERY = 10;

    private final CallingHooks hooks;
    private final Later later = new Later();
    private final List<Memory<?>> memories = new ArrayList<>();

    Crew(CallingHooks hooks) {
        this.hooks = hooks;
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> memories.forEach(Memory::forgetAll));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> forget(event.getEntity().getUUID()));
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post event) -> {
            if (event.getEntity() instanceof ServerPlayer crawler && crawler.tickCount % LOOKS_EVERY == 0
                    && hooks.passive(crawler.getUUID()).isEmpty()) {
                forget(crawler.getUUID());
            }
        });
    }

    CallingHooks hooks() {
        return hooks;
    }

    Later later() {
        return later;
    }

    <T> Memory<T> memory(Supplier<T> blank) {
        Memory<T> memory = new Memory<>(blank);
        memories.add(memory);
        return memory;
    }

    private void forget(UUID crawler) {
        memories.forEach(memory -> memory.forget(crawler));
    }

    <T extends Passive> Optional<T> passive(Entity entity, Class<T> kind) {
        return entity instanceof ServerPlayer crawler && !crawler.isSpectator()
                ? hooks.passive(crawler.getUUID()).filter(kind::isInstance).map(kind::cast) : Optional.empty();
    }

    static Optional<ServerPlayer> striker(LivingIncomingDamageEvent event) {
        LivingEntity monster = event.getEntity();
        return event.getSource().is(DamageTypes.PLAYER_ATTACK) && event.getSource().getEntity() instanceof ServerPlayer crawler
                && Monsters.isMonster(monster) && !isStillHurting(monster) ? Optional.of(crawler) : Optional.empty();
    }

    static boolean isStillHurting(LivingEntity monster) {
        return monster.damageCooldownTime > HURT_AGAIN_BELOW;
    }

    static Optional<ServerPlayer> killer(LivingDeathEvent event) {
        return event.getSource().getEntity() instanceof ServerPlayer crawler && Monsters.isMonster(event.getEntity())
                && !Allegiance.isUnpaid(event.getEntity()) ? Optional.of(crawler) : Optional.empty();
    }

    static Optional<LivingEntity> culprit(LivingDamageEvent.Post event) {
        return event.getSource().getEntity() instanceof LivingEntity monster && Monsters.isMonster(monster)
                && event.getInflictedDamage() > 0 ? Optional.of(monster) : Optional.empty();
    }
}
