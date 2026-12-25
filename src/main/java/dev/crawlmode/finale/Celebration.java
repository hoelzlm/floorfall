package dev.crawlmode.finale;

import dev.crawlmode.CrawlMode;
import it.unimi.dsi.fastutil.ints.IntList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.FireworkExplosion;
import net.minecraft.world.item.component.Fireworks;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public final class Celebration {
    private static final int LASTS = 260;
    private static final int PAUSE = 13;
    private static final int GRAND_LASTS = 420;
    private static final int GRAND_PAUSE = 5;
    private static final double NEAREST = 9;
    private static final double SPREAD = 9;
    private static final List<FireworkExplosion.Shape> SHAPES = List.of(FireworkExplosion.Shape.LARGE_BALL, FireworkExplosion.Shape.STAR,
            FireworkExplosion.Shape.BURST);
    private static final IntList COLOURS = IntList.of(0xFFD76A, 0xD8302B, 0xFFFAF0, 0x4FB8FF, 0xA06BFF, 0xFF9FB5);
    private static final IntList FADES = IntList.of(0xFFF6C8);

    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, CrawlMode.MOD_ID);
    private static final Supplier<AttachmentType<Celebration>> CELEBRATION =
            ATTACHMENTS.register("celebration", () -> AttachmentType.builder(Celebration::new).build());

    private int left;
    private int pause = PAUSE;

    private Celebration() {}

    public static void register(IEventBus modBus) {
        ATTACHMENTS.register(modBus);
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post event) -> {
            if (event.getEntity() instanceof ServerPlayer winner && winner.level().dimension() == Level.OVERWORLD) {
                winner.getExistingData(CELEBRATION).ifPresent(celebration -> celebration.tick(winner));
            }
        });
    }

    public static void start(ServerPlayer winner) {
        winner.getData(CELEBRATION).goOnFor(LASTS, PAUSE);
    }

    public static void startTheGrandFinale(ServerPlayer winner) {
        winner.getData(CELEBRATION).goOnFor(GRAND_LASTS, GRAND_PAUSE);
    }

    private void goOnFor(int ticks, int every) {
        left = ticks;
        pause = every;
    }

    private void tick(ServerPlayer winner) {
        if (left > 0 && left-- % pause == 0) {
            launch(winner.level(), winner);
        }
    }

    private static void launch(ServerLevel level, ServerPlayer winner) {
        RandomSource random = winner.getRandom();
        double turn = random.nextDouble() * 2 * Math.PI;
        double away = NEAREST + random.nextDouble() * SPREAD;
        BlockPos ground = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING,
                BlockPos.containing(winner.getX() + Math.cos(turn) * away, 0, winner.getZ() + Math.sin(turn) * away));
        ItemStack rocket = new ItemStack(Items.FIREWORK_ROCKET);
        rocket.set(DataComponents.FIREWORKS, new Fireworks(1 + random.nextInt(2), List.of(new FireworkExplosion(
                SHAPES.get(random.nextInt(SHAPES.size())), IntList.of(COLOURS.getInt(random.nextInt(COLOURS.size())),
                COLOURS.getInt(random.nextInt(COLOURS.size()))), FADES, random.nextBoolean(), true))));
        level.addFreshEntity(new FireworkRocketEntity(level, ground.getX() + 0.5, ground.getY() + 0.5, ground.getZ() + 0.5, rocket));
    }
}
