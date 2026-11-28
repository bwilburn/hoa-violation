package network.wilburn.hoaviolation.showcase;

import java.util.List;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import network.wilburn.hoaviolation.HoaViolation;

/** Development only: every item of the mod as the inventory draws it, at twice the size, with its name. */
final class ItemSheetScreen extends Screen {
    ItemSheetScreen() {
        super(Component.literal("HOA Violation items"));
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        g.fill(0, 0, this.width, this.height, 0xFFC6C6C6);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        List<ItemStack> stacks = BuiltInRegistries.ITEM.stream()
                .filter(item -> BuiltInRegistries.ITEM.getKey(item).getNamespace().equals(HoaViolation.MODID))
                .map(ItemStack::new).toList();
        int cols = 9;
        int cellW = this.width / cols;
        int cellH = 50;
        for (int i = 0; i < stacks.size(); i++) {
            ItemStack stack = stacks.get(i);
            int cx = (i % cols) * cellW;
            int cy = 6 + (i / cols) * cellH;
            g.pose().pushPose();
            g.pose().translate(cx + cellW / 2.0 - 16, cy, 0);
            g.pose().scale(2.0f, 2.0f, 1.0f);
            g.renderItem(stack, 0, 0);
            g.pose().popPose();
            g.pose().pushPose();
            g.pose().translate(cx + 2, cy + 35, 0);
            g.pose().scale(0.5f, 0.5f, 1.0f);
            Component name = stack.getHoverName();
            int w = this.font.width(name);
            g.drawString(this.font, name, Math.max(0, (cellW * 2 - 4 - w) / 2), 0, 0xFF202020, false);
            g.pose().popPose();
        }
    }
}
