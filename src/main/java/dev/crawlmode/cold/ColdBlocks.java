package dev.crawlmode.cold;

import dev.crawlmode.CrawlMode;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ColdBlocks {
    private static final float UNBREAKABLE = -1;
    private static final float PROOF = 3_600_000;
    private static final int GLOW = 13;
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(CrawlMode.MOD_ID);

    public static final DeferredBlock<Block> HEATER = BLOCKS.registerBlock("cold_heater", Block::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).strength(UNBREAKABLE, PROOF).noLootTable()
                    .lightLevel(state -> GLOW).sound(SoundType.COPPER));
    public static final DeferredBlock<ConveyorBlock> CONVEYOR = BLOCKS.registerBlock("cold_conveyor", ConveyorBlock::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).strength(3, 6).noLootTable().sound(SoundType.IRON));

    private ColdBlocks() {}

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
    }
}
