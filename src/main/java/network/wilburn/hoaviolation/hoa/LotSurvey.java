package network.wilburn.hoaviolation.hoa;

import java.time.LocalDate;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.Heightmap;

import network.wilburn.hoaviolation.Config;
import network.wilburn.hoaviolation.HoaViolation;
import network.wilburn.hoaviolation.block.CouchBlock;
import network.wilburn.hoaviolation.block.FlamingoBlock;
import network.wilburn.hoaviolation.block.GnomeBlock;
import network.wilburn.hoaviolation.block.GooseBlock;
import network.wilburn.hoaviolation.block.InflatableBlock;

/** Everything the HOA knows how to count on a lot: how tacky it is, and how long the grass has got. */
public final class LotSurvey {
    private LotSurvey() {}

    /** How far above and below the mailbox a lot reaches. */
    public static final int UP = 12;
    public static final int DOWN = 6;

    public record Result(int tackiness, int lawn, int overgrown, int flamingos, boolean minecart, boolean plumbing,
            boolean holiday) {
        /** Share of the lawn that is tall grass, 0-100. */
        public int overgrownPercent() {
            return this.lawn == 0 ? 0 : this.overgrown * 100 / this.lawn;
        }

        public boolean lawnViolation() {
            return new Lawn(this.lawn, this.overgrown).violation();
        }

        public boolean tackyViolation() {
            return this.tackiness >= Config.TACKINESS_LIMIT.get();
        }

        public boolean anyViolation() {
            return this.tackyViolation() || this.lawnViolation();
        }

        /** What goes on the notice. */
        public CompoundTag toNotice(String owner, long day) {
            CompoundTag tag = new CompoundTag();
            tag.putString("owner", owner);
            tag.putLong("day", day);
            tag.putInt("tackiness", this.tackiness);
            tag.putInt("limit", Config.TACKINESS_LIMIT.get());
            tag.putBoolean("tacky", this.tackyViolation());
            tag.putBoolean("grass", this.lawnViolation());
            tag.putInt("grassPercent", this.overgrownPercent());
            tag.putBoolean("minecart", this.minecart);
            tag.putBoolean("plumbing", this.plumbing);
            tag.putBoolean("holiday", this.holiday);
            return tag;
        }
    }

    /** Just the lawn: how many columns of turf are open to the sky, and how many of those have tall grass. */
    public record Lawn(int lawn, int overgrown) {
        public int overgrownPercent() {
            return this.lawn == 0 ? 0 : this.overgrown * 100 / this.lawn;
        }

        /** A few stray tufts on a tiny lawn don't count. */
        public boolean violation() {
            return this.lawn >= 8 && this.overgrownPercent() > Config.OVERGROWN_PERCENT.get();
        }
    }

    /** Tackiness points for one block. String lights are counted separately (they are capped). */
    public static int points(BlockState state) {
        Block block = state.getBlock();
        if (block instanceof FlamingoBlock || block instanceof GnomeBlock) {
            return 1;
        }
        if (block instanceof GooseBlock) {
            return 2;
        }
        if (block instanceof InflatableBlock) {
            return 3;
        }
        if (block instanceof CouchBlock) {
            return state.getValue(CouchBlock.PART) == CouchBlock.Part.LEFT ? 5 : 0;
        }
        if (state.is(HoaViolation.TIRE_PLANTER.get())) {
            return 2;
        }
        if (state.is(HoaViolation.TOILET_PLANTER.get())) {
            return 4;
        }
        if (state.is(HoaViolation.MINECART_ON_BLOCKS.get())) {
            return 5;
        }
        if (state.is(HoaViolation.RECLINER.get())) {
            return 3;
        }
        if (state.is(HoaViolation.BUG_ZAPPER.get()) || state.is(HoaViolation.PLASTIC_DEER.get())) {
            return 2;
        }
        if (state.is(HoaViolation.SIGN_BEWARE_OF_DOG.get()) || state.is(HoaViolation.SIGN_LIVE_LAUGH_MINE.get())
                || state.is(HoaViolation.SIGN_CREEPER_CROSSING.get()) || state.is(HoaViolation.CUTOUT_GARDENER.get())
                || state.is(HoaViolation.CUTOUT_COW.get()) || state.is(HoaViolation.PLASTIC_OWL.get())
                || state.is(HoaViolation.WHIRLIGIG.get()) || state.is(HoaViolation.WIND_CHIMES.get())
                || state.is(HoaViolation.GAZING_BALL.get())) {
            return 1;
        }
        return 0;
    }

