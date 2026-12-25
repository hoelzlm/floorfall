package dev.crawlmode.adapter;

import dev.crawlmode.combat.LoadedBlocks;
import dev.crawlmode.engine.Effect;
import dev.crawlmode.engine.Event;
import dev.crawlmode.engine.pet.PetState;
import dev.crawlmode.npc.CrawlPet;
import dev.crawlmode.npc.NpcTypes;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

final class PetAdapter {
    private static final int CHECK_INTERVAL_TICKS = 20;
    private static final double LOST_FROM = 32;
    private static final int SPAWN_REACH = 2;

    private PetAdapter() {}

    static void register(Consumer<Event> events) {
        NeoForge.EVENT_BUS.addListener((PlayerInteractEvent.RightClickItem event) -> {
            if (!event.getItemStack().is(NpcTypes.PET_EGG.get())) {
                return;
            }
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
            if (event.getEntity() instanceof ServerPlayer crawler) {
                events.accept(new Event.PetEggUsed(crawler.getUUID()));
            }
        });
        NeoForge.EVENT_BUS.addListener((LivingDeathEvent event) -> {
            if (event.getEntity() instanceof CrawlPet pet && pet.getOwnerReference() != null) {
                event.setCanceled(true);
                pet.setHealth(1);
                events.accept(new Event.PetDowned(pet.getOwnerReference().getUUID()));
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerChangedDimensionEvent event) ->
                events.accept(new Event.CrawlerArrived(event.getEntity().getUUID())));
    }

    static void tick(MinecraftServer server, Function<UUID, Optional<PetState>> pets) {
        if (server.getTickCount() % CHECK_INTERVAL_TICKS != 0) {
            return;
        }
        for (ServerPlayer crawler : server.getPlayerList().getPlayers()) {
            pets.apply(crawler.getUUID()).ifPresent(state -> bring(server, crawler, state));
        }
    }

    static void show(MinecraftServer server, Effect.ShowPet show) {
        ServerPlayer crawler = server.getPlayerList().getPlayer(show.crawler());
        if (crawler != null) {
            bring(server, crawler, show.pet());
        }
    }

    private static void bring(MinecraftServer server, ServerPlayer crawler, PetState state) {
        List<CrawlPet> known = find(server, crawler.getUUID());
        Optional<CrawlPet> here = known.stream().filter(pet -> pet.level() == crawler.level()
                && (state.resting() || pet.distanceToSqr(crawler) <= LOST_FROM * LOST_FROM)).findFirst();
        float health = known.stream().findFirst().map(pet -> pet.getHealth() / pet.getMaxHealth()).orElse(1F);
        known.stream().filter(pet -> here.isEmpty() || here.get() != pet).forEach(CrawlPet::discard);
        if (here.isPresent()) {
            here.get().take(state);
            return;
        }
        ServerLevel level = crawler.level();
        CrawlPet pet = NpcTypes.PET.get().create(level, EntitySpawnReason.EVENT);
        pet.setUUID(idOf(crawler.getUUID()));
        pet.setTame(true, false);
        pet.setOwner(crawler);
        pet.setCustomName(Component.translatable("entity.crawlmode.pet_of", crawler.getDisplayName(), pet.getType().getDescription()));
        pet.take(state);
        if (!state.resting()) {
            pet.setHealth(pet.getMaxHealth() * health);
        }
        pet.snapTo(spotNear(crawler, pet), crawler.getYRot(), 0F);
        level.addFreshEntity(pet);
    }

    private static Vec3 spotNear(ServerPlayer crawler, CrawlPet pet) {
        BlockPos centre = crawler.blockPosition();
        for (int reach = 1; reach <= SPAWN_REACH; reach++) {
            for (BlockPos at : BlockPos.betweenClosed(centre.offset(-reach, 0, -reach), centre.offset(reach, 0, reach))) {
                Vec3 spot = Vec3.atBottomCenterOf(at);
                boolean ground = !LoadedBlocks.at(crawler.level(), at.below()).getCollisionShape(crawler.level(), at.below()).isEmpty();
                if (!at.equals(centre) && ground && crawler.level().noCollision(pet, pet.getDimensions(pet.getPose()).makeBoundingBox(spot))) {
                    return spot;
                }
            }
        }
        return crawler.position();
    }

    static void consumeEgg(MinecraftServer server, Effect.ConsumePetEgg consume) {
        ServerPlayer crawler = server.getPlayerList().getPlayer(consume.crawler());
        if (crawler == null) {
            return;
        }
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack held = crawler.getItemInHand(hand);
            if (held.is(NpcTypes.PET_EGG.get())) {
                held.consume(1, crawler);
                break;
            }
        }
        crawler.level().playSound(null, crawler.blockPosition(), SoundEvents.TURTLE_EGG_HATCH, SoundSource.PLAYERS, 1F, 0.8F);
        crawler.level().sendParticles(ParticleTypes.HAPPY_VILLAGER, crawler.getX(), crawler.getY() + 1, crawler.getZ(), 20, 0.8, 0.5, 0.8, 0);
    }

    static void dismiss(MinecraftServer server, UUID crawler) {
        find(server, crawler).forEach(CrawlPet::discard);
    }

    private static List<CrawlPet> find(MinecraftServer server, UUID crawler) {
        UUID id = idOf(crawler);
        List<CrawlPet> found = new ArrayList<>();
        for (ServerLevel level : server.getAllLevels()) {
            if (level.getEntity(id) instanceof CrawlPet pet) {
                found.add(pet);
            }
        }
        return found;
    }

    private static UUID idOf(UUID crawler) {
        return UUID.nameUUIDFromBytes(("pet of " + crawler).getBytes(StandardCharsets.UTF_8));
    }
}
