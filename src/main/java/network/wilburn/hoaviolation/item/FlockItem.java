package network.wilburn.hoaviolation.item;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import network.wilburn.hoaviolation.Adv;
import network.wilburn.hoaviolation.HoaViolation;
import network.wilburn.hoaviolation.block.DecorBlock;
import network.wilburn.hoaviolation.block.FlamingoBlock;
import network.wilburn.hoaviolation.hoa.Lots;

/** Three flamingos in one item: one where you click and two on neighbouring blocks, each facing its own way. */
public class FlockItem extends Item {
    public FlockItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPlaceContext place = new BlockPlaceContext(context);
        BlockPos first = place.getClickedPos();
        BlockState flamingo = HoaViolation.FLAMINGO.get().defaultBlockState();
        Player player = context.getPlayer();
        ItemStack stack = context.getItemInHand();
        if (!place.canPlace() || !flamingo.canSurvive(level, first)
                || (player != null && !player.mayUseItemAt(first, context.getClickedFace(), stack))) {
            return InteractionResult.FAIL;
        }
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        List<BlockPos> spots = new ArrayList<>();
        spots.add(first);
        List<Direction> around = new ArrayList<>(List.of(Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST));
        Collections.shuffle(around, new java.util.Random(level.random.nextLong()));
        for (Direction dir : around) {
            BlockPos pos = first.relative(dir);
            if (spots.size() < 3 && level.getBlockState(pos).canBeReplaced() && level.getFluidState(pos).isEmpty()
                    && flamingo.canSurvive(level, pos) && level.getWorldBorder().isWithinBounds(pos)
                    && (player == null || player.mayUseItemAt(pos, Direction.UP, stack))) {
                spots.add(pos);
            }
        }
        for (BlockPos pos : spots) {
            level.setBlock(pos, flamingo
                    .setValue(DecorBlock.ROTATION, level.random.nextInt(16))
                    .setValue(FlamingoBlock.POSE, level.random.nextInt(3) == 0 ? FlamingoBlock.Pose.DOWN : FlamingoBlock.Pose.UP),
                    Block.UPDATE_ALL);
        }
        // any that didn't fit come back as single flamingos
        int left = 3 - spots.size();
        if (left > 0 && player != null) {
            player.getInventory().placeItemBackInInventory(new ItemStack(HoaViolation.FLAMINGO.get(), left));
        }
        level.playSound(null, first, SoundEvents.BAMBOO_PLACE, SoundSource.BLOCKS, 1.0f, 1.0f);
        if (player != null) {
            stack.consume(1, player);
            Adv.award(player, "curb_appeal");
        }
        if (level instanceof ServerLevel server && player instanceof ServerPlayer serverPlayer) {
            Lots.checkFlock(server, first, serverPlayer);
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.hoaviolation.flock").withStyle(ChatFormatting.GRAY));
    }
}
