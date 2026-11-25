package network.wilburn.hoaviolation.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;

/** The violation notice, as a sheet of yellow paper: a red header, the lot, and the checklist. */
public class NoticeScreen extends Screen {
    private static final int PAPER = 0xFFFFF2A8;
    private static final int RED = 0xFFB3261E;
    private static final int INK = 0xFF1E2B1F;
    private static final int MUTED = 0xFF4A5A49;
    private static final int W = 236;

    private final CompoundTag data;

    public NoticeScreen(CompoundTag data) {
        super(Component.translatable("notice.hoaviolation.title"));
        this.data = data;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private int row(GuiGraphics g, int x, int y, boolean checked, String key, Component detail) {
        g.fill(x, y, x + 9, y + 9, INK);
        g.fill(x + 1, y + 1, x + 8, y + 8, PAPER);
        if (checked) {
            g.fill(x + 3, y + 3, x + 6, y + 6, INK);
        }
        g.drawString(this.font, Component.translatable(key), x + 14, y + 1, INK, false);
        y += 11;
        if (checked && detail != null) {
            g.drawString(this.font, detail, x + 14, y, MUTED, false);
            y += 10;
        }
        return y + 3;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        int h = 208;
        int x = (this.width - W) / 2;
        int y = Math.max(4, (this.height - h) / 2);

        g.fill(x + 3, y + 4, x + W + 3, y + h + 4, 0x66000000);
        g.fill(x, y, x + W, y + h, PAPER);
        g.fill(x, y, x + W, y + 32, RED);
        g.drawString(this.font, this.title, x + 10, y + 7, 0xFFFFFFFF, false);
        g.drawString(this.font, Component.translatable("notice.hoaviolation.association"), x + 10, y + 19, 0xFFFFE3DF, false);

        int cy = y + 40;
        g.drawString(this.font, Component.translatable("notice.hoaviolation.lot_of", this.data.getString("owner")), x + 10, cy, MUTED, false);
        cy += 11;
        g.drawString(this.font, Component.translatable("notice.hoaviolation.inspected", this.data.getLong("day") + 1), x + 10, cy, MUTED, false);
        cy += 16;

        cy = this.row(g, x + 10, cy, this.data.getBoolean("tacky"), "notice.hoaviolation.tacky",
                Component.translatable("notice.hoaviolation.tacky.detail", this.data.getInt("tackiness"), this.data.getInt("limit")));
        cy = this.row(g, x + 10, cy, this.data.getBoolean("grass"), "notice.hoaviolation.grass",
                Component.translatable("notice.hoaviolation.grass.detail", this.data.getInt("grassPercent")));
        cy = this.row(g, x + 10, cy, this.data.getBoolean("minecart"), "notice.hoaviolation.minecart", null);
        cy = this.row(g, x + 10, cy, this.data.getBoolean("plumbing"), "notice.hoaviolation.plumbing", null);
        cy = this.row(g, x + 10, cy, this.data.getBoolean("holiday"), "notice.hoaviolation.holiday", null);

        cy += 2;
        g.fill(x + 10, cy, x + W - 10, cy + 1, INK);
        cy += 5;
        g.drawWordWrap(this.font, Component.translatable("notice.hoaviolation.remedy"), x + 10, cy, W - 20, INK);
        Component signed = Component.translatable("notice.hoaviolation.signed");
        g.drawString(this.font, signed, x + W - 10 - this.font.width(signed), y + h - 14, INK, false);
    }
}
