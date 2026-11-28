package network.wilburn.hoaviolation.item;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

import network.wilburn.hoaviolation.Config;
import network.wilburn.hoaviolation.HoaViolation;
import network.wilburn.hoaviolation.block.MailboxBlockEntity;
import network.wilburn.hoaviolation.hoa.Lots;

/**
 * A push reel mower. Hold it and walk: it cuts the grass in the 3x3 around your feet. Nothing drops.
 * Mowing an overgrown lot back under the limit before the inspector comes earns Lawn Enforcement.
 */
public class MowerItem extends Item {
    public MowerItem(Properties properties) {
        super(properties);
    }

    /** Cuts the grass around a spot. Returns {patches of any grass cut, of which tall}. */
    public static int[] mow(ServerLevel level, BlockPos center) {
        int cut = 0;
        int tall = 0;
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-1, 0, -1), center.offset(1, 1, 1))) {
            BlockState state = level.getBlockState(pos);
            if (state.is(Blocks.SHORT_GRASS) || state.is(Blocks.FERN)) {
                level.destroyBlock(pos, false);
                cut++;
            } else if ((state.is(Blocks.TALL_GRASS) || state.is(Blocks.LARGE_FERN))
                    && state.getValue(DoublePlantBlock.HALF) == DoubleBlockHalf.LOWER) {
                level.destroyBlock(pos, false);
                cut++;
                tall++;
            }
        }
        return new int[] {cut, tall};
    }

    private static final String CHECK_PENDING = "hoaviolation.mowCheckPending";
    private static final String LAST_CHECK = "hoaviolation.mowLastCheck";

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slotId, boolean isSelected) {
        if (!isSelected || !(level instanceof ServerLevel server) || !(entity instanceof ServerPlayer player) || player.isSpectator()) {
            return;
        }
        CompoundTag data = player.getPersistentData();
        if (player.tickCount % 4 == 0) {
            int[] result = mow(server, player.blockPosition());
            if (result[0] > 0) {
                level.playSound(null, player.getX(), player.getY(), player.getZ(), HoaViolation.MOWER.get(), SoundSource.PLAYERS,
                        0.7f, 0.95f + level.random.nextFloat() * 0.1f);
                stack.hurtAndBreak(1, player, EquipmentSlot.MAINHAND);
                data.putBoolean(CHECK_PENDING, true);
            }
        }
        // every couple of seconds while mowing, see whether this lawn has been brought back under the limit
        long now = level.getGameTime();
        if (data.getBoolean(CHECK_PENDING) && now - data.getLong(LAST_CHECK) >= 40L) {
            data.putBoolean(CHECK_PENDING, false);
            data.putLong(LAST_CHECK, now);
            for (MailboxBlockEntity box : Lots.covering(server, player.blockPosition())) {
                box.onMowed(server, player, Config.LOT_RADIUS.get());
            }
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.hoaviolation.mower").withStyle(ChatFormatting.GRAY));
    }
}
