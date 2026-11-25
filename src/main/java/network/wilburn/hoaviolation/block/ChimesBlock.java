package network.wilburn.hoaviolation.block;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import network.wilburn.hoaviolation.HoaViolation;

/** Wind chimes. A few notes now and then in clear weather, often in rain, almost constantly in a thunderstorm. */
public class ChimesBlock extends DecorBlock {
    public ChimesBlock(Properties properties, int halfWidth, int height) {
        super(properties, halfWidth, height);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (!level.isClientSide && !state.is(oldState.getBlock())) {
            level.scheduleTick(pos, this, 60);
        }
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        int speed = WhirligigBlock.weatherSpeed(level);
        level.playSound(null, pos, HoaViolation.CHIME.get(), SoundSource.BLOCKS,
                0.35f + 0.2f * speed, 0.9f + random.nextFloat() * 0.25f);
        int wait = switch (speed) {
            case 2 -> 15 + random.nextInt(30);
            case 1 -> 60 + random.nextInt(100);
            default -> 240 + random.nextInt(480);
        };
        level.scheduleTick(pos, this, wait);
    }
}
