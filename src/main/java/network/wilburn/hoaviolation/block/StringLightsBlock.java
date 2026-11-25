package network.wilburn.hoaviolation.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Christmas lights that stay up all year. They hang on the side of whatever is behind them; on a fence,
 * wall or bars they sit back against the rails instead of floating in front.
 */
public class StringLightsBlock extends Block {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty ON_FENCE = BooleanProperty.create("on_fence");

    private static final VoxelShape SOUTH = Block.box(0, 8, 0, 16, 15, 2);
    private static final VoxelShape NORTH = Block.box(0, 8, 14, 16, 15, 16);
    private static final VoxelShape EAST = Block.box(0, 8, 0, 2, 15, 16);
    private static final VoxelShape WEST = Block.box(14, 8, 0, 16, 15, 16);

    public StringLightsBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.SOUTH).setValue(ON_FENCE, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, ON_FENCE);
    }

    private static boolean isThin(BlockState support) {
        return support.is(BlockTags.FENCES) || support.is(BlockTags.WALLS) || support.getBlock() instanceof IronBarsBlock;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction face = context.getClickedFace();
        Direction facing = face.getAxis().isHorizontal() ? face : context.getHorizontalDirection().getOpposite();
        BlockPos behind = context.getClickedPos().relative(facing.getOpposite());
        BlockState state = this.defaultBlockState().setValue(FACING, facing)
                .setValue(ON_FENCE, isThin(context.getLevel().getBlockState(behind)));
        return state.canSurvive(context.getLevel(), context.getClickedPos()) ? state : null;
    }

    /** There has to be something behind the lights to hang them on. */
    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockPos behind = pos.relative(state.getValue(FACING).getOpposite());
        BlockState support = level.getBlockState(behind);
        return !support.isAir() && !support.is(this) && !support.getCollisionShape(level, behind).isEmpty();
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level,
            BlockPos pos, BlockPos neighborPos) {
        if (direction == state.getValue(FACING).getOpposite()) {
            if (!state.canSurvive(level, pos)) {
                return Blocks.AIR.defaultBlockState();
            }
            return state.setValue(ON_FENCE, isThin(neighborState));
        }
        return super.updateShape(state, direction, neighborState, level, pos, neighborPos);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(FACING)) {
            case NORTH -> NORTH;
            case EAST -> EAST;
            case WEST -> WEST;
            default -> SOUTH;
        };
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }
}
