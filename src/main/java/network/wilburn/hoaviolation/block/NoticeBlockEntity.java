package network.wilburn.hoaviolation.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import network.wilburn.hoaviolation.HoaViolation;

/** What a nailed-up notice says. */
public class NoticeBlockEntity extends BlockEntity {
    private CompoundTag data = new CompoundTag();
    /** Set when a player takes the notice down by hand, so breaking the block doesn't drop a second copy. */
    public boolean taken;

    public NoticeBlockEntity(BlockPos pos, BlockState state) {
        super(HoaViolation.NOTICE_BE.get(), pos, state);
    }

    public CompoundTag getData() {
        return this.data;
    }

    public void setData(CompoundTag data) {
        this.data = data.copy();
        this.setChanged();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("notice", this.data.copy());
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.data = tag.getCompound("notice").copy();
    }
}
