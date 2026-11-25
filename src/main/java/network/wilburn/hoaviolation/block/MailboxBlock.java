package network.wilburn.hoaviolation.block;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;

import network.wilburn.hoaviolation.Config;
import network.wilburn.hoaviolation.HoaViolation;
import network.wilburn.hoaviolation.hoa.LotSurvey;
import network.wilburn.hoaviolation.item.NoticeItem;

/**
 * Placing a mailbox joins the HOA: it claims the lot around it. Right-click it to see how the lot is doing
 * and to collect any notices left in it. Break it to leave.
 */
public class MailboxBlock extends DecorBlock implements EntityBlock {
    public static final BooleanProperty FLAG = BooleanProperty.create("flag");

    public MailboxBlock(Properties properties, int halfWidth, int height) {
        super(properties, halfWidth, height);
        this.registerDefaultState(this.defaultBlockState().setValue(FLAG, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(FLAG);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new MailboxBlockEntity(pos, state);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide || type != HoaViolation.MAILBOX_BE.get()) {
            return null;
        }
        return (BlockEntityTicker<T>) (BlockEntityTicker<MailboxBlockEntity>) MailboxBlockEntity::serverTick;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide && placer instanceof Player player && level.getBlockEntity(pos) instanceof MailboxBlockEntity mailbox) {
            mailbox.setOwner(player);
            player.displayClientMessage(Component.translatable("message.hoaviolation.mailbox_claimed", Config.LOT_RADIUS.get()), false);
        }
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        if (!(level instanceof ServerLevel server) || !(level.getBlockEntity(pos) instanceof MailboxBlockEntity mailbox)) {
            return InteractionResult.PASS;
        }
        level.playSound(null, pos, SoundEvents.IRON_TRAPDOOR_OPEN, SoundSource.BLOCKS, 0.6f, 1.4f);
        CompoundTag notice = mailbox.takePending();
        if (notice != null) {
            NoticeItem.give(player, notice);
            player.displayClientMessage(Component.translatable("message.hoaviolation.mailbox_notice"), false);
        }
        if (mailbox.pendingCount() == 0 && state.getValue(FLAG)) {
            level.setBlock(pos, state.setValue(FLAG, false), Block.UPDATE_ALL);
        }
        LotSurvey.Result result = LotSurvey.survey(server, pos, Config.LOT_RADIUS.get());
        player.displayClientMessage(Component.translatable("message.hoaviolation.mailbox_owner", mailbox.getOwnerName()), false);
        player.displayClientMessage(Component.translatable("message.hoaviolation.mailbox_status",
                result.tackiness(),
                Component.translatable("message.hoaviolation.band." + LotSurvey.band(result.tackiness())),
                Config.TACKINESS_LIMIT.get(), result.overgrownPercent()), false);
        return InteractionResult.CONSUME;
    }
}
