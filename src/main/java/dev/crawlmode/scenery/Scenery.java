package dev.crawlmode.scenery;

import dev.crawlmode.CrawlMode;
import java.util.function.Function;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class Scenery {
    private static final float NEVER_BREAKS = -1;
    private static final float NEVER_BURSTS = 3_600_000;
    private static final int SIGNAL_CLOSED = 7;
    private static final int BRIGHT = 15;
    private static final int WINDOW_LIGHT = 12;
    private static final int EMBLEM_LIGHT = 9;
    private static final int THIN = 1;
    private static final int FULL = 16;

    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(CrawlMode.MOD_ID);

    public static final DeferredBlock<SignalLamp> SIGNAL_LAMP = built("signal_lamp", SignalLamp::new,
            properties -> properties.lightLevel(state -> state.getValue(SignalLamp.OPEN) ? BRIGHT : SIGNAL_CLOSED));
    public static final DeferredBlock<Hearth> HEARTH = built("hearth", Hearth::new, properties -> properties.lightLevel(state -> BRIGHT));
    public static final DeferredBlock<Block> LIT_WINDOW = built("lit_window", Block::new, properties -> properties.lightLevel(state -> WINDOW_LIGHT));
    public static final DeferredBlock<FacingScenery> HOUSE_EMBLEM = built("house_emblem", properties -> new FacingScenery(properties, FULL),
            properties -> properties.lightLevel(state -> EMBLEM_LIGHT));
    public static final DeferredBlock<FacingScenery> AWNING = open("awning", FULL);
    public static final DeferredBlock<FacingScenery> HOUSE_SIGN = open("house_sign", FULL);
    public static final DeferredBlock<FacingScenery> DOORMAT = open("doormat", THIN);

    private Scenery() {}

    private static <B extends Block> DeferredBlock<B> built(String name, Function<BlockBehaviour.Properties, B> block,
            Function<BlockBehaviour.Properties, BlockBehaviour.Properties> more) {
        return BLOCKS.registerBlock(name, block, () -> more.apply(BlockBehaviour.Properties.of().strength(NEVER_BREAKS, NEVER_BURSTS).noLootTable()
                .pushReaction(PushReaction.IMMOVEABLE).sound(SoundType.WOOD).isValidSpawn((state, level, pos, type) -> false)));
    }

    private static DeferredBlock<FacingScenery> open(String name, int height) {
        return built(name, properties -> new FacingScenery(properties, height), properties -> properties.noCollision().noOcclusion());
    }

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
    }
}
