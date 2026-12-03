package network.wilburn.hoaviolation;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.monster.Phantom;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.EmptyLootItem;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.neoforged.neoforge.event.LootTableLoadEvent;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import network.wilburn.hoaviolation.hoa.HoaCommand;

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

    /** A phantom already after someone who is near a plastic owl gives up. Returns true if it did. */
    public static boolean calmPhantom(Phantom phantom) {
        if (phantom.getTarget() instanceof Player player && phantom.level() instanceof ServerLevel level
                && owlNear(level, player.blockPosition())) {
            phantom.setTarget(null);
            return true;
        }
        return false;
    }

    /** Once a second each phantom checks whether its target has got near an owl. */
    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        HoaCommand.register(event.getDispatcher());
    }

    @SubscribeEvent
    public static void onEntityTick(EntityTickEvent.Post event) {
        if (event.getEntity() instanceof Phantom phantom && phantom.tickCount % 20 == 0) {
            calmPhantom(phantom);
        }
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

    /** Garden gnomes turn up now and then in village chests: about one chest in five has one. */
    @SubscribeEvent
    public static void onLootTableLoad(LootTableLoadEvent event) {
        ResourceLocation name = event.getName();
        if (!name.getNamespace().equals("minecraft") || !name.getPath().startsWith("chests/village/")) {
            return;
        }
        event.getTable().addPool(LootPool.lootPool()
                .setRolls(ConstantValue.exactly(1.0f))
                .add(EmptyLootItem.emptyItem().setWeight(16))
                .add(LootItem.lootTableItem(HoaViolation.GNOME_FISHING.get()).setWeight(1))
                .add(LootItem.lootTableItem(HoaViolation.GNOME_WHEELBARROW.get()).setWeight(1))
                .add(LootItem.lootTableItem(HoaViolation.GNOME_NAPPING.get()).setWeight(1))
                .add(LootItem.lootTableItem(HoaViolation.GNOME_LANTERN.get()).setWeight(1))
                .build());
    }
}
