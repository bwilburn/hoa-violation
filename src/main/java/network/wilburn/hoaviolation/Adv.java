package network.wilburn.hoaviolation;

import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/** Advancements are all granted from code (their only criterion is "done"), plus a little per-player bookkeeping. */
public final class Adv {
    private Adv() {}

    public static void award(Player player, String name) {
        if (!(player instanceof ServerPlayer sp) || sp.getServer() == null) {
            return;
        }
        AdvancementHolder holder = sp.getServer().getAdvancements().get(HoaViolation.id(name));
        if (holder != null) {
            sp.getAdvancements().award(holder, "done");
        }
    }

    /** Data that survives death and respawn. */
    public static CompoundTag persisted(Player player) {
        CompoundTag root = player.getPersistentData();
        CompoundTag data = root.getCompound(Player.PERSISTED_NBT_TAG);
        root.put(Player.PERSISTED_NBT_TAG, data);
        return data;
    }

    /** Adds one to a counter and returns the new value. */
    public static int bump(Player player, String key, int by) {
        CompoundTag data = persisted(player);
        int value = data.getInt(key) + by;
        data.putInt(key, value);
        return value;
    }
}
