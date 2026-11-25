package network.wilburn.hoaviolation.item;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;

import network.wilburn.hoaviolation.Adv;
import network.wilburn.hoaviolation.HoaViolation;

/** A violation notice you can hold. Use it to read it. */
public class NoticeItem extends Item {
    public NoticeItem(Properties properties) {
        super(properties);
    }

    public static ItemStack of(CompoundTag data) {
        ItemStack stack = new ItemStack(HoaViolation.VIOLATION_NOTICE.get());
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(data.copy()));
        return stack;
    }

    public static CompoundTag dataOf(ItemStack stack) {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
    }

    /** Hands a player a notice and counts it toward Three Strikes. */
    public static void give(Player player, CompoundTag data) {
        player.getInventory().placeItemBackInInventory(of(data));
        if (Adv.bump(player, "hoaviolation.notices", 1) >= 3) {
            Adv.award(player, "three_strikes");
        }
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) {
            HoaViolation.openNotice.accept(stack);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        CompoundTag data = dataOf(stack);
        if (data.contains("owner")) {
            tooltip.add(Component.translatable("notice.hoaviolation.lot_of", data.getString("owner")).withStyle(ChatFormatting.GRAY));
        }
        tooltip.add(Component.translatable("tooltip.hoaviolation.notice").withStyle(ChatFormatting.GRAY));
    }
}
