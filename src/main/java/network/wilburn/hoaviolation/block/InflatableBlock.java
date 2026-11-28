package network.wilburn.hoaviolation.block;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import network.wilburn.hoaviolation.Config;
import network.wilburn.hoaviolation.HoaViolation;

/** A lawn inflatable. It fills up at dusk and lies in a heap on the grass all day. */
public class InflatableBlock extends DecorBlock {
    public static final BooleanProperty INFLATED = BooleanProperty.create("inflated");
    private static final VoxelShape FLAT = Block.box(1, 0, 1, 15, 3, 15);

    public InflatableBlock(Properties properties, int halfWidth, int height) {
        super(properties, halfWidth, height);
        this.registerDefaultState(this.defaultBlockState().setValue(INFLATED, true));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(INFLATED);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(INFLATED) ? this.shape : FLAT;
    }

    @Override
    public BlockState getStateForPlacement(net.minecraft.world.item.context.BlockPlaceContext context) {
        BlockState state = super.getStateForPlacement(context);
        return state == null ? null : state.setValue(INFLATED, shouldBeInflated(context.getLevel()));
    }

    /** Dusk to dawn, the same hours a bed works. */
    public static boolean isNight(Level level) {
        long time = level.getDayTime() % 24000L;
        return time >= 12500L && time < 23500L;
    }

    public static boolean shouldBeInflated(Level level) {
        return !Config.INFLATABLES_DEFLATE.get() || isNight(level);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (!level.isClientSide && !state.is(oldState.getBlock())) {
            level.scheduleTick(pos, this, 40);
        }
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        boolean wanted = shouldBeInflated(level);
        if (wanted != state.getValue(INFLATED)) {
            level.setBlock(pos, state.setValue(INFLATED, wanted), Block.UPDATE_ALL);
            level.playSound(null, pos, wanted ? HoaViolation.INFLATE.get() : HoaViolation.DEFLATE.get(),
                    SoundSource.BLOCKS, 0.8f, 0.95f + random.nextFloat() * 0.1f);
        }
        level.scheduleTick(pos, this, this.nextTick(level, pos, random));
    }

    /** How long until the next look at the clock. */
    protected int nextTick(ServerLevel level, BlockPos pos, RandomSource random) {
        return 60 + random.nextInt(40);
    }
}
