package network.wilburn.hoaviolation.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import network.wilburn.hoaviolation.hoa.LotSurvey;
import network.wilburn.hoaviolation.net.HoaNetwork;

/**
 * The mailbox's look at the lot (sheet 5, H7): the owner, a four-band tackiness meter with this lot's score marked on it,
 * where notices start, and how overgrown the lawn is.
 */
public class MailboxScreen extends Screen {
    private static final int PAPER = 0xFFF2EEDF;
    private static final int LAWN = 0xFF2E6B3A;
    private static final int INK = 0xFF1E2B1F;
    private static final int MUTED = 0xFF3E4D3D;
    private static final int[] BAND_COLOURS = {0xFFCFE3B8, 0xFFF6D54A, 0xFFF5A3C0, 0xFFB3261E};
    private static final String[] BANDS = {"tasteful", "festive", "tacky", "glorious"};
    private static final int W = 248;
    private static final int H = 150;

    private final HoaNetwork.MailboxStatus status;

    public MailboxScreen(HoaNetwork.MailboxStatus status) {
        super(Component.translatable("mailbox.hoaviolation.title", status.owner()));
        this.status = status;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    /** Where each band starts: 0, half the limit, the limit, one and a half times the limit. */
    private int[] bandStarts() {
        int limit = Math.max(2, this.status.limit());
        return new int[] {0, limit / 2, limit, limit * 3 / 2};
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        int x = (this.width - W) / 2;
        int y = Math.max(4, (this.height - H) / 2);

        g.fill(x + 3, y + 4, x + W + 3, y + H + 4, 0x66000000);
        g.fill(x, y, x + W, y + H, PAPER);
        g.fill(x, y, x + W, y + 32, LAWN);
        g.drawString(this.font, this.title, x + 10, y + 7, 0xFFFFFFFF, false);
        g.drawString(this.font, Component.translatable("mailbox.hoaviolation.association"), x + 10, y + 19, 0xFFD7E8D9, false);

        // the meter
        int cy = y + 42;
        int tackiness = this.status.tackiness();
        String band = LotSurvey.band(tackiness, this.status.limit());
        Component score = Component.translatable("mailbox.hoaviolation.tackiness").append(": " + tackiness + " (")
                .append(Component.translatable("mailbox.hoaviolation.band." + band)).append(")");
        g.drawString(this.font, score, x + 10, cy, INK, false);
        cy += 22;
        int mx = x + 10;
        int mw = W - 20;
        int segment = mw / 4;
        int[] starts = this.bandStarts();
        for (int i = 0; i < 4; i++) {
            int sx = mx + i * segment;
            int ex = i == 3 ? mx + mw : sx + segment;
            g.fill(sx, cy, ex, cy + 26, BAND_COLOURS[i]);
            int text = i == 3 ? 0xFFFFFFFF : INK;
            g.drawString(this.font, Component.translatable("mailbox.hoaviolation.band." + BANDS[i]), sx + 4, cy + 4, text, false);
            String range = i == 3 ? starts[3] + "+" : starts[i] + "-" + (starts[i + 1] - 1);
            g.drawString(this.font, range, sx + 4, cy + 15, text, false);
        }
        g.renderOutline(mx - 1, cy - 1, mw + 2, 28, INK);
        // this lot's mark: the four bands are equal widths, each half the limit wide
        int span = Math.max(2, this.status.limit()) * 2;
        int markX = mx + Math.min(mw - 2, Math.round((float) Math.min(tackiness, span) / span * mw));
        // a pointer above the bar and a tick below it, so the band names stay readable
        g.fill(markX - 1, cy - 9, markX + 2, cy - 1, INK);
        g.fill(markX - 3, cy - 3, markX + 4, cy - 1, INK);
        g.fill(markX - 1, cy + 27, markX + 2, cy + 31, INK);
        Component mark = Component.translatable("mailbox.hoaviolation.this_lot", tackiness);
        int labelX = Math.min(markX + 4, mx + mw - this.font.width(mark));
        g.drawString(this.font, mark, labelX, cy - 10, INK, false);
        cy += 34;
        g.drawString(this.font, Component.translatable("mailbox.hoaviolation.starts_at", this.status.limit()), x + 10, cy, MUTED, false);

        // the lawn
        cy += 18;
        g.fill(x + 10, cy - 5, x + W - 10, cy - 4, 0x4D1E2B1F);
        g.drawString(this.font, Component.translatable("mailbox.hoaviolation.lawn"), x + 10, cy, INK, false);
        g.drawString(this.font, Component.translatable("mailbox.hoaviolation.lawn_status", this.status.overgrownPercent(),
                this.status.overgrownLimit()), x + 50, cy, this.status.overgrownPercent() > this.status.overgrownLimit() ? 0xFFB3261E : MUTED, false);
        cy += 14;
        g.drawString(this.font, Component.translatable("mailbox.hoaviolation.radius", this.status.radius()), x + 10, cy, MUTED, false);
    }
}
