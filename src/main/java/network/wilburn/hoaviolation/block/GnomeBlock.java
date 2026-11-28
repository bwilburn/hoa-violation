package network.wilburn.hoaviolation.block;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import network.wilburn.hoaviolation.Config;
import network.wilburn.hoaviolation.HoaViolation;

/** A garden gnome. When nobody is looking at it, it turns to face the nearest player. */
public class GnomeBlock extends DecorBlock {
    private static final double NOTICE_RANGE = 12.0;

    public GnomeBlock(Properties properties, int halfWidth, int height) {
        super(properties, halfWidth, height);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (!level.isClientSide && !state.is(oldState.getBlock())) {
            level.scheduleTick(pos, this, 60);
        }
    }

    /** True if the spot could be on this player's screen: within about 75 degrees of where they look, enough for wide FOVs. */
    public static boolean isWatching(Player player, BlockPos pos) {
        Vec3 toGnome = Vec3.atCenterOf(pos).subtract(player.getEyePosition());
        if (toGnome.lengthSqr() > 48.0 * 48.0) {
            return false;
        }
        return toGnome.normalize().dot(player.getViewVector(1.0f)) > 0.25;
    }

    /**
     * Where the gnome wants to face: toward the nearest player in range, unless any player is watching it,
     * in which case it stays exactly as it is.
     */
    public static int wantedRotation(BlockPos pos, int current, java.util.List<? extends Player> players) {
        Player nearest = null;
        double best = NOTICE_RANGE * NOTICE_RANGE;
        for (Player player : players) {
            if (player.isSpectator()) {
                continue;
            }
            if (isWatching(player, pos)) {
                return current;
            }
            double distance = player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
            if (distance < best) {
                best = distance;
                nearest = player;
            }
        }
        return nearest == null ? current : rotationToward(pos, nearest.getX(), nearest.getZ());
    }

    /** Turns the gnome if it wants to turn. Returns true if it moved. */
    public static boolean turn(ServerLevel level, BlockPos pos, BlockState state) {
        int wanted = wantedRotation(pos, state.getValue(ROTATION), level.players());
        if (wanted == state.getValue(ROTATION)) {
            return false;
        }
        level.setBlock(pos, state.setValue(ROTATION, wanted), Block.UPDATE_ALL);
        level.playSound(null, pos, HoaViolation.GNOME_SCRAPE.get(), SoundSource.BLOCKS, 0.35f, 0.9f + level.random.nextFloat() * 0.2f);
        return true;
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (Config.GNOMES_TURN.get()) {
            turn(level, pos, state);
        }
        level.scheduleTick(pos, this, 40 + random.nextInt(40));
    }
}
