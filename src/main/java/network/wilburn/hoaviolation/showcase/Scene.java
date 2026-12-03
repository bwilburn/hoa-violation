package network.wilburn.hoaviolation.showcase;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.entity.BannerPatternLayers;
import net.minecraft.world.level.block.entity.BannerPatterns;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

import network.wilburn.hoaviolation.Config;
import network.wilburn.hoaviolation.HoaViolation;
import network.wilburn.hoaviolation.block.CouchBlock;
import network.wilburn.hoaviolation.block.DecorBlock;
import network.wilburn.hoaviolation.block.FlamingoBlock;
import network.wilburn.hoaviolation.block.GhostBlock;
import network.wilburn.hoaviolation.block.GooseBlock;
import network.wilburn.hoaviolation.block.GooseBlockEntity;
import network.wilburn.hoaviolation.block.InflatableBlock;
import network.wilburn.hoaviolation.block.MailboxBlockEntity;
import network.wilburn.hoaviolation.block.PlanterBlockEntity;
import network.wilburn.hoaviolation.block.StringLightsBlock;
import network.wilburn.hoaviolation.block.TireBlock;
import network.wilburn.hoaviolation.block.ZapperBlock;
import network.wilburn.hoaviolation.entity.InspectorEntity;
import network.wilburn.hoaviolation.hoa.LotSurvey;

/** Development only: sets every decoration out on a flat world for the showcase screenshots. Runs on the server thread. */
final class Scene {
    private Scene() {}

    static final int GEESE = 0;
    static final int CLOSE = 20;
    static final int BIRDS = 40;
    static final int JUNK = 70;
    static final int EFFECTS = 100;
    static final int HOA = 130;
    static final int MOW = 160;

    private static BlockState decor(Block block, int rotation) {
        return block.defaultBlockState().setValue(DecorBlock.ROTATION, rotation);
    }

    private static void goose(ServerLevel level, BlockPos pos, GooseBlock.Outfit outfit, ItemStack worn, int rotation) {
        level.setBlock(pos, decor(HoaViolation.PORCH_GOOSE.get(), rotation).setValue(GooseBlock.OUTFIT, outfit), Block.UPDATE_ALL);
        if (!worn.isEmpty() && level.getBlockEntity(pos) instanceof GooseBlockEntity goose) {
            goose.setWorn(worn);
        }
    }

    static ItemStack blueCap() {
        ItemStack cap = new ItemStack(Items.LEATHER_HELMET);
        cap.set(DataComponents.DYED_COLOR, new DyedItemColor(0x3366CC, true));
        return cap;
    }

    static ItemStack creeperBanner(ServerLevel level) {
        var patterns = level.registryAccess().registryOrThrow(Registries.BANNER_PATTERN);
        ItemStack banner = new ItemStack(Items.BLUE_BANNER);
        banner.set(DataComponents.BANNER_PATTERNS, new BannerPatternLayers.Builder()
                .add(patterns.getHolderOrThrow(BannerPatterns.CREEPER), DyeColor.LIME)
                .add(patterns.getHolderOrThrow(BannerPatterns.BORDER), DyeColor.YELLOW)
                .build());
        return banner;
    }

