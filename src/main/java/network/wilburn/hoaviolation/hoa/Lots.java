package network.wilburn.hoaviolation.hoa;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiRecord;

import network.wilburn.hoaviolation.Adv;
import network.wilburn.hoaviolation.Config;
import network.wilburn.hoaviolation.HoaViolation;
import network.wilburn.hoaviolation.block.MailboxBlockEntity;

/** Finding which lots a spot belongs to. Mailboxes are points of interest, so this is a cheap lookup. */
public final class Lots {
    private Lots() {}

    /** Every mailbox whose lot takes in this spot. */
    public static List<MailboxBlockEntity> covering(ServerLevel level, BlockPos pos) {
        int radius = Config.LOT_RADIUS.get();
        return level.getPoiManager()
                .getInSquare(holder -> holder.value() == HoaViolation.MAILBOX_POI.get(), pos, radius, PoiManager.Occupancy.ANY)
                .map(PoiRecord::getPos)
                .filter(box -> pos.getY() >= box.getY() - LotSurvey.DOWN && pos.getY() <= box.getY() + LotSurvey.UP)
                .map(level::getBlockEntity)
                .filter(MailboxBlockEntity.class::isInstance)
                .map(MailboxBlockEntity.class::cast)
                .toList();
    }

    /** Flock Together: ten flamingos on one lot. Checked whenever someone sets a flamingo down. */
    public static boolean checkFlock(ServerLevel level, BlockPos pos, ServerPlayer player) {
        for (MailboxBlockEntity box : covering(level, pos)) {
            if (LotSurvey.survey(level, box.getBlockPos(), Config.LOT_RADIUS.get()).flamingos() >= 10) {
                Adv.award(player, "flock_together");
                return true;
            }
        }
        return false;
    }
}
