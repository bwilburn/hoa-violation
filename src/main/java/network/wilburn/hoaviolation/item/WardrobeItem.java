package network.wilburn.hoaviolation.item;

import java.time.LocalDate;
import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

import network.wilburn.hoaviolation.block.GooseBlock;

/**
 * The Goose Seasonal Wardrobe. Right-click a porch goose with it and the goose changes its own outfit by the real month.
 * The dressing itself happens in GooseBlock; anywhere else, this just says where it goes.
 */
public class WardrobeItem extends Item {
    public WardrobeItem(Properties properties) {
        super(properties);
    }

    /** "December", from the language file. */
    public static Component monthName(LocalDate date) {
        return Component.translatable("month.hoaviolation." + date.getMonthValue());
    }

    /** "Santa suit", from the language file. */
    public static Component outfitName(GooseBlock.Outfit outfit) {
        return Component.translatable("outfit.hoaviolation." + outfit.getSerializedName());
    }

    private static void hint(Player player) {
        if (player instanceof ServerPlayer) {
            player.displayClientMessage(Component.translatable("message.hoaviolation.wardrobe_hint"), true);
        }
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player instanceof ServerPlayer) {
            if (context.getLevel().getBlockState(context.getClickedPos()).getBlock() instanceof GooseBlock) {
                // a goose takes the wardrobe before this is reached, unless it already has one
                LocalDate today = LocalDate.now();
                player.displayClientMessage(Component.translatable("message.hoaviolation.wardrobe_already",
                        monthName(today), outfitName(GooseBlock.seasonalOutfit(today))), true);
            } else {
                hint(player);
            }
        }
        return InteractionResult.PASS;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        hint(player);
        return InteractionResultHolder.pass(player.getItemInHand(hand));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        LocalDate today = LocalDate.now();
        tooltip.add(Component.translatable("tooltip.hoaviolation.wardrobe").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.hoaviolation.wardrobe.monthly").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.hoaviolation.wardrobe.now", monthName(today),
                outfitName(GooseBlock.seasonalOutfit(today))).withStyle(ChatFormatting.DARK_GRAY));
    }
}