    static void build(ServerLevel level, int g) {
        Config.INFLATABLES_DEFLATE.set(false);
        Config.GNOMES_TURN.set(false);
        Config.GRASS_GROWS.set(false);
        level.setDayTime(6000L);
        level.setWeatherParameters(1_000_000, 0, false, false);

        // 1. every outfit: front row and a staggered back row
        GooseBlock.Outfit[] front = {GooseBlock.Outfit.NONE, GooseBlock.Outfit.RAIN_SLICKER, GooseBlock.Outfit.SANTA_SUIT,
                GooseBlock.Outfit.WITCH, GooseBlock.Outfit.BUNNY, GooseBlock.Outfit.PILGRIM};
        GooseBlock.Outfit[] back = {GooseBlock.Outfit.SUPERHERO, GooseBlock.Outfit.GRADUATE, GooseBlock.Outfit.BEACH_DAY,
                GooseBlock.Outfit.PUMPKIN, GooseBlock.Outfit.LEATHER_CAP, GooseBlock.Outfit.BANNER_CAPE};
        for (int i = 0; i < 6; i++) {
            goose(level, new BlockPos(GEESE + 2 * i, g, 0), front[i], ItemStack.EMPTY, 0);
            ItemStack worn = back[i] == GooseBlock.Outfit.LEATHER_CAP ? blueCap()
                    : back[i] == GooseBlock.Outfit.BANNER_CAPE ? creeperBanner(level) : ItemStack.EMPTY;
            goose(level, new BlockPos(GEESE + 1 + 2 * i, g, -3), back[i], worn, 0);
        }

        // 2. close-up of the cap and the cape: facing us, side on, and from behind
        goose(level, new BlockPos(CLOSE, g, 0), GooseBlock.Outfit.LEATHER_CAP, blueCap(), 0);
        goose(level, new BlockPos(CLOSE + 2, g, 0), GooseBlock.Outfit.BANNER_CAPE, creeperBanner(level), 4);
        goose(level, new BlockPos(CLOSE + 4, g, 0), GooseBlock.Outfit.BANNER_CAPE, creeperBanner(level), 8);

        // 3. flamingos and gnomes
        BlockState flamingo = decor(HoaViolation.FLAMINGO.get(), 0);
        level.setBlock(new BlockPos(BIRDS, g, 0), flamingo, Block.UPDATE_ALL);
        level.setBlock(new BlockPos(BIRDS + 2, g, 0), flamingo.setValue(FlamingoBlock.POSE, FlamingoBlock.Pose.DOWN), Block.UPDATE_ALL);
        level.setBlock(new BlockPos(BIRDS + 4, g, 0), flamingo.setValue(FlamingoBlock.COLOR, DyeColor.LIME), Block.UPDATE_ALL);
        level.setBlock(new BlockPos(BIRDS + 6, g, 0), flamingo.setValue(FlamingoBlock.COLOR, DyeColor.LIGHT_BLUE)
                .setValue(FlamingoBlock.POSE, FlamingoBlock.Pose.DOWN), Block.UPDATE_ALL);
        level.setBlock(new BlockPos(BIRDS + 8, g, 0), flamingo.setValue(DecorBlock.ROTATION, 3), Block.UPDATE_ALL);
        level.setBlock(new BlockPos(BIRDS + 9, g, -1), flamingo.setValue(DecorBlock.ROTATION, 11), Block.UPDATE_ALL);
        level.setBlock(new BlockPos(BIRDS + 8, g, -2), flamingo.setValue(DecorBlock.ROTATION, 7)
                .setValue(FlamingoBlock.POSE, FlamingoBlock.Pose.DOWN), Block.UPDATE_ALL);
        Block[] gnomes = {HoaViolation.GNOME_FISHING.get(), HoaViolation.GNOME_WHEELBARROW.get(), HoaViolation.GNOME_NAPPING.get(),
                HoaViolation.GNOME_LANTERN.get()};
        for (int i = 0; i < 4; i++) {
            level.setBlock(new BlockPos(BIRDS + 1 + 2 * i, g, -3), decor(gnomes[i], 0), Block.UPDATE_ALL);
        }

        // 4. planters and yard junk
        planter(level, new BlockPos(JUNK, g, 0), HoaViolation.TOILET_PLANTER.get().defaultBlockState(), new ItemStack(Items.POPPY));
        planter(level, new BlockPos(JUNK + 2, g, 0), HoaViolation.TIRE_PLANTER.get().defaultBlockState(), new ItemStack(Items.DANDELION));
        planter(level, new BlockPos(JUNK + 4, g, 0), HoaViolation.TIRE_PLANTER.get().defaultBlockState(), new ItemStack(Items.ALLIUM),
                DyeColor.WHITE);
        planter(level, new BlockPos(JUNK + 6, g, 0), HoaViolation.TIRE_PLANTER.get().defaultBlockState().setValue(TireBlock.TIRES, 3),
                new ItemStack(Items.FERN), DyeColor.WHITE, DyeColor.PINK, DyeColor.CYAN);
        level.setBlock(new BlockPos(JUNK + 8, g, 0), decor(HoaViolation.MINECART_ON_BLOCKS.get(), 0), Block.UPDATE_ALL);
        level.setBlock(new BlockPos(JUNK + 10, g, 0), decor(HoaViolation.RECLINER.get(), 0), Block.UPDATE_ALL);
        BlockState couch = HoaViolation.LAWN_COUCH.get().defaultBlockState().setValue(CouchBlock.FACING, Direction.SOUTH);
        level.setBlock(new BlockPos(JUNK + 12, g, 0), couch, Block.UPDATE_ALL);
        level.setBlock(new BlockPos(JUNK + 13, g, 0), couch.setValue(CouchBlock.PART, CouchBlock.Part.RIGHT), Block.UPDATE_ALL);
        Block[] back4 = {HoaViolation.CUTOUT_GARDENER.get(), HoaViolation.CUTOUT_COW.get(), HoaViolation.SIGN_BEWARE_OF_DOG.get(),
                HoaViolation.SIGN_LIVE_LAUGH_MINE.get(), HoaViolation.SIGN_CREEPER_CROSSING.get()};
        for (int i = 0; i < back4.length; i++) {
            level.setBlock(new BlockPos(JUNK + 1 + 2 * i, g, -4), decor(back4[i], 0), Block.UPDATE_ALL);
        }
        fenceWithLights(level, JUNK + 11, JUNK + 14, g, -5);

        // 5. the decorations that do things (and lights and a lantern gnome for the night shot)
        level.setBlock(new BlockPos(EFFECTS, g, 0), decor(HoaViolation.INFLATABLE_SNOWMAN.get(), 0), Block.UPDATE_ALL);
        level.setBlock(new BlockPos(EFFECTS + 2, g, 0), decor(HoaViolation.INFLATABLE_TURKEY.get(), 0), Block.UPDATE_ALL);
        level.setBlock(new BlockPos(EFFECTS + 4, g, 0), decor(HoaViolation.INFLATABLE_GHOST.get(), 0), Block.UPDATE_ALL);
        level.setBlock(new BlockPos(EFFECTS + 6, g, 0), decor(HoaViolation.INFLATABLE_GHOST.get(), 0), Block.UPDATE_ALL);
        Block[] effects = {HoaViolation.PLASTIC_OWL.get(), HoaViolation.BUG_ZAPPER.get(), HoaViolation.WHIRLIGIG.get(),
                HoaViolation.WIND_CHIMES.get(), HoaViolation.GAZING_BALL.get(), HoaViolation.PLASTIC_DEER.get()};
        for (int i = 0; i < effects.length; i++) {
            level.setBlock(new BlockPos(EFFECTS - 1 + 2 * i, g, -3), decor(effects[i], 0), Block.UPDATE_ALL);
        }
        level.setBlock(new BlockPos(EFFECTS + 8, g, 0), decor(HoaViolation.GNOME_LANTERN.get(), 0), Block.UPDATE_ALL);
        fenceWithLights(level, EFFECTS + 7, EFFECTS + 10, g, -2);

        // 6. a lot: a house front with a door, a mailbox, the three stages of lawn
        for (int x = HOA - 2; x <= HOA + 4; x++) {
            for (int y = g; y < g + 4; y++) {
                level.setBlock(new BlockPos(x, y, -3), Blocks.OAK_PLANKS.defaultBlockState(), Block.UPDATE_ALL);
            }
        }
        BlockState door = Blocks.OAK_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.NORTH);
        level.setBlock(new BlockPos(HOA + 1, g, -3), door.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER), Block.UPDATE_CLIENTS);
        level.setBlock(new BlockPos(HOA + 1, g + 1, -3), door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER), Block.UPDATE_CLIENTS);
        BlockPos box = new BlockPos(HOA - 1, g, 0);
        level.setBlock(box, decor(HoaViolation.MAILBOX.get(), 0), Block.UPDATE_ALL);
        if (level.getBlockEntity(box) instanceof MailboxBlockEntity mailbox) {
            mailbox.deliver(level, sampleNotice());
        }
        for (int x = HOA - 2; x <= HOA + 6; x++) {
            for (int z = 2; z <= 4; z++) {
                BlockPos at = new BlockPos(x, g, z);
                if (x >= HOA + 4) {
                    DoublePlantBlock.placeAt(level, Blocks.TALL_GRASS.defaultBlockState(), at, Block.UPDATE_ALL);
                } else if (x >= HOA + 1) {
                    level.setBlock(at, Blocks.SHORT_GRASS.defaultBlockState(), Block.UPDATE_ALL);
                }
            }
        }
        mowingLawn(level, g);
    }

    /**
     * A lawn for the mower shots. The neighbour pushes east along z 0 with short grass ahead and a mown lawn on the
     * camera's side (z 2 and up); the camera player pushes east along z -4.5 into tall grass.
     */
    static void mowingLawn(ServerLevel level, int g) {
        for (int x = MOW - 3; x <= MOW + 14; x++) {
            for (int z = -9; z <= 1; z++) {
                BlockPos at = new BlockPos(x, g, z);
                boolean tall;
                if (z >= -1) {
                    if (x < MOW + 6) {
                        continue;                      // mown behind the neighbour
                    }
                    tall = false;
                } else if (z == -2) {
                    tall = false;
                } else if (z >= -6) {
                    if (x < MOW + 4) {
                        continue;                      // mown behind the camera player
                    }
                    tall = (x * 7 + z * 13) % 4 != 0;
                } else {
                    tall = true;
                }
                if (tall) {
                    DoublePlantBlock.placeAt(level, Blocks.TALL_GRASS.defaultBlockState(), at, Block.UPDATE_ALL);
                } else {
                    level.setBlock(at, Blocks.SHORT_GRASS.defaultBlockState(), Block.UPDATE_ALL);
                }
            }
        }
    }

    private static void planter(ServerLevel level, BlockPos pos, BlockState state, ItemStack plant, DyeColor... paints) {
        level.setBlock(pos, state, Block.UPDATE_ALL);
        if (level.getBlockEntity(pos) instanceof PlanterBlockEntity planter) {
            for (int i = 0; i < paints.length; i++) {
                planter.setPaint(i, paints[i]);
            }
            planter.setPlant(plant);
        }
    }

    private static void fenceWithLights(ServerLevel level, int fromX, int toX, int g, int z) {
        for (int x = fromX; x <= toX; x++) {
            level.setBlock(new BlockPos(x, g, z), Blocks.OAK_FENCE.defaultBlockState(), Block.UPDATE_ALL);
        }
        for (int x = fromX; x <= toX; x++) {
            BlockState lights = HoaViolation.STRING_LIGHTS.get().defaultBlockState()
                    .setValue(StringLightsBlock.FACING, Direction.SOUTH).setValue(StringLightsBlock.ON_FENCE, true);
            level.setBlock(new BlockPos(x, g, z + 1), lights, Block.UPDATE_ALL);
        }
    }

    static CompoundTag sampleNotice() {
        CompoundTag tag = new LotSurvey.Result(24, 60, 22, 3, true, true, true).toNotice("Dev", 11);
        tag.putBoolean("grass", true);
        tag.putInt("grassPercent", 37);
        return tag;
    }

    /** Before the day shots: everything up. */
    static void inflate(ServerLevel level, int g, boolean up) {
        Config.INFLATABLES_DEFLATE.set(!up);
        for (int x = EFFECTS; x <= EFFECTS + 6; x += 2) {
            BlockPos pos = new BlockPos(x, g, 0);
            BlockState state = level.getBlockState(pos);
            if (state.getBlock() instanceof InflatableBlock) {
                level.setBlock(pos, state.setValue(InflatableBlock.INFLATED, up), Block.UPDATE_ALL);
            }
        }
        BlockPos leaning = new BlockPos(EFFECTS + 6, g, 0);
        if (up && level.getBlockState(leaning).hasProperty(GhostBlock.WOBBLE)) {
            level.setBlock(leaning, level.getBlockState(leaning).setValue(GhostBlock.WOBBLE, 1), Block.UPDATE_ALL);
        }
    }

    /** Puts a fresh ghost down already leaning, and shoots it before its own clock stands it up again. */
    static void leanGhost(ServerLevel level, int g) {
        Config.INFLATABLES_DEFLATE.set(false);
        BlockPos pos = new BlockPos(EFFECTS + 6, g, 0);
        level.removeBlock(pos, false);
        level.setBlock(pos, decor(HoaViolation.INFLATABLE_GHOST.get(), 0).setValue(InflatableBlock.INFLATED, true)
                .setValue(GhostBlock.WOBBLE, 1), Block.UPDATE_ALL);
    }

    static void night(ServerLevel level, int g) {
        level.setDayTime(18000L);
        inflate(level, g, true);
        BlockPos zapper = new BlockPos(EFFECTS + 1, g, -3);
        if (level.getBlockState(zapper).hasProperty(ZapperBlock.LIT)) {
            level.setBlock(zapper, level.getBlockState(zapper).setValue(ZapperBlock.LIT, true), Block.UPDATE_ALL);
        }
    }

    static void inspector(ServerLevel level, int g) {
        level.setDayTime(6000L);
        InspectorEntity inspector = InspectorEntity.spawnAt(level, new BlockPos(HOA - 1, g, 0), new BlockPos(HOA + 400, g, 400),
                new BlockPos(HOA + 3, g, -1), sampleNotice());
        if (inspector != null) {
            inspector.setNoAi(true);
            inspector.setYRot(20.0f);
            inspector.setYHeadRot(20.0f);
            inspector.setYBodyRot(20.0f);
        }
    }
}
