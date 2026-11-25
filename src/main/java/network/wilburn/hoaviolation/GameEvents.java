package network.wilburn.hoaviolation;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.monster.Phantom;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;

/** Game-bus events. Registered in HoaViolation's constructor. */
public final class GameEvents {
    private GameEvents() {}

    /** True if a plastic owl stands within the configured range of this spot. */
    public static boolean owlNear(ServerLevel level, net.minecraft.core.BlockPos pos) {
        int range = Config.OWL_RANGE.get();
        if (range <= 0) {
            return false;
        }
        return level.getPoiManager()
                .getInRange(holder -> holder.value() == HoaViolation.OWL_POI.get(), pos, range, PoiManager.Occupancy.ANY)
                .findAny().isPresent();
    }

    /** Phantoms won't pick a target that is standing near a plastic owl. */
    @SubscribeEvent
    public static void onChangeTarget(LivingChangeTargetEvent event) {
        if (!(event.getEntity() instanceof Phantom phantom) || !(event.getNewAboutToBeSetTarget() instanceof Player player)) {
            return;
        }
        if (phantom.level() instanceof ServerLevel level && owlNear(level, player.blockPosition())) {
            event.setCanceled(true);
        }
    }
}
