package dev.crawlmode.ending;

import dev.crawlmode.CrawlMode;
import java.util.Locale;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class Hollow extends Block {
    public enum Bears implements StringRepresentable {
        WHOLE, PART, NOTHING;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public static final EnumProperty<Bears> BEARS = EnumProperty.create("bears", Bears.class);
    public static final IntegerProperty GLOOM = IntegerProperty.create("gloom", 0, 3);
    public static final TagKey<Block> BREAKS_OPEN = TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath(CrawlMode.MOD_ID, "breaks_open"));
    private static final float NEVER_BREAKS = -1;
    private static final float NEVER_BURSTS = 3_600_000;

    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(CrawlMode.MOD_ID);
    public static final DeferredBlock<Hollow> BLOCK = BLOCKS.registerBlock("hollow", Hollow::new,
            () -> BlockBehaviour.Properties.of().strength(NEVER_BREAKS, NEVER_BURSTS).noLootTable().noOcclusion().dynamicShape().noTerrainParticles()
                    .pushReaction(PushReaction.IMMOVEABLE).isValidSpawn((state, level, pos, type) -> false)
                    .isSuffocating((state, level, pos) -> false).isViewBlocking((state, level, pos, view) -> false));

    private static volatile Function<BlockPos, BlockState> before = at -> Blocks.AIR.defaultBlockState();

    public Hollow(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(BEARS, Bears.WHOLE).setValue(GLOOM, 0));
    }

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
    }

    public static BlockState inPlaceOf(BlockState state, BlockGetter level, BlockPos at, int gloom) {
        VoxelShape shape = state.getCollisionShape(level, at);
        Bears bears = state.isCollisionShapeFullBlock(level, at) ? Bears.WHOLE : shape.isEmpty() && !state.getBlock().hasDynamicShape() ? Bears.NOTHING : Bears.PART;
        return BLOCK.get().defaultBlockState().setValue(BEARS, bears).setValue(GLOOM, gloom);
    }

    public static void recall(Function<BlockPos, BlockState> stoodThere) {
        before = stoodThere;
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
        return switch (state.getValue(BEARS)) {
            case WHOLE -> Shapes.block();
            case PART -> before.apply(pos).getCollisionShape(level, pos, context);
            case NOTHING -> Shapes.empty();
        };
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
