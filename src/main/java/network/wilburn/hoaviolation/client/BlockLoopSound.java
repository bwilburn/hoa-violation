package network.wilburn.hoaviolation.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.state.BlockState;

import network.wilburn.hoaviolation.block.WhirligigBlock;

/** One looping sound sitting on a block. It stops itself when the block changes or the player walks away. */
public class BlockLoopSound extends AbstractTickableSoundInstance {
    public final LoopSounds.Kind kind;
    private final BlockPos pos;

    public BlockLoopSound(LoopSounds.Kind kind, BlockPos pos) {
        super(kind.sound(), SoundSource.BLOCKS, SoundInstance.createUnseededRandom());
        this.kind = kind;
        this.pos = pos;
        this.looping = true;
        this.delay = 0;
        this.attenuation = SoundInstance.Attenuation.LINEAR;
        this.x = pos.getX() + 0.5;
        this.y = pos.getY() + 0.5;
        this.z = pos.getZ() + 0.5;
        this.volume = kind.volume;
        this.pitch = 1.0f;
    }

    @Override
    public void tick() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.player == null) {
            this.stop();
            return;
        }
        BlockState state = minecraft.level.getBlockState(this.pos);
        double far = this.kind.range + 6.0;
        if (LoopSounds.kindOf(state) != this.kind || minecraft.player.distanceToSqr(this.x, this.y, this.z) > far * far) {
            this.stop();
            return;
        }
        if (this.kind == LoopSounds.Kind.WHIRLIGIG) {
            // the tick speeds up with the weather
            this.pitch = 1.0f + 0.35f * state.getValue(WhirligigBlock.SPEED);
        }
    }

    @Override
    public boolean canStartSilent() {
        return true;
    }
}
