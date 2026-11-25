package network.wilburn.hoaviolation.block;

import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

import network.wilburn.hoaviolation.Adv;
import network.wilburn.hoaviolation.Config;
import network.wilburn.hoaviolation.HoaViolation;
import network.wilburn.hoaviolation.entity.InspectorEntity;
import network.wilburn.hoaviolation.hoa.LotSurvey;

/** A mailbox claims a lot. Each dawn it has the lot looked over, and it is where the grass-growing happens. */
public class MailboxBlockEntity extends BlockEntity {
    private UUID owner;
    private String ownerName = "";
    private long lastInspectionDay = -1;
    /** Notices waiting in the box (used when there is no door to nail them to). */
    private final ListTag pending = new ListTag();

    public MailboxBlockEntity(BlockPos pos, BlockState state) {
        super(HoaViolation.MAILBOX_BE.get(), pos, state);
    }

    public void setOwner(Player player) {
        this.owner = player.getUUID();
        this.ownerName = player.getGameProfile().getName();
        this.setChanged();
    }

    public String getOwnerName() {
        return this.ownerName.isEmpty() ? "?" : this.ownerName;
    }

    public ServerPlayer onlineOwner() {
        if (this.owner == null || this.level == null || this.level.getServer() == null) {
            return null;
        }
        return this.level.getServer().getPlayerList().getPlayer(this.owner);
    }

    public int pendingCount() {
        return this.pending.size();
    }

    /** Takes one waiting notice out of the box, or null. */
    public CompoundTag takePending() {
        if (this.pending.isEmpty()) {
            return null;
        }
        CompoundTag tag = this.pending.getCompound(0);
        this.pending.remove(0);
        this.setChanged();
        return tag;
    }

    // --- ticking ---------------------------------------------------------------

    public static void serverTick(Level level, BlockPos pos, BlockState state, MailboxBlockEntity mailbox) {
        if (!(level instanceof ServerLevel server) || !Config.HOA_ENABLED.get()) {
            return;
        }
        int radius = Config.LOT_RADIUS.get();
        if (Config.GRASS_GROWS.get() && level.getGameTime() % 20L == 0L) {
            double side = radius * 2 + 1;
            double expected = side * side * 20.0 / (Config.GRASS_DAYS_PER_STAGE.get() * 24000.0);
            int spots = (int) expected + (level.random.nextDouble() < expected - Math.floor(expected) ? 1 : 0);
            for (int i = 0; i < spots; i++) {
                LotSurvey.growOne(server, pos, radius, level.random);
            }
        }
        long day = level.getDayTime() / 24000L;
        long time = level.getDayTime() % 24000L;
        if (time >= 100L && time < 600L && day != mailbox.lastInspectionDay) {
            mailbox.lastInspectionDay = day;
            mailbox.setChanged();
            mailbox.inspect(server);
        }
    }

    /** The dawn inspection. Returns the survey so tests can look at it. */
    public LotSurvey.Result inspect(ServerLevel level) {
        LotSurvey.Result result = LotSurvey.survey(level, this.worldPosition, Config.LOT_RADIUS.get());
        ServerPlayer player = this.onlineOwner();
        if (player != null && result.flamingos() >= 10) {
            Adv.award(player, "flock_together");
        }
        if (!result.anyViolation()) {
            return result;
        }
        CompoundTag notice = result.toNotice(this.getOwnerName(), level.getDayTime() / 24000L);
        BlockPos doorFront = this.findDoorFront(level);
        boolean walking = Config.INSPECTOR_VISITS.get()
                && InspectorEntity.dispatch(level, this.worldPosition, doorFront != null ? doorFront : this.worldPosition, notice);
        if (!walking) {
            this.deliver(level, notice);
        }
        return result;
    }

    /**
     * The spot just outside the nearest door (at head height), where a notice gets nailed, or null if the lot has
     * no door with room in front of it. A door's panel sits on the side its placer stood, which is the outside.
     */
    public BlockPos findDoorFront(ServerLevel level) {
        BlockPos best = null;
        double bestDistance = Double.MAX_VALUE;
        BlockPos center = this.worldPosition;
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-10, -3, -10), center.offset(10, 6, 10))) {
            BlockState state = level.getBlockState(pos);
            if (!(state.getBlock() instanceof DoorBlock) || state.getValue(DoorBlock.HALF) != DoubleBlockHalf.UPPER) {
                continue;
            }
            Direction out = state.getValue(DoorBlock.FACING).getOpposite();
            BlockPos front = pos.relative(out);
            if (!level.getBlockState(front).isAir()) {
                continue;
            }
            double distance = pos.distSqr(center);
            if (distance < bestDistance) {
                bestDistance = distance;
                best = front.immutable();
            }
        }
        return best;
    }

    /** Puts the notice up: nailed by the door if there is one, otherwise left in the box. Either way the flag goes up. */
    public void deliver(ServerLevel level, CompoundTag notice) {
        BlockPos front = this.findDoorFront(level);
        boolean nailed = false;
        if (front != null) {
            for (Direction dir : Direction.Plane.HORIZONTAL) {
                BlockState behind = level.getBlockState(front.relative(dir.getOpposite()));
                if (behind.getBlock() instanceof DoorBlock) {
                    level.setBlock(front, HoaViolation.NOTICE_BLOCK.get().defaultBlockState().setValue(NoticeBlock.FACING, dir),
                            Block.UPDATE_ALL);
                    if (level.getBlockEntity(front) instanceof NoticeBlockEntity nailedNotice) {
                        nailedNotice.setData(notice);
                        nailed = true;
                    }
                    break;
                }
            }
        }
        if (!nailed) {
            this.pending.add(notice.copy());
            while (this.pending.size() > 9) {
                this.pending.remove(0);
            }
        }
        this.setChanged();
        BlockState state = this.getBlockState();
        if (state.hasProperty(MailboxBlock.FLAG) && !state.getValue(MailboxBlock.FLAG)) {
            level.setBlock(this.worldPosition, state.setValue(MailboxBlock.FLAG, true), Block.UPDATE_ALL);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (this.owner != null) {
            tag.putUUID("owner", this.owner);
        }
        tag.putString("ownerName", this.ownerName);
        tag.putLong("lastInspectionDay", this.lastInspectionDay);
        tag.put("pending", this.pending.copy());
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.owner = tag.hasUUID("owner") ? tag.getUUID("owner") : null;
        this.ownerName = tag.getString("ownerName");
        this.lastInspectionDay = tag.contains("lastInspectionDay") ? tag.getLong("lastInspectionDay") : -1;
        this.pending.clear();
        for (Tag entry : tag.getList("pending", Tag.TAG_COMPOUND)) {
            this.pending.add(entry.copy());
        }
    }
}
