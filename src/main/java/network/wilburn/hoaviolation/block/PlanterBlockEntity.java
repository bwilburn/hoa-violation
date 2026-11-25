package network.wilburn.hoaviolation.block;

import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import network.wilburn.hoaviolation.HoaViolation;

/** What a toilet planter or a stack of tire planters holds: one plant, and each tire's paint. */
public class PlanterBlockEntity extends BlockEntity {
    /** Unpainted rubber. */
    public static final int RUBBER = 0xFF2A2A2E;

    private static final Set<Block> EXTRA_PLANTS = Set.of(Blocks.RED_MUSHROOM, Blocks.BROWN_MUSHROOM, Blocks.CACTUS,
            Blocks.FERN, Blocks.DEAD_BUSH, Blocks.BAMBOO, Blocks.AZALEA, Blocks.FLOWERING_AZALEA, Blocks.CRIMSON_FUNGUS,
            Blocks.WARPED_FUNGUS, Blocks.CRIMSON_ROOTS, Blocks.WARPED_ROOTS, Blocks.SHORT_GRASS, Blocks.SWEET_BERRY_BUSH);

    private ItemStack plant = ItemStack.EMPTY;
    /** 0 = bare rubber, otherwise a dye's id + 1. One entry per tire, bottom first. */
    private final int[] paint = new int[3];

    public PlanterBlockEntity(BlockPos pos, BlockState state) {
        super(HoaViolation.PLANTER_BE.get(), pos, state);
    }

    /** Flowers, saplings, mushrooms, cactus and the like: what a flower pot would take. */
    public static boolean isPlant(ItemStack stack) {
        if (!(stack.getItem() instanceof BlockItem item)) {
            return false;
        }
        BlockState state = item.getBlock().defaultBlockState();
        return state.is(BlockTags.SMALL_FLOWERS) || state.is(BlockTags.SAPLINGS) || EXTRA_PLANTS.contains(item.getBlock());
    }

    public ItemStack getPlant() {
        return this.plant;
    }

    /** The plant as a block to draw, or null. */
    public BlockState getPlantState() {
        return this.plant.getItem() instanceof BlockItem item ? item.getBlock().defaultBlockState() : null;
    }

    public void setPlant(ItemStack stack) {
        this.plant = stack;
        this.sync();
    }

    public int getPaint(int tire) {
        return tire >= 0 && tire < 3 ? this.paint[tire] : 0;
    }

    public void setPaint(int tire, DyeColor color) {
        if (tire >= 0 && tire < 3) {
            this.paint[tire] = color == null ? 0 : color.getId() + 1;
            this.sync();
        }
    }

    /** The colour a tire is drawn in, as opaque ARGB. */
    public int colorOf(int tire) {
        int p = this.getPaint(tire);
        return p == 0 ? RUBBER : 0xFF000000 | DyeColor.byId(p - 1).getTextureDiffuseColor();
    }

    private void sync() {
        this.setChanged();
        if (this.level != null) {
            this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), Block.UPDATE_ALL);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (!this.plant.isEmpty()) {
            tag.put("plant", this.plant.save(registries));
        }
        tag.putIntArray("paint", this.paint);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.plant = tag.contains("plant") ? ItemStack.parseOptional(registries, tag.getCompound("plant")) : ItemStack.EMPTY;
        int[] saved = tag.getIntArray("paint");
        for (int i = 0; i < 3; i++) {
            this.paint[i] = i < saved.length ? saved[i] : 0;
        }
        if (this.level != null && this.level.isClientSide) {
            // the paint is baked into the chunk mesh, so redraw this block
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
