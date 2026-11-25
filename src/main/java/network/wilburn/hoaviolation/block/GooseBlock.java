package network.wilburn.hoaviolation.block;

import java.time.LocalDate;
import java.util.Locale;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;

import network.wilburn.hoaviolation.Adv;
import network.wilburn.hoaviolation.HoaViolation;
import network.wilburn.hoaviolation.item.OutfitItem;

/**
 * The porch goose. Right-click with an outfit to dress it (the old outfit pops off),
 * sneak + empty hand to undress it, empty hand to make it honk.
 * With the Seasonal Wardrobe it changes its own outfit by the real date.
 */
public class GooseBlock extends DecorBlock {
    public enum Outfit implements StringRepresentable {
        NONE, RAIN_SLICKER, SANTA_SUIT, WITCH, BUNNY, PILGRIM, SUPERHERO, GRADUATE, BEACH_DAY, PUMPKIN;

        @Override
        public String getSerializedName() {
            return this.name().toLowerCase(Locale.ROOT);
        }

        /** The eight outfits that are crafted, i.e. the ones Best Dressed asks for. */
        public boolean isCrafted() {
            return this != NONE && this != PUMPKIN;
        }
    }

    public static final EnumProperty<Outfit> OUTFIT = EnumProperty.create("outfit", Outfit.class);
    public static final BooleanProperty SEASONAL = BooleanProperty.create("seasonal");

    public GooseBlock(Properties properties, int halfWidth, int height) {
        super(properties, halfWidth, height);
        this.registerDefaultState(this.defaultBlockState().setValue(OUTFIT, Outfit.NONE).setValue(SEASONAL, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(OUTFIT, SEASONAL);
    }

    /** What the goose wears in each month when it dresses itself. */
    public static Outfit seasonalOutfit(LocalDate date) {
        return switch (date.getMonthValue()) {
            case 12 -> Outfit.SANTA_SUIT;
            case 1, 2 -> Outfit.RAIN_SLICKER;
            case 3, 4 -> Outfit.BUNNY;
            case 5, 6 -> Outfit.GRADUATE;
            case 7, 8 -> Outfit.BEACH_DAY;
            case 9 -> Outfit.SUPERHERO;
            case 10 -> Outfit.WITCH;
            default -> Outfit.PILGRIM;
        };
    }

    /** The outfit an item puts on the goose, or null if the item isn't one. */
    public static Outfit outfitOf(ItemStack stack) {
        if (stack.getItem() instanceof OutfitItem outfit) {
            return outfit.outfit();
        }
        return stack.is(Items.CARVED_PUMPKIN) ? Outfit.PUMPKIN : null;
    }

    /** The item that comes back when an outfit is taken off. */
    public static ItemStack itemOf(BlockState state) {
        if (state.getValue(SEASONAL)) {
            return new ItemStack(HoaViolation.SEASONAL_WARDROBE.get());
        }
        return switch (state.getValue(OUTFIT)) {
            case NONE -> ItemStack.EMPTY;
            case PUMPKIN -> new ItemStack(Items.CARVED_PUMPKIN);
            case RAIN_SLICKER -> new ItemStack(HoaViolation.OUTFIT_RAIN_SLICKER.get());
            case SANTA_SUIT -> new ItemStack(HoaViolation.OUTFIT_SANTA_SUIT.get());
            case WITCH -> new ItemStack(HoaViolation.OUTFIT_WITCH.get());
            case BUNNY -> new ItemStack(HoaViolation.OUTFIT_BUNNY.get());
            case PILGRIM -> new ItemStack(HoaViolation.OUTFIT_PILGRIM.get());
            case SUPERHERO -> new ItemStack(HoaViolation.OUTFIT_SUPERHERO.get());
            case GRADUATE -> new ItemStack(HoaViolation.OUTFIT_GRADUATE.get());
            case BEACH_DAY -> new ItemStack(HoaViolation.OUTFIT_BEACH_DAY.get());
        };
    }

    private static void popOutfit(BlockState state, Level level, BlockPos pos) {
        ItemStack old = itemOf(state);
        if (!old.isEmpty()) {
            Block.popResource(level, pos, old);
        }
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        Outfit wanted = outfitOf(stack);
        boolean wardrobe = stack.is(HoaViolation.SEASONAL_WARDROBE.get());
        if (wanted == null && !wardrobe) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (level.isClientSide) {
            return ItemInteractionResult.SUCCESS;
        }
        popOutfit(state, level, pos);
        BlockState dressed = wardrobe
                ? state.setValue(SEASONAL, true).setValue(OUTFIT, seasonalOutfit(LocalDate.now()))
                : state.setValue(SEASONAL, false).setValue(OUTFIT, wanted);
        level.setBlock(pos, dressed, Block.UPDATE_ALL);
        stack.consume(1, player);
        level.playSound(null, pos, SoundEvents.ARMOR_EQUIP_LEATHER.value(), SoundSource.BLOCKS, 1.0f, 1.2f);
        if (wardrobe) {
            player.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.hoaviolation.goose_seasonal"), true);
        } else if (wanted.isCrafted()) {
            // Best Dressed: remember which outfits this player has put on a goose
            CompoundTag data = Adv.persisted(player);
            int seen = data.getInt("hoaviolation.outfits") | (1 << wanted.ordinal());
            data.putInt("hoaviolation.outfits", seen);
            boolean all = true;
            for (Outfit o : Outfit.values()) {
                all &= !o.isCrafted() || (seen & (1 << o.ordinal())) != 0;
            }
            if (all) {
                Adv.award(player, "best_dressed");
            }
        }
        return ItemInteractionResult.SUCCESS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        if (player.isShiftKeyDown() && !itemOf(state).isEmpty()) {
            popOutfit(state, level, pos);
            level.setBlock(pos, state.setValue(SEASONAL, false).setValue(OUTFIT, Outfit.NONE), Block.UPDATE_ALL);
            level.playSound(null, pos, SoundEvents.ARMOR_EQUIP_LEATHER.value(), SoundSource.BLOCKS, 1.0f, 0.8f);
        } else {
            level.playSound(null, pos, HoaViolation.GOOSE_HONK.get(), SoundSource.BLOCKS, 1.0f,
                    0.92f + level.random.nextFloat() * 0.16f);
        }
        return InteractionResult.CONSUME;
    }

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return state.getValue(SEASONAL);
    }

    /** A goose with the Seasonal Wardrobe checks the date now and then. */
    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        Outfit now = seasonalOutfit(LocalDate.now());
        if (state.getValue(SEASONAL) && state.getValue(OUTFIT) != now) {
            level.setBlock(pos, state.setValue(OUTFIT, now), Block.UPDATE_ALL);
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock())) {
            popOutfit(state, level, pos);
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
