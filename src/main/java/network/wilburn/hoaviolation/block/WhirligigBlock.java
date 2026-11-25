package network.wilburn.hoaviolation.block;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

import network.wilburn.hoaviolation.Config;

/** A whirligig. It turns slowly in clear weather, faster in rain and flat out in a thunderstorm. */
public class WhirligigBlock extends DecorBlock {
    public static final IntegerProperty SPEED = IntegerProperty.create("speed", 0, 2);

    public WhirligigBlock(Properties properties, int halfWidth, int height) {
        super(properties, halfWidth, height);
        this.registerDefaultState(this.defaultBlockState().setValue(SPEED, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(SPEED);
    }

    public static int weatherSpeed(Level level) {
        if (!Config.WEATHER_EFFECTS.get()) {
            return 0;
        }
        return level.isThundering() ? 2 : level.isRaining() ? 1 : 0;
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (!level.isClientSide && !state.is(oldState.getBlock())) {
            level.scheduleTick(pos, this, 20);
        }
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        int speed = weatherSpeed(level);
        if (speed != state.getValue(SPEED)) {
            level.setBlock(pos, state.setValue(SPEED, speed), Block.UPDATE_ALL);
        }
        level.scheduleTick(pos, this, 80 + random.nextInt(40));
    }
}
