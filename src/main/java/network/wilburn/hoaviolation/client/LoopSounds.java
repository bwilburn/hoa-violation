package network.wilburn.hoaviolation.client;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.level.block.state.BlockState;

import network.wilburn.hoaviolation.Config;
import network.wilburn.hoaviolation.HoaViolation;
import network.wilburn.hoaviolation.block.InflatableBlock;
import network.wilburn.hoaviolation.block.ZapperBlock;

/**
 * The quiet background loops: blower fans on inflated inflatables, the zapper's buzz, the hum of the lights,
 * the tick of a whirligig. Purely client-side; each player can switch them off in hoaviolation-client.toml.
 */
public final class LoopSounds {
    private LoopSounds() {}

    public enum Kind {
        BLOWER(0.45f, 8), ZAPPER(0.35f, 8), LIGHTS(0.25f, 3), WHIRLIGIG(0.3f, 6);

        public final float volume;
        /** How close you have to be before the loop starts. */
        public final int range;

        Kind(float volume, int range) {
            this.volume = volume;
            this.range = range;
        }

        public SoundEvent sound() {
            return switch (this) {
                case BLOWER -> HoaViolation.BLOWER_LOOP.get();
                case ZAPPER -> HoaViolation.ZAPPER_LOOP.get();
                case LIGHTS -> HoaViolation.LIGHTS_LOOP.get();
                case WHIRLIGIG -> HoaViolation.WHIRLIGIG_LOOP.get();
            };
        }
    }

    /** At most this many loops of one kind at a time, so a fence full of lights doesn't use up every sound channel. */
    private static final int MAX_PER_KIND = 4;
    private static final Map<BlockPos, BlockLoopSound> PLAYING = new HashMap<>();
    private static int ticks;

    /** Which loop a block should be making right now, or null. */
    public static Kind kindOf(BlockState state) {
        if (state.getBlock() instanceof InflatableBlock) {
            return state.getValue(InflatableBlock.INFLATED) ? Kind.BLOWER : null;
        }
        if (state.getBlock() instanceof ZapperBlock) {
            return state.getValue(ZapperBlock.LIT) ? Kind.ZAPPER : null;
        }
        if (state.is(HoaViolation.STRING_LIGHTS.get())) {
            return Kind.LIGHTS;
        }
        return state.is(HoaViolation.WHIRLIGIG.get()) ? Kind.WHIRLIGIG : null;
    }

    private static void stopAll() {
        Minecraft minecraft = Minecraft.getInstance();
        for (BlockLoopSound sound : PLAYING.values()) {
            minecraft.getSoundManager().stop(sound);
        }
        PLAYING.clear();
    }

    public static void tick() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.player == null) {
            PLAYING.clear();
            return;
        }
        if (++ticks % 20 != 0) {
            return;
        }
        PLAYING.values().removeIf(BlockLoopSound::isStopped);
        if (!Config.CLIENT.isLoaded() || !Config.BACKGROUND_LOOPS.get()) {
            stopAll();
            return;
        }
        int[] counts = new int[Kind.values().length];
        for (BlockLoopSound sound : PLAYING.values()) {
            counts[sound.kind.ordinal()]++;
        }
        BlockPos center = minecraft.player.blockPosition();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int dx = -8; dx <= 8; dx++) {
            for (int dy = -5; dy <= 5; dy++) {
                for (int dz = -8; dz <= 8; dz++) {
                    pos.set(center.getX() + dx, center.getY() + dy, center.getZ() + dz);
                    BlockState state = minecraft.level.getBlockState(pos);
                    if (state.isAir()) {
                        continue;
                    }
                    Kind kind = kindOf(state);
                    if (kind == null || counts[kind.ordinal()] >= MAX_PER_KIND || PLAYING.containsKey(pos)
                            || dx * dx + dy * dy + dz * dz > kind.range * kind.range) {
                        continue;
                    }
                    BlockPos at = pos.immutable();
                    BlockLoopSound sound = new BlockLoopSound(kind, at);
                    PLAYING.put(at, sound);
                    minecraft.getSoundManager().play(sound);
                    counts[kind.ordinal()]++;
                }
            }
        }
    }
}
