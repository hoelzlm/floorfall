package dev.crawlmode.adapter;

import dev.crawlmode.CrawlMode;
import dev.crawlmode.arms.ThrownExplosive;
import dev.crawlmode.engine.Effect;
import dev.crawlmode.engine.Event;
import dev.crawlmode.engine.LootItem;
import dev.crawlmode.engine.LootTier;
import dev.crawlmode.engine.boss.Bosses;
import dev.crawlmode.engine.faction.Rank;
import dev.crawlmode.engine.npc.Belongings;
import dev.crawlmode.engine.npc.NpcService;
import dev.crawlmode.engine.npc.Tips;
import dev.crawlmode.engine.trade.ShopRules;
import dev.crawlmode.network.ChooseOfferPayload;
import dev.crawlmode.network.CloseShopPayload;
import dev.crawlmode.network.ShopPayload;
import dev.crawlmode.npc.CrawlNpc;
import dev.crawlmode.npc.NpcTypes;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

final class NpcAdapter {
    private static final double TALKING_DISTANCE = 8;

    private NpcAdapter() {}

    static void register(IEventBus modBus, Consumer<Event> events) {
        modBus.addListener((RegisterPayloadHandlersEvent event) -> event.registrar(CrawlMode.PROTOCOL_VERSION)
                .playToClient(ShopPayload.TYPE, ShopPayload.CODEC)
                .playToServer(ChooseOfferPayload.TYPE, ChooseOfferPayload.CODEC, (payload, context) -> context.enqueueWork(
                        () -> events.accept(choice((ServerPlayer) context.player(), payload.offer()))))
                .playBidirectional(CloseShopPayload.TYPE, CloseShopPayload.CODEC, (payload, context) -> context.enqueueWork(
                        () -> events.accept(new Event.ShopLeft(context.player().getUUID())))));
        NeoForge.EVENT_BUS.addListener((PlayerInteractEvent.EntityInteract event) -> {
            if (!(event.getTarget() instanceof CrawlNpc npc)) {
                return;
            }
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
            if (event.getEntity() instanceof ServerPlayer crawler && event.getHand() == InteractionHand.MAIN_HAND) {
                npc.greet();
                events.accept(new Event.NpcTalkedTo(crawler.getUUID(), npc.traits().id(), belongings(crawler)));
            }
        });
    }

    static NpcService loadService() {
        return new NpcService(NpcTypes.NPCS, Tips.shipped(),
                ShopRules.shipped(NpcTypes.NPCS));
    }

    private static Belongings belongings(ServerPlayer crawler) {
        int boxes = Stream.of(LootTier.values()).mapToInt(tier -> crawler.getInventory().countItem(LootBoxAdapter.stack(tier).getItem())).sum();
        return new Belongings(coinsOf(crawler), boxes, crawler.getInventory().countItem(NpcTypes.PET_EGG.get()));
    }

    private static int coinsOf(ServerPlayer crawler) {
        return crawler.getInventory().countItem(NpcTypes.COIN.get());
    }

    private static Event choice(ServerPlayer crawler, int offer) {
        Set<String> nearby = crawler.level().getEntitiesOfClass(CrawlNpc.class, crawler.getBoundingBox().inflate(TALKING_DISTANCE))
                .stream().map(npc -> npc.traits().id()).collect(Collectors.toSet());
        return new Event.OfferChosen(crawler.getUUID(), offer, coinsOf(crawler), nearby);
    }

    static void spawn(ServerLevel level, String id, BlockPos at, float yaw) {
        CrawlNpc npc = NpcTypes.all().get(id).get().create(level, EntitySpawnReason.EVENT);
        npc.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, yaw, 0F);
        npc.setYHeadRot(yaw);
        npc.setYBodyRot(yaw);
        level.addFreshEntity(npc);
    }

    static Optional<Event> looted(LivingDeathEvent death) {
        return KillCredit.of(death).flatMap(crawler -> tagged(death.getEntity(), Bosses.PAY_TAG)
                .or(() -> tagged(death.getEntity(), Rank.MOB_TAG)).map(rank -> new Event.MonsterLooted(crawler.getUUID(), death.getEntity().getUUID(), rank,
                        death.getSource().getDirectEntity() instanceof ThrownExplosive bomb ? bomb.coinsTimes() : 1,
                        KillCredit.near(death.getEntity()))));
    }

    private static Optional<String> tagged(Entity entity, String prefix) {
        return entity.entityTags().stream().filter(tag -> tag.startsWith(prefix)).map(tag -> tag.substring(prefix.length())).findFirst();
    }

    static void dropCoins(MinecraftServer server, Effect.DropCoins drop) {
        for (ServerLevel level : server.getAllLevels()) {
            Entity monster = level.getEntity(drop.monster());
            if (monster != null) {
                stacks(drop.coins()).forEach(stack -> monster.spawnAtLocation(level, stack));
                return;
            }
        }
    }

    private static Stream<ItemStack> stacks(int coins) {
        int most = NpcTypes.COIN.toStack().getMaxStackSize();
        return Stream.iterate(coins, left -> left > 0, left -> left - most).map(left -> NpcTypes.COIN.toStack(Math.min(most, left)));
    }

    static void giveCoins(MinecraftServer server, Effect.GiveCoins give) {
        ServerPlayer player = server.getPlayerList().getPlayer(give.crawler());
        if (player != null) {
            stacks(give.coins()).forEach(stack -> Inventories.giveAsideOrDrop(player, stack));
            player.level().playSound(null, player.blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.4F, 1.5F);
        }
    }

    static void say(MinecraftServer server, Effect.NpcSays says) {
        ServerPlayer player = server.getPlayerList().getPlayer(says.crawler());
        if (player != null) {
            player.sendSystemMessage(Component.empty()
                    .append(NpcTypes.all().get(says.npc()).get().getDescription().copy().withStyle(ChatFormatting.GOLD))
                    .append(Component.literal(": " + says.text())));
        }
    }

    static void showShop(MinecraftServer server, Effect.ShowShop show, Function<LootItem, ItemStack> stacks) {
        send(server, show.crawler(), new ShopPayload(show.shop().trader(), show.shop().offers().stream()
                .map(offer -> new ShopPayload.Line(stacks.apply(offer.goods()), offer.price(), offer.left())).toList()));
    }

    static void closeShop(MinecraftServer server, Effect.CloseShop close) {
        send(server, close.crawler(), new CloseShopPayload());
    }

    static void takeCoins(MinecraftServer server, Effect.TakeCoins take) {
        Optional.ofNullable(server.getPlayerList().getPlayer(take.crawler())).ifPresent(player -> {
            player.getInventory().clearOrCountMatchingItems(stack -> stack.is(NpcTypes.COIN.get()), false, take.coins(),
                    player.inventoryMenu.getCraftSlots());
            player.level().playSound(null, player.blockPosition(), SoundEvents.CHAIN_PLACE, SoundSource.PLAYERS, 0.8F, 1.7F);
        });
    }

    private static void send(MinecraftServer server, UUID crawler, CustomPacketPayload payload) {
        ServerPlayer player = server.getPlayerList().getPlayer(crawler);
        if (player != null) {
            PacketDistributor.sendToPlayer(player, payload);
        }
    }
}
