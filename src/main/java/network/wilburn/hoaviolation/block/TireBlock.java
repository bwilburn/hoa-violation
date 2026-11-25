package network.wilburn.hoaviolation.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import network.wilburn.hoaviolation.Adv;
import network.wilburn.hoaviolation.HoaViolation;

/**
 * A tire filled with dirt. Right-click with another tire to stack up to three, with a dye to paint the top tire,
 * with a plant to plant it. Sneak + empty hand takes the plant out, or the top tire off.
 */
public class TireBlock extends Block implements EntityBlock {
    public static final IntegerProperty TIRES = IntegerProperty.create("tires", 1, 3);
    private static final VoxelShape[] SHAPES = {
            Block.box(2, 0, 2, 14, 4, 14), Block.box(2, 0, 2, 14, 8, 14), Block.box(2, 0, 2, 14, 12, 14)};

    public TireBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(TIRES, 1));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(TIRES);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new PlanterBlockEntity(pos, state);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES[state.getValue(TIRES) - 1];
    }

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
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty() || !(level.getBlockEntity(pos) instanceof PlanterBlockEntity planter)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        int tires = state.getValue(TIRES);
        if (stack.is(this.asItem())) {
            if (tires >= 3) {
                if (!level.isClientSide) {
                    player.displayClientMessage(Component.translatable("message.hoaviolation.tires_full"), true);
                }
                return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
            }
            if (!level.isClientSide) {
                planter.setPaint(tires, null);
                level.setBlock(pos, state.setValue(TIRES, tires + 1), Block.UPDATE_ALL);
                stack.consume(1, player);
                level.playSound(null, pos, SoundEvents.WOOL_PLACE, SoundSource.BLOCKS, 1.0f, 0.7f);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        if (stack.getItem() instanceof DyeItem dye) {
            if (planter.getPaint(tires - 1) == dye.getDyeColor().getId() + 1) {
                return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
            }
            if (!level.isClientSide) {
                planter.setPaint(tires - 1, dye.getDyeColor());
                stack.consume(1, player);
                level.playSound(null, pos, SoundEvents.DYE_USE, SoundSource.BLOCKS, 1.0f, 1.0f);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        if (PlanterBlockEntity.isPlant(stack) && planter.getPlant().isEmpty()) {
            if (!level.isClientSide) {
                planter.setPlant(stack.copyWithCount(1));
                stack.consume(1, player);
                level.playSound(null, pos, SoundEvents.GRASS_PLACE, SoundSource.BLOCKS, 1.0f, 1.0f);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!player.isShiftKeyDown() || !(level.getBlockEntity(pos) instanceof PlanterBlockEntity planter)) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        int tires = state.getValue(TIRES);
        if (!planter.getPlant().isEmpty()) {
            Block.popResource(level, pos.above(), planter.getPlant());
            planter.setPlant(ItemStack.EMPTY);
        } else if (tires > 1) {
            planter.setPaint(tires - 1, null);
            level.setBlock(pos, state.setValue(TIRES, tires - 1), Block.UPDATE_ALL);
            Block.popResource(level, pos.above(), new ItemStack(this));
        } else {
            return InteractionResult.PASS;
        }
        return InteractionResult.CONSUME;
    }

    /** The loot table drops one tire; the rest of the stack and the plant drop here. */
    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock())) {
            if (level.getBlockEntity(pos) instanceof PlanterBlockEntity planter && !planter.getPlant().isEmpty()) {
                Block.popResource(level, pos, planter.getPlant());
            }
            int extra = state.getValue(TIRES) - 1;
            if (extra > 0) {
                Block.popResource(level, pos, new ItemStack(this, extra));
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }
}
