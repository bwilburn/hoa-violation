package network.wilburn.hoaviolation.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.RotationSegment;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import network.wilburn.hoaviolation.Adv;

/**
 * A lawn decoration: sits on the block below it and faces whoever placed it, squared up with the block grid,
 * or turned to any of 16 angles like a standing sign when placed while sneaking. Most decorations are exactly this; the ones that do something extend it.
 */
public class DecorBlock extends Block {
    public static final IntegerProperty ROTATION = BlockStateProperties.ROTATION_16;

    protected final VoxelShape shape;

    public DecorBlock(Properties properties, int halfWidth, int height) {
        super(properties);
        this.shape = Block.box(8 - halfWidth, 0, 8 - halfWidth, 8 + halfWidth, height, 8 + halfWidth);
        this.registerDefaultState(this.stateDefinition.any().setValue(ROTATION, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(ROTATION);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return this.shape;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Player player = context.getPlayer();
        boolean angled = player != null && player.isShiftKeyDown();
        return this.defaultBlockState().setValue(ROTATION, placedRotation(context.getRotation(), angled));
    }

    /**
     * The rotation a decoration gets when placed by someone looking along {@code yaw}: it faces them, squared up
     * with the block grid, or at any of the 16 angles when {@code angled} (placing while sneaking).
     */
    public static int placedRotation(float yaw, boolean angled) {
        int segment = RotationSegment.convertToSegment(yaw + 180.0f);
        if (angled) {
            return segment;
        }
        return Math.floorMod(Math.round((yaw + 180.0f) / 90.0f), 4) * 4;
    }

    /** Anything you could stand on will hold a decoration. */
    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockPos below = pos.below();
        return !level.getBlockState(below).getCollisionShape(level, below).isEmpty();
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level,
            BlockPos pos, BlockPos neighborPos) {
        if (direction == Direction.DOWN && !state.canSurvive(level, pos)) {
            return Blocks.AIR.defaultBlockState();
        }
        return super.updateShape(state, direction, neighborState, level, pos, neighborPos);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (placer instanceof Player player) {
            Adv.award(player, "curb_appeal");
        }
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(ROTATION, rotation.rotate(state.getValue(ROTATION), 16));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.setValue(ROTATION, mirror.mirror(state.getValue(ROTATION), 16));
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }

    /** The sign-style rotation (0 = south, 4 = west, 8 = north, 12 = east) that faces from one spot to another. */
    public static int rotationToward(BlockPos from, double x, double z) {
        double dx = x - (from.getX() + 0.5);
        double dz = z - (from.getZ() + 0.5);
        float yaw = (float) (Math.atan2(dz, dx) * 180.0 / Math.PI) - 90.0f;
        return RotationSegment.convertToSegment(yaw);
    }
}
