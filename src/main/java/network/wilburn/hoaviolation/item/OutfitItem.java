package network.wilburn.hoaviolation.item;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import network.wilburn.hoaviolation.block.GooseBlock;

/** Something for the porch goose to wear. The dressing itself happens in GooseBlock. */
public class OutfitItem extends Item {
    private final GooseBlock.Outfit outfit;

    public OutfitItem(GooseBlock.Outfit outfit, Properties properties) {
        super(properties);
        this.outfit = outfit;
    }

    public GooseBlock.Outfit outfit() {
        return this.outfit;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.hoaviolation.outfit").withStyle(ChatFormatting.GRAY));
    }
}
