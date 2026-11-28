package network.wilburn.hoaviolation.block;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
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
import network.wilburn.hoaviolation.net.HoaNetwork;

/**
 * Placing a mailbox joins the HOA: it claims the lot around it. Right-click it to take out a notice (it opens to be read),
 * or, when it's empty, to see the lot's tackiness meter. Break it to leave; any notices still in it fall out.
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
        if (!(level instanceof ServerLevel server) || !(level.getBlockEntity(pos) instanceof MailboxBlockEntity mailbox)
                || !(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResult.PASS;
        }
        level.playSound(null, pos, SoundEvents.IRON_TRAPDOOR_OPEN, SoundSource.BLOCKS, 0.6f, 1.4f);
        CompoundTag notice = mailbox.takePending();
        if (notice != null) {
            NoticeItem.give(player, notice);
            HoaNetwork.send(serverPlayer, new HoaNetwork.ShowNotice(notice));
        } else {
            int radius = Config.LOT_RADIUS.get();
            LotSurvey.Result result = LotSurvey.survey(server, pos, radius);
            HoaNetwork.MailboxStatus status = new HoaNetwork.MailboxStatus(mailbox.getOwnerName(), result.tackiness(),
                    Config.TACKINESS_LIMIT.get(), result.overgrownPercent(), Config.OVERGROWN_PERCENT.get(), radius);
            if (!HoaNetwork.send(serverPlayer, status)) {
                player.displayClientMessage(Component.translatable("message.hoaviolation.mailbox_summary", status.owner(),
                        status.tackiness(), Component.translatable("mailbox.hoaviolation.band." + LotSurvey.band(status.tackiness())),
                        status.limit(), status.overgrownPercent()), false);
            }
        }
        if (mailbox.pendingCount() == 0 && state.getValue(FLAG)) {
            level.setBlock(pos, state.setValue(FLAG, false), Block.UPDATE_ALL);
        }
        return InteractionResult.CONSUME;
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof MailboxBlockEntity mailbox) {
            for (CompoundTag notice = mailbox.takePending(); notice != null; notice = mailbox.takePending()) {
                Block.popResource(level, pos, NoticeItem.of(notice));
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
