package dev.crawlmode.ending;

import dev.crawlmode.CrawlMode;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class Hollow extends Block {
    public static final BooleanProperty BEARS = BooleanProperty.create("bears");
    public static final IntegerProperty GLOOM = IntegerProperty.create("gloom", 0, 3);
    public static final TagKey<Block> BREAKS_OPEN = TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath(CrawlMode.MOD_ID, "breaks_open"));
    private static final float NEVER_BREAKS = -1;
    private static final float NEVER_BURSTS = 3_600_000;

    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(CrawlMode.MOD_ID);
    public static final DeferredBlock<Hollow> BLOCK = BLOCKS.registerBlock("hollow", Hollow::new,
            () -> BlockBehaviour.Properties.of().strength(NEVER_BREAKS, NEVER_BURSTS).noLootTable().noOcclusion().noTerrainParticles()
                    .pushReaction(PushReaction.IMMOVEABLE).isValidSpawn((state, level, pos, type) -> false)
                    .isSuffocating((state, level, pos) -> false).isViewBlocking((state, level, pos, view) -> false));

    public Hollow(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(BEARS, true).setValue(GLOOM, 0));
    }

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
    }

    public static BlockState inPlaceOf(boolean bears, int gloom) {
        return BLOCK.get().defaultBlockState().setValue(BEARS, bears).setValue(GLOOM, gloom);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BEARS, GLOOM);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.empty();
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(BEARS) ? Shapes.block() : Shapes.empty();
    }

    @Override
    protected boolean propagatesSkylightDown(BlockState state) {
        return state.getValue(GLOOM) == 0;
    }

    @Override
    protected int getLightDampening(BlockState state) {
        return state.getValue(GLOOM);
    }

    @Override
    protected float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {
        return 1;
    }
}
