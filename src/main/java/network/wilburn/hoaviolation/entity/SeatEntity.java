package network.wilburn.hoaviolation.entity;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

import network.wilburn.hoaviolation.HoaViolation;

/** An invisible thing to sit on. It appears when someone sits on a recliner or couch and goes when they get up. */
public class SeatEntity extends Entity {
    public SeatEntity(EntityType<? extends SeatEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.setNoGravity(true);
    }

    /** Sits the player at this block, at the given height above its floor. False if someone is already there. */
    public static boolean sit(Level level, BlockPos pos, Player player, double seatHeight) {
        List<SeatEntity> here = level.getEntitiesOfClass(SeatEntity.class, new AABB(pos));
        for (SeatEntity seat : here) {
            if (seat.isVehicle()) {
                return false;
            }
            seat.discard();
        }
        SeatEntity seat = HoaViolation.SEAT.get().create(level);
        if (seat == null) {
            return false;
        }
        seat.setPos(pos.getX() + 0.5, pos.getY() + seatHeight, pos.getZ() + 0.5);
        level.addFreshEntity(seat);
        return player.startRiding(seat);
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide && this.tickCount > 5 && !this.isVehicle()) {
            this.discard();
        }
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {}

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}
}
