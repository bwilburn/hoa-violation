package network.wilburn.hoaviolation.block;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

import network.wilburn.hoaviolation.HoaViolation;

/** A toilet with dirt in the bowl. Holds one plant; an empty hand flushes it; sneak + empty hand takes the plant out. */
public class ToiletBlock extends DecorBlock implements EntityBlock {
    public ToiletBlock(Properties properties, int halfWidth, int height) {
        super(properties, halfWidth, height);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new PlanterBlockEntity(pos, state);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty() || !(level.getBlockEntity(pos) instanceof PlanterBlockEntity planter)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!PlanterBlockEntity.isPlant(stack)) {
            if (!level.isClientSide && stack.getItem() instanceof net.minecraft.world.item.BlockItem) {
                player.displayClientMessage(Component.translatable("message.hoaviolation.planter_wrong"), true);
            }
            return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        }
        if (!planter.getPlant().isEmpty()) {
            return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide) {
            planter.setPlant(stack.copyWithCount(1));
            stack.consume(1, player);
            level.playSound(null, pos, SoundEvents.GRASS_PLACE, SoundSource.BLOCKS, 1.0f, 1.0f);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        if (player.isShiftKeyDown() && level.getBlockEntity(pos) instanceof PlanterBlockEntity planter
                && !planter.getPlant().isEmpty()) {
            Block.popResource(level, pos.above(), planter.getPlant());
            planter.setPlant(ItemStack.EMPTY);
        } else {
            level.playSound(null, pos, HoaViolation.TOILET_FLUSH.get(), SoundSource.BLOCKS, 0.9f, 1.0f);
        }
        return InteractionResult.CONSUME;
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof PlanterBlockEntity planter
                && !planter.getPlant().isEmpty()) {
            Block.popResource(level, pos, planter.getPlant());
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
