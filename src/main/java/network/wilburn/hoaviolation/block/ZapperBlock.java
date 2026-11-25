package network.wilburn.hoaviolation.block;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Bee;
import net.minecraft.world.entity.monster.Endermite;
import net.minecraft.world.entity.monster.Silverfish;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.AABB;

import network.wilburn.hoaviolation.Config;
import network.wilburn.hoaviolation.HoaViolation;

/** A bug zapper on a hook. Lit from dusk to dawn; while lit it zaps silverfish, endermites and angry pinata bees. */
public class ZapperBlock extends DecorBlock {
    public static final BooleanProperty LIT = BooleanProperty.create("lit");
    /** The tag Pinata Party puts on everything that comes out of a pinata. */
    public static final String PINATA_CRITTER_TAG = "pinataparty.party_critter";

    public ZapperBlock(Properties properties, int halfWidth, int height) {
        super(properties, halfWidth, height);
        this.registerDefaultState(this.defaultBlockState().setValue(LIT, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(LIT);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (!level.isClientSide && !state.is(oldState.getBlock())) {
            level.scheduleTick(pos, this, 20);
        }
    }

    public static boolean isBug(Entity entity) {
        if (!entity.isAlive()) {
            return false;
        }
        if (entity instanceof Silverfish || entity instanceof Endermite) {
            return true;
        }
        return entity instanceof Bee bee && bee.isAngry() && bee.getTags().contains(PINATA_CRITTER_TAG);
    }

    /** Kills one bug in range. Returns true if it got one. */
    public static boolean zap(ServerLevel level, BlockPos pos) {
        int range = Config.ZAPPER_RANGE.get();
        if (range <= 0) {
            return false;
        }
        List<Mob> bugs = level.getEntitiesOfClass(Mob.class, new AABB(pos).inflate(range), ZapperBlock::isBug);
        if (bugs.isEmpty()) {
            return false;
        }
        Mob bug = bugs.get(level.random.nextInt(bugs.size()));
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, bug.getX(), bug.getY() + bug.getBbHeight() * 0.5, bug.getZ(),
                12, 0.2, 0.2, 0.2, 0.3);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5,
                6, 0.15, 0.25, 0.15, 0.1);
        level.playSound(null, pos, HoaViolation.ZAP.get(), SoundSource.BLOCKS, 0.9f, 0.9f + level.random.nextFloat() * 0.3f);
        bug.hurt(level.damageSources().magic(), 1000.0f);
        return true;
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        boolean night = InflatableBlock.isNight(level);
        if (night != state.getValue(LIT)) {
            level.setBlock(pos, state.setValue(LIT, night), Block.UPDATE_ALL);
        }
        if (night) {
            zap(level, pos);
        }
        level.scheduleTick(pos, this, night ? 10 : 100);
    }
}