    /** Christmas things outside December, the turkey outside November, spooky things outside October. */
    public static boolean outOfSeason(BlockState state, LocalDate date) {
        int month = date.getMonthValue();
        if (state.is(HoaViolation.STRING_LIGHTS.get()) || state.is(HoaViolation.INFLATABLE_SNOWMAN.get())) {
            return month != 12;
        }
        if (state.is(HoaViolation.INFLATABLE_TURKEY.get())) {
            return month != 11;
        }
        if (state.is(HoaViolation.INFLATABLE_GHOST.get())) {
            return month != 10;
        }
        if (state.getBlock() instanceof GooseBlock && !state.getValue(GooseBlock.SEASONAL)) {
            return switch (state.getValue(GooseBlock.OUTFIT)) {
                case SANTA_SUIT -> month != 12;
                case PILGRIM -> month != 11;
                case WITCH, PUMPKIN -> month != 10;
                default -> false;
            };
        }
        return false;
    }

    private static boolean isTallGrass(BlockState state) {
        return (state.is(Blocks.TALL_GRASS) || state.is(Blocks.LARGE_FERN))
                && state.getValue(DoublePlantBlock.HALF) == DoubleBlockHalf.LOWER;
    }

    /** Looks over the lot around a mailbox. */
    public static Result survey(ServerLevel level, BlockPos center, int radius) {
        int tackiness = 0;
        int lights = 0;
        int flamingos = 0;
        boolean minecart = false;
        boolean plumbing = false;
        boolean holiday = false;
        LocalDate today = LocalDate.now();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = center.getX() - radius; x <= center.getX() + radius; x++) {
            for (int z = center.getZ() - radius; z <= center.getZ() + radius; z++) {
                pos.set(x, center.getY(), z);
                if (!level.isLoaded(pos)) {
                    continue;
                }
                for (int y = center.getY() - DOWN; y <= center.getY() + UP; y++) {
                    BlockState state = level.getBlockState(pos.set(x, y, z));
                    if (state.isAir()) {
                        continue;
                    }
                    if (state.is(HoaViolation.STRING_LIGHTS.get())) {
                        lights++;
                    } else if (state.getBlock() instanceof FlamingoBlock) {
                        flamingos++;
                    }
                    tackiness += points(state);
                    minecart |= state.is(HoaViolation.MINECART_ON_BLOCKS.get());
                    plumbing |= state.is(HoaViolation.TOILET_PLANTER.get());
                    holiday |= outOfSeason(state, today);
                }
            }
        }
        tackiness += Math.min(5, (lights + 3) / 4);    // a whole fence of lights is worth at most 5
        Lawn grass = lawn(level, center, radius);
        return new Result(tackiness, grass.lawn(), grass.overgrown(), flamingos, minecart, plumbing, holiday);
    }

    /** Counts the lawn alone: one height lookup per column, so cheap enough to run while someone mows. */
    public static Lawn lawn(ServerLevel level, BlockPos center, int radius) {
        int lawn = 0;
        int overgrown = 0;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = center.getX() - radius; x <= center.getX() + radius; x++) {
            for (int z = center.getZ() - radius; z <= center.getZ() + radius; z++) {
                if (!level.isLoaded(pos.set(x, center.getY(), z))) {
                    continue;
                }
                int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                if (top < center.getY() - DOWN || top > center.getY() + UP) {
                    continue;
                }
                if (level.getBlockState(pos.set(x, top - 1, z)).is(Blocks.GRASS_BLOCK)) {
                    lawn++;
                    if (isTallGrass(level.getBlockState(pos.set(x, top, z)))) {
                        overgrown++;
                    }
                }
            }
        }
        return new Lawn(lawn, overgrown);
    }

    /** Grows one column of the lot by one stage: bare turf sprouts short grass, short grass becomes tall grass. */
    public static boolean growAt(ServerLevel level, BlockPos center, int x, int z) {
        BlockPos probe = new BlockPos(x, center.getY(), z);
        if (!level.isLoaded(probe)) {
            return false;
        }
        int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        if (top < center.getY() - DOWN || top > center.getY() + UP) {
            return false;
        }
        BlockPos pos = new BlockPos(x, top, z);
        if (!level.getBlockState(pos.below()).is(Blocks.GRASS_BLOCK)) {
            return false;
        }
        BlockState here = level.getBlockState(pos);
        if (here.isAir()) {
            level.setBlock(pos, Blocks.SHORT_GRASS.defaultBlockState(), Block.UPDATE_ALL);
            return true;
        }
        if (here.is(Blocks.SHORT_GRASS) && level.getBlockState(pos.above()).isAir()) {
            DoublePlantBlock.placeAt(level, Blocks.TALL_GRASS.defaultBlockState(), pos, Block.UPDATE_CLIENTS);
            return true;
        }
        return false;
    }

    public static String band(int tackiness) {
        return band(tackiness, Config.tackinessLimit());
    }

    /** Tasteful below half the limit, festive up to it, tacky up to one and a half times it, glorious beyond. */
    public static String band(int tackiness, int limit) {
        if (tackiness >= limit * 3 / 2) {
            return "glorious";
        }
        if (tackiness >= limit) {
            return "tacky";
        }
        return tackiness >= limit / 2 ? "festive" : "tasteful";
    }
}
