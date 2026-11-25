package network.wilburn.hoaviolation.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import network.wilburn.hoaviolation.Config;

/** A plastic deer. Wild wolves creep up on it, work out that it is plastic, and leave it alone for a while. */
public class DeerBlock extends DecorBlock {
    private static final String FOOLED_UNTIL = "hoaviolation.deer_until";

    public DeerBlock(Properties properties, int halfWidth, int height) {
        super(properties, halfWidth, height);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (!level.isClientSide && !state.is(oldState.getBlock())) {
            level.scheduleTick(pos, this, 100);
        }
    }

    /** One round of fooling wolves. Returns how many wolves are on their way or just gave up. */
    public static int lure(ServerLevel level, BlockPos pos) {
        long now = level.getGameTime();
        int busy = 0;
        for (Wolf wolf : level.getEntitiesOfClass(Wolf.class, new AABB(pos).inflate(12.0, 4.0, 12.0))) {
            if (wolf.isTame() || wolf.getTarget() != null || wolf.getPersistentData().getLong(FOOLED_UNTIL) > now) {
                continue;
            }
            busy++;
            if (wolf.distanceToSqr(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5) > 2.5 * 2.5) {
                wolf.getNavigation().moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0.8);
            } else {
                wolf.getNavigation().stop();
                wolf.playSound(SoundEvents.WOLF_WHINE, 1.0f, 1.0f);
                level.sendParticles(ParticleTypes.SMOKE, wolf.getX(), wolf.getEyeY() + 0.3, wolf.getZ(), 4, 0.1, 0.1, 0.1, 0.01);
                wolf.getPersistentData().putLong(FOOLED_UNTIL, now + 2400L);
            }
        }
        return busy;
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (Config.DEER_FOOLS_WOLVES.get()) {
            lure(level, pos);
        }
        level.scheduleTick(pos, this, 60 + random.nextInt(20));
    }
}
