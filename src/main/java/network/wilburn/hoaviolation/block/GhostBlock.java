package network.wilburn.hoaviolation.block;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/** The inflatable ghost. Like the others, plus it wobbles in the rain: upright, leaning one way, upright, the other way. */
public class GhostBlock extends InflatableBlock {
    /** 0 upright, 1 and 2 leaning to either side. */
    public static final IntegerProperty WOBBLE = IntegerProperty.create("wobble", 0, 2);

    public GhostBlock(Properties properties, int halfWidth, int height) {
        super(properties, halfWidth, height);
        this.registerDefaultState(this.defaultBlockState().setValue(WOBBLE, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(WOBBLE);
    }

    /** The next lean: none unless it is up and getting rained on, otherwise back to upright between leans. */
    public static int nextWobble(int current, boolean upInTheRain, RandomSource random) {
        if (!upInTheRain) {
            return 0;
        }
        return current == 0 ? 1 + random.nextInt(2) : 0;
    }

    private static boolean rainedOn(ServerLevel level, BlockPos pos) {
        return level.isRainingAt(pos.above());
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        boolean up = shouldBeInflated(level);
        int wobble = nextWobble(state.getValue(WOBBLE), up && rainedOn(level, pos), random);
        if (wobble != state.getValue(WOBBLE)) {
            level.setBlock(pos, state.setValue(WOBBLE, wobble), Block.UPDATE_CLIENTS);
            state = level.getBlockState(pos);
        }
        super.tick(state, level, pos, random);
    }

    /** In the rain it looks again every half second, to keep wobbling. */
    @Override
    protected int nextTick(ServerLevel level, BlockPos pos, RandomSource random) {
        return rainedOn(level, pos) ? 8 + random.nextInt(5) : super.nextTick(level, pos, random);
    }
}
