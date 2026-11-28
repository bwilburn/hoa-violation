package network.wilburn.hoaviolation.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import network.wilburn.hoaviolation.HoaViolation;

/**
 * The exact item the porch goose is wearing, so it comes back as it went on: a dyed leather cap keeps its colour,
 * a banner keeps its patterns, a renamed outfit keeps its name. The client uses it to tint the cap and draw the cape.
 */
public class GooseBlockEntity extends BlockEntity {
    private ItemStack worn = ItemStack.EMPTY;

    public GooseBlockEntity(BlockPos pos, BlockState state) {
        super(HoaViolation.GOOSE_BE.get(), pos, state);
    }

    public ItemStack getWorn() {
        return this.worn;
    }

    public void setWorn(ItemStack stack) {
        this.worn = stack;
        this.setChanged();
        if (this.level != null) {
            this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), Block.UPDATE_ALL);
        }
    }

    /** Takes the worn item off (the caller drops it or hands it over). */
    public ItemStack takeWorn() {
        ItemStack stack = this.worn;
        this.worn = ItemStack.EMPTY;
        this.setChanged();
        return stack;
    }

    /** The leather cap's colour as opaque ARGB: its dye, or plain leather. */
    public int capColor() {
        return 0xFF000000 | DyedItemColor.getOrDefault(this.worn, DyedItemColor.LEATHER_COLOR);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (!this.worn.isEmpty()) {
            tag.put("worn", this.worn.save(registries));
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.worn = tag.contains("worn") ? ItemStack.parseOptional(registries, tag.getCompound("worn")) : ItemStack.EMPTY;
        if (this.level != null && this.level.isClientSide) {
            // the cap's tint is baked into the chunk mesh, so redraw this block
            this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), Block.UPDATE_ALL_IMMEDIATE);
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return this.saveWithoutMetadata(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
