package network.wilburn.hoaviolation.block;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

import network.wilburn.hoaviolation.HoaViolation;
import network.wilburn.hoaviolation.entity.SeatEntity;

/** A recliner you can sit in. It creaks. */
public class ReclinerBlock extends DecorBlock {
    public ReclinerBlock(Properties properties, int halfWidth, int height) {
        super(properties, halfWidth, height);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player.isShiftKeyDown()) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide && SeatEntity.sit(level, pos, player, 7.0 / 16.0)) {
            level.playSound(null, pos, HoaViolation.RECLINER_CREAK.get(), SoundSource.BLOCKS, 0.8f, 0.9f + level.random.nextFloat() * 0.2f);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
