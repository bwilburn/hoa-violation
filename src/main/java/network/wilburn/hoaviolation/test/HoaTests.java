package network.wilburn.hoaviolation.test;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Phantom;
import net.minecraft.world.entity.monster.Silverfish;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.level.block.entity.BannerPatternLayers;
import net.minecraft.world.level.block.entity.BannerPatterns;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import network.wilburn.hoaviolation.GameEvents;
import network.wilburn.hoaviolation.Config;
import network.wilburn.hoaviolation.HoaViolation;
import network.wilburn.hoaviolation.block.CouchBlock;
import network.wilburn.hoaviolation.block.DecorBlock;
import network.wilburn.hoaviolation.block.FlamingoBlock;
import network.wilburn.hoaviolation.block.GhostBlock;
import network.wilburn.hoaviolation.block.GooseBlockEntity;
import network.wilburn.hoaviolation.block.GnomeBlock;
import network.wilburn.hoaviolation.block.GooseBlock;
import network.wilburn.hoaviolation.block.InflatableBlock;
import network.wilburn.hoaviolation.block.MailboxBlock;
import network.wilburn.hoaviolation.block.MailboxBlockEntity;
import network.wilburn.hoaviolation.block.NoticeBlock;
import network.wilburn.hoaviolation.block.PlanterBlockEntity;
import network.wilburn.hoaviolation.block.StringLightsBlock;
import network.wilburn.hoaviolation.block.TireBlock;
import network.wilburn.hoaviolation.block.ZapperBlock;
import network.wilburn.hoaviolation.entity.InspectorEntity;
import network.wilburn.hoaviolation.entity.SeatEntity;
import network.wilburn.hoaviolation.hoa.LotSurvey;
import network.wilburn.hoaviolation.hoa.Lots;
import network.wilburn.hoaviolation.item.MowerItem;
import network.wilburn.hoaviolation.item.NoticeItem;

/**
 * Server-side checks, run by `./gradlew runGameTestServer` (CI does this on every push).
 * Only registered when game tests are switched on, so they never run on the real server.
 * The arena ("lawn") is a 9x9 patch of grass blocks, open to the sky. A test's origin is the block under the
 * arena's corner, so the turf is at y = 1 and (4, 2, 4) is the middle of the lawn, standing on it.
 */
@GameTestHolder(HoaViolation.MODID)
@PrefixGameTestTemplate(false)
public class HoaTests {
    private static final BlockPos MID = new BlockPos(4, 2, 4);

    private static ServerPlayer player(GameTestHelper helper) {
        ServerPlayer p = helper.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        Vec3 at = helper.absoluteVec(new Vec3(1.5, 2.0, 1.5));
        p.teleportTo(at.x, at.y, at.z);
        p.getInventory().clearContent();
        return p;
    }

    private static BlockHitResult hit(GameTestHelper helper, BlockPos rel) {
        BlockPos abs = helper.absolutePos(rel);
        return new BlockHitResult(Vec3.atCenterOf(abs), Direction.UP, abs, false);
    }

    private static void use(GameTestHelper helper, BlockPos rel, ServerPlayer p, ItemStack stack) {
        p.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockState state = helper.getBlockState(rel);
        var result = state.useItemOn(p.getMainHandItem(), helper.getLevel(), p, InteractionHand.MAIN_HAND, hit(helper, rel));
        if (result == net.minecraft.world.ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION) {
            helper.getBlockState(rel).useWithoutItem(helper.getLevel(), p, hit(helper, rel));
        }
    }

    private static ItemEntity firstDropped(GameTestHelper helper, Item item) {
        AABB box = new AABB(helper.absolutePos(MID)).inflate(5.0);
        for (ItemEntity e : helper.getLevel().getEntitiesOfClass(ItemEntity.class, box)) {
            if (e.getItem().is(item)) {
                return e;
            }
        }
        return null;
    }

    private static boolean hasAdvancement(ServerPlayer p, String name) {
        var holder = p.getServer().getAdvancements().get(HoaViolation.id(name));
        return holder != null && p.getAdvancements().getOrStartProgress(holder).isDone();
    }

    private static int countDropped(GameTestHelper helper, Item item) {
        AABB box = new AABB(helper.absolutePos(MID)).inflate(5.0);
        int n = 0;
        for (ItemEntity e : helper.getLevel().getEntitiesOfClass(ItemEntity.class, box)) {
            if (e.getItem().is(item)) {
                n += e.getItem().getCount();
            }
        }
        return n;
    }

    // --- the porch goose --------------------------------------------------------

    @GameTest(template = "lawn", skyAccess = true)
    public static void gooseDressesAndUndresses(GameTestHelper helper) {
        ServerPlayer p = player(helper);
        helper.setBlock(MID, HoaViolation.PORCH_GOOSE.get());

        use(helper, MID, p, new ItemStack(HoaViolation.OUTFIT_SANTA_SUIT.get()));
        helper.assertTrue(helper.getBlockState(MID).getValue(GooseBlock.OUTFIT) == GooseBlock.Outfit.SANTA_SUIT, "santa suit should be on");
        helper.assertTrue(p.getMainHandItem().isEmpty(), "the outfit is used up");

        use(helper, MID, p, new ItemStack(HoaViolation.OUTFIT_WITCH.get()));
        helper.assertTrue(helper.getBlockState(MID).getValue(GooseBlock.OUTFIT) == GooseBlock.Outfit.WITCH, "witch should replace santa");
        helper.assertTrue(countDropped(helper, HoaViolation.OUTFIT_SANTA_SUIT.get()) == 1, "the santa suit should pop off");

        use(helper, MID, p, new ItemStack(Items.CARVED_PUMPKIN));
        helper.assertTrue(helper.getBlockState(MID).getValue(GooseBlock.OUTFIT) == GooseBlock.Outfit.PUMPKIN, "a carved pumpkin is an outfit");

        p.setShiftKeyDown(true);
        use(helper, MID, p, ItemStack.EMPTY);
        p.setShiftKeyDown(false);
        helper.assertTrue(helper.getBlockState(MID).getValue(GooseBlock.OUTFIT) == GooseBlock.Outfit.NONE, "sneak + empty hand undresses");
        helper.assertTrue(countDropped(helper, Items.CARVED_PUMPKIN) == 1, "the pumpkin comes back");

        use(helper, MID, p, new ItemStack(HoaViolation.SEASONAL_WARDROBE.get()));
        BlockState seasonal = helper.getBlockState(MID);
        helper.assertTrue(seasonal.getValue(GooseBlock.SEASONAL), "the wardrobe makes the goose seasonal");
        helper.assertTrue(seasonal.getValue(GooseBlock.OUTFIT) == GooseBlock.seasonalOutfit(java.time.LocalDate.now()),
                "a seasonal goose wears this month's outfit");

        use(helper, MID, p, ItemStack.EMPTY); // honk: nothing changes
        helper.assertTrue(helper.getBlockState(MID).equals(seasonal), "honking changes nothing");

        helper.getLevel().destroyBlock(helper.absolutePos(MID), true);
        helper.assertTrue(countDropped(helper, HoaViolation.SEASONAL_WARDROBE.get()) == 1, "breaking the goose drops what it wore");
        helper.succeed();
    }

    // --- flamingos ---------------------------------------------------------------

    @GameTest(template = "lawn", skyAccess = true)
    public static void flamingoPoseDyeAndFlock(GameTestHelper helper) {
        ServerPlayer p = player(helper);
        helper.setBlock(MID, HoaViolation.FLAMINGO.get());
        use(helper, MID, p, ItemStack.EMPTY);
        helper.assertTrue(helper.getBlockState(MID).getValue(FlamingoBlock.POSE) == FlamingoBlock.Pose.DOWN, "empty hand switches the pose");
        use(helper, MID, p, new ItemStack(Items.LIME_DYE));
        helper.assertTrue(helper.getBlockState(MID).getValue(FlamingoBlock.COLOR) == DyeColor.LIME, "dye recolours it");
        helper.assertTrue(helper.getBlockState(MID).getValue(FlamingoBlock.POSE) == FlamingoBlock.Pose.DOWN, "dyeing keeps the pose");

        // the flock: one where you click, two beside it
        BlockPos floor = new BlockPos(6, 1, 6);
        ItemStack flock = new ItemStack(HoaViolation.FLAMINGO_FLOCK.get());
        p.setItemInHand(InteractionHand.MAIN_HAND, flock);
        BlockPos abs = helper.absolutePos(floor);
        flock.useOn(new net.minecraft.world.item.context.UseOnContext(p, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(abs).add(0, 0.5, 0), Direction.UP, abs, false)));
        int found = 0;
        for (BlockPos rel : BlockPos.betweenClosed(new BlockPos(5, 2, 5), new BlockPos(7, 2, 7))) {
            if (helper.getBlockState(rel).getBlock() instanceof FlamingoBlock) {
                found++;
            }
        }
        helper.assertTrue(found == 3, "a flock is three flamingos, found " + found);
        helper.succeed();
    }

    // --- planters ----------------------------------------------------------------

    @GameTest(template = "lawn", skyAccess = true)
    public static void plantersHoldPlantsAndTiresStack(GameTestHelper helper) {
        ServerPlayer p = player(helper);
        BlockPos toilet = new BlockPos(2, 2, 4);
        helper.setBlock(toilet, HoaViolation.TOILET_PLANTER.get());
        use(helper, toilet, p, new ItemStack(Items.STONE));
        PlanterBlockEntity bowl = helper.getBlockEntity(toilet);
        helper.assertTrue(bowl.getPlant().isEmpty(), "stone is not a plant");
        use(helper, toilet, p, new ItemStack(Items.POPPY, 2));
        helper.assertTrue(bowl.getPlant().is(Items.POPPY), "a poppy goes in the bowl");
        helper.assertTrue(p.getMainHandItem().getCount() == 1, "planting uses one");
        use(helper, toilet, p, ItemStack.EMPTY); // flush; the poppy stays
        helper.assertTrue(bowl.getPlant().is(Items.POPPY), "flushing leaves the plant");

        helper.setBlock(MID, HoaViolation.TIRE_PLANTER.get());
        Item tire = HoaViolation.TIRE_PLANTER.get().asItem();
        use(helper, MID, p, new ItemStack(tire, 4));
        use(helper, MID, p, p.getMainHandItem());
        use(helper, MID, p, p.getMainHandItem());
        helper.assertTrue(helper.getBlockState(MID).getValue(TireBlock.TIRES) == 3, "tires stack to three and no higher");
        helper.assertTrue(p.getMainHandItem().getCount() == 2, "two tires were used, two are left");
        PlanterBlockEntity stack = helper.getBlockEntity(MID);
        use(helper, MID, p, new ItemStack(Items.PINK_DYE));
        helper.assertTrue(stack.getPaint(2) == DyeColor.PINK.getId() + 1 && stack.getPaint(0) == 0, "dye paints the top tire only");
        use(helper, MID, p, new ItemStack(Items.FERN));
        helper.assertTrue(stack.getPlant().is(Items.FERN), "a fern goes in the top tire");

        helper.getLevel().destroyBlock(helper.absolutePos(MID), true);
        helper.assertTrue(countDropped(helper, tire) == 3, "all three tires drop, got " + countDropped(helper, tire));
        helper.assertTrue(countDropped(helper, Items.FERN) == 1, "the fern drops");
        helper.succeed();
    }

    // --- furniture ---------------------------------------------------------------

    @GameTest(template = "lawn", skyAccess = true)
    public static void couchIsTwoHalvesAndSeats(GameTestHelper helper) {
        ServerPlayer p = player(helper);
        BlockState left = HoaViolation.LAWN_COUCH.get().defaultBlockState();   // facing south, so its other half is to the east
        helper.setBlock(MID, left);
        HoaViolation.LAWN_COUCH.get().setPlacedBy(helper.getLevel(), helper.absolutePos(MID), left, p, ItemStack.EMPTY);
        BlockPos east = MID.east();
        helper.assertTrue(helper.getBlockState(east).is(HoaViolation.LAWN_COUCH.get())
                && helper.getBlockState(east).getValue(CouchBlock.PART) == CouchBlock.Part.RIGHT, "the right half should appear to the east");

        helper.assertTrue(SeatEntity.sit(helper.getLevel(), helper.absolutePos(MID), p, 7.0 / 16.0), "you can sit on it");
        helper.assertTrue(p.isPassenger(), "the player is sitting");
        helper.assertFalse(SeatEntity.sit(helper.getLevel(), helper.absolutePos(MID), p, 7.0 / 16.0), "a taken seat is taken");
        Vec3 up = p.getVehicle().getDismountLocationForPassenger(p);
        helper.assertTrue(Math.abs(up.y - (helper.absolutePos(MID).getY() + 0.5)) < 1.0e-6,
                "getting up puts you on top of the seat (y+0.5), not inside it: " + up.y);
        p.stopRiding();

        helper.getLevel().destroyBlock(helper.absolutePos(east), true);
        helper.assertTrue(helper.getBlockState(MID).isAir(), "breaking one half removes the other");
        helper.runAfterDelay(2, () -> {
            helper.assertTrue(countDropped(helper, HoaViolation.LAWN_COUCH.get().asItem()) == 1, "exactly one couch drops");
            helper.succeed();
        });
    }

    @GameTest(template = "lawn", skyAccess = true)
    public static void lightsNeedSomethingBehindThem(GameTestHelper helper) {
        BlockPos fence = MID;
        BlockPos lights = MID.south();
        helper.setBlock(fence, Blocks.OAK_FENCE);
        BlockState state = HoaViolation.STRING_LIGHTS.get().defaultBlockState().setValue(StringLightsBlock.FACING, Direction.SOUTH);
        helper.assertTrue(state.canSurvive(helper.getLevel(), helper.absolutePos(lights)), "lights hang on a fence");
        helper.assertFalse(state.canSurvive(helper.getLevel(), helper.absolutePos(MID.north(2))), "lights don't hang on air");
        helper.setBlock(lights, state);
        helper.setBlock(fence, Blocks.STONE);
        helper.assertTrue(helper.getBlockState(lights).is(HoaViolation.STRING_LIGHTS.get())
                && !helper.getBlockState(lights).getValue(StringLightsBlock.ON_FENCE), "on a full block they are not in fence mode");
        helper.setBlock(fence, Blocks.OAK_FENCE);
        helper.assertTrue(helper.getBlockState(lights).getValue(StringLightsBlock.ON_FENCE), "on a fence they sit back against the rails");
        helper.setBlock(fence, Blocks.AIR);
        helper.assertTrue(helper.getBlockState(lights).isAir(), "with nothing behind them they come down");
        helper.succeed();
    }

    // --- decorations that do things ---------------------------------------------

    @GameTest(template = "lawn", skyAccess = true)
    public static void inflatableFollowsTheClock(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        boolean wanted = InflatableBlock.shouldBeInflated(level);
        helper.setBlock(MID, HoaViolation.INFLATABLE_SNOWMAN.get().defaultBlockState().setValue(InflatableBlock.INFLATED, !wanted));
        BlockPos abs = helper.absolutePos(MID);
        level.getBlockState(abs).tick(level, abs, level.random);
        helper.assertTrue(level.getBlockState(abs).getValue(InflatableBlock.INFLATED) == wanted,
                "after a tick the inflatable should be " + (wanted ? "up" : "flat"));
        helper.succeed();
    }

    @GameTest(template = "lawn", skyAccess = true)
    public static void zapperZapsBugsOnly(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        helper.setBlock(MID, HoaViolation.BUG_ZAPPER.get());
        BlockPos abs = helper.absolutePos(MID);
        helper.assertFalse(ZapperBlock.zap(level, abs), "nothing to zap yet");
        var chicken = helper.spawnWithNoFreeWill(EntityType.CHICKEN, new Vec3(5.5, 2.0, 5.5));
        helper.assertFalse(ZapperBlock.zap(level, abs), "chickens are not bugs");
        Silverfish bug = helper.spawnWithNoFreeWill(EntityType.SILVERFISH, new Vec3(3.5, 2.0, 5.5));
        helper.assertTrue(ZapperBlock.zap(level, abs), "a silverfish in range gets zapped");
        helper.assertFalse(bug.isAlive(), "the silverfish should be dead");
        helper.assertTrue(chicken.isAlive(), "the chicken should be fine");
        chicken.discard();
        helper.succeed();
    }

    @GameTest(template = "lawn", skyAccess = true)
    public static void gnomeTurnsOnlyWhenUnwatched(GameTestHelper helper) {
        ServerPlayer p = player(helper);
        BlockPos abs = helper.absolutePos(MID);
        Vec3 west = helper.absoluteVec(new Vec3(1.5, 2.0, 4.5));
        // standing to the west, looking further west: back to the gnome
        p.teleportTo(helper.getLevel(), west.x, west.y, west.z, 90.0f, 0.0f);
        p.setYHeadRot(90.0f);
        helper.assertFalse(GnomeBlock.isWatching(p, abs), "a player facing away is not watching");
        int wanted = GnomeBlock.wantedRotation(abs, 0, List.of(p));
        int toward = DecorBlock.rotationToward(abs, p.getX(), p.getZ());
        helper.assertTrue(wanted == toward && wanted != 0, "unwatched, the gnome turns to the player (wanted " + wanted + ")");
        // now looking east, straight at it
        p.teleportTo(helper.getLevel(), west.x, west.y, west.z, -90.0f, 0.0f);
        p.setYHeadRot(-90.0f);
        helper.assertTrue(GnomeBlock.isWatching(p, abs), "a player facing it is watching");
        helper.assertTrue(GnomeBlock.wantedRotation(abs, 0, List.of(p)) == 0, "watched, the gnome stays put");
        helper.succeed();
    }

    @GameTest(template = "lawn", skyAccess = true)
    public static void owlIsFoundNearby(GameTestHelper helper) {
        helper.setBlock(MID, HoaViolation.PLASTIC_OWL.get());
        helper.runAfterDelay(5, () -> {
            helper.assertTrue(GameEvents.owlNear(helper.getLevel(), helper.absolutePos(new BlockPos(1, 2, 1))),
                    "an owl a few blocks away should be found");
            helper.succeed();
        });
    }

    // --- the HOA -----------------------------------------------------------------

    @GameTest(template = "lawn", skyAccess = true)
    public static void surveyCountsTackinessAndLawn(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos center = helper.absolutePos(MID);
        LotSurvey.Result empty = LotSurvey.survey(level, center, 3);
        helper.assertTrue(empty.tackiness() == 0 && empty.lawn() == 49 && empty.overgrown() == 0,
                "a bare 7x7 lawn: " + empty);

        helper.setBlock(new BlockPos(2, 2, 2), HoaViolation.TOILET_PLANTER.get());       // 4
        helper.setBlock(new BlockPos(4, 2, 2), HoaViolation.MINECART_ON_BLOCKS.get());   // 5
        helper.setBlock(new BlockPos(6, 2, 2), HoaViolation.PORCH_GOOSE.get());          // 2
        helper.setBlock(new BlockPos(2, 2, 6), HoaViolation.GNOME_FISHING.get());        // 1
        helper.setBlock(new BlockPos(4, 2, 6), HoaViolation.FLAMINGO.get());             // 1
        helper.setBlock(new BlockPos(6, 2, 6), HoaViolation.INFLATABLE_GHOST.get());     // 3
        LotSurvey.Result decorated = LotSurvey.survey(level, center, 3);
        helper.assertTrue(decorated.tackiness() == 16, "tackiness should be 16, was " + decorated.tackiness());
        helper.assertTrue(decorated.minecart() && decorated.plumbing() && decorated.flamingos() == 1, "flags: " + decorated);
        helper.assertFalse(decorated.lawnViolation(), "no tall grass yet");

        int planted = 0;
        for (int x = 1; x <= 7 && planted < 20; x++) {
            for (int z = 3; z <= 5 && planted < 20; z++) {
                DoublePlantBlock.placeAt(level, Blocks.TALL_GRASS.defaultBlockState(), helper.absolutePos(new BlockPos(x, 2, z)), Block.UPDATE_ALL);
                planted++;
            }
        }
        LotSurvey.Result shaggy = LotSurvey.survey(level, center, 3);
        helper.assertTrue(shaggy.overgrown() == 20, "20 patches of tall grass, counted " + shaggy.overgrown());
        helper.assertTrue(shaggy.lawnViolation(), "that is over a quarter of the lawn: " + shaggy.overgrownPercent() + "%");
        helper.succeed();
    }

    @GameTest(template = "lawn", skyAccess = true)
    public static void grassGrowsAndMowerCutsIt(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos center = helper.absolutePos(MID);
        BlockPos spot = helper.absolutePos(new BlockPos(5, 2, 5));
        helper.assertTrue(LotSurvey.growAt(level, center, spot.getX(), spot.getZ()), "bare turf should sprout");
        helper.assertTrue(level.getBlockState(spot).is(Blocks.SHORT_GRASS), "first stage is short grass");
        helper.assertTrue(LotSurvey.growAt(level, center, spot.getX(), spot.getZ()), "short grass should grow");
        BlockState tall = level.getBlockState(spot);
        helper.assertTrue(tall.is(Blocks.TALL_GRASS) && tall.getValue(DoublePlantBlock.HALF) == DoubleBlockHalf.LOWER, "second stage is tall grass");
        helper.assertFalse(LotSurvey.growAt(level, center, spot.getX(), spot.getZ()), "tall grass is as far as it goes");

        helper.setBlock(new BlockPos(4, 2, 5), Blocks.SHORT_GRASS);
        int[] cut = MowerItem.mow(level, helper.absolutePos(new BlockPos(4, 2, 4)));
        helper.assertTrue(cut[0] == 2 && cut[1] == 1, "the mower cuts both, one of them tall: " + cut[0] + "/" + cut[1]);
        helper.assertTrue(level.getBlockState(spot).isAir() && level.getBlockState(spot.above()).isAir(), "both halves of the tall grass are gone");
        helper.succeed();
    }

    @GameTest(template = "lawn", skyAccess = true)
    public static void noticeGoesInTheBoxOrOnTheDoor(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer p = player(helper);
        BlockPos box = new BlockPos(4, 2, 2);
        helper.setBlock(box, HoaViolation.MAILBOX.get());
        MailboxBlockEntity mailbox = helper.getBlockEntity(box);
        mailbox.setOwner(p);
        CompoundTag notice = new LotSurvey.Result(23, 40, 12, 0, true, false, false).toNotice("Tester", 141);

        // no door on the lot: it waits in the box and the flag goes up
        mailbox.deliver(level, notice);
        helper.assertTrue(mailbox.pendingCount() == 1, "with no door the notice waits in the mailbox");
        helper.assertTrue(helper.getBlockState(box).getValue(MailboxBlock.FLAG), "the flag should be up");
        use(helper, box, p, ItemStack.EMPTY);
        helper.assertTrue(mailbox.pendingCount() == 0 && !helper.getBlockState(box).getValue(MailboxBlock.FLAG), "checking the box empties it");
        helper.assertTrue(p.getInventory().countItem(HoaViolation.VIOLATION_NOTICE.get()) == 1, "the player gets the notice");

        // a door placed by someone standing to its south (so the outside is the south side)
        BlockPos door = new BlockPos(4, 2, 6);
        BlockState lower = Blocks.OAK_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.NORTH);
        helper.setBlock(door, lower.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
        helper.setBlock(door.above(), lower.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        mailbox.deliver(level, notice);
        BlockPos nailed = door.above().south();
        BlockState paper = helper.getBlockState(nailed);
        helper.assertTrue(paper.is(HoaViolation.NOTICE_BLOCK.get()) && paper.getValue(NoticeBlock.FACING) == Direction.SOUTH,
                "the notice should be nailed up outside the door, found " + paper);
        helper.assertTrue(mailbox.pendingCount() == 0, "a nailed notice is not also put in the box");

        p.getInventory().clearContent();
        use(helper, nailed, p, ItemStack.EMPTY);
        helper.assertTrue(helper.getBlockState(nailed).isAir(), "taking the notice takes it down");
        ItemStack taken = p.getInventory().getItem(0);
        helper.assertTrue(taken.is(HoaViolation.VIOLATION_NOTICE.get()), "the player holds the notice");
        CompoundTag read = NoticeItem.dataOf(taken);
        helper.assertTrue(read.getInt("tackiness") == 23 && read.getBoolean("minecart") && "Tester".equals(read.getString("owner")),
                "the notice keeps what it said: " + read);

        // nail another one up, then take the door away: the notice falls off rather than floating
        mailbox.deliver(level, notice);
        helper.assertTrue(helper.getBlockState(nailed).is(HoaViolation.NOTICE_BLOCK.get()), "a second notice is nailed up");
        helper.setBlock(door.above(), Blocks.AIR);
        helper.setBlock(door, Blocks.AIR);
        helper.assertTrue(helper.getBlockState(nailed).isAir(), "with the door gone the notice comes down");
        helper.assertTrue(countDropped(helper, HoaViolation.VIOLATION_NOTICE.get()) == 1, "and lands on the ground as an item");

        // two notices waiting in the box when the mailbox is broken: they fall out too
        mailbox.deliver(level, notice);
        mailbox.deliver(level, notice);
        helper.assertTrue(mailbox.pendingCount() == 2, "two notices waiting");
        level.destroyBlock(helper.absolutePos(box), true);
        helper.assertTrue(countDropped(helper, HoaViolation.VIOLATION_NOTICE.get()) == 3, "both waiting notices fall out of the mailbox");
        helper.succeed();
    }

    @GameTest(template = "lawn", skyAccess = true, timeoutTicks = 1000)
    public static void dawnInspectionEndsInANotice(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer p = player(helper);
        BlockPos box = new BlockPos(4, 2, 4);
        helper.setBlock(box, HoaViolation.MAILBOX.get());
        MailboxBlockEntity mailbox = helper.getBlockEntity(box);
        mailbox.setOwner(p);
        // 5 + 5 + 4 + 3 + 3 = 20 points within a few blocks: at the limit
        helper.setBlock(new BlockPos(2, 2, 2), HoaViolation.MINECART_ON_BLOCKS.get());
        helper.setBlock(new BlockPos(6, 2, 2), HoaViolation.MINECART_ON_BLOCKS.get());
        helper.setBlock(new BlockPos(2, 2, 6), HoaViolation.TOILET_PLANTER.get());
        helper.setBlock(new BlockPos(6, 2, 6), HoaViolation.INFLATABLE_TURKEY.get());
        helper.setBlock(new BlockPos(4, 2, 6), HoaViolation.INFLATABLE_SNOWMAN.get());
        LotSurvey.Result result = mailbox.inspect(level);
        helper.assertTrue(result.tackiness() >= 20 && result.tackyViolation(), "the lot should be over the limit: " + result);
        // out here the inspector may have nowhere to appear, in which case the notice is simply delivered
        helper.succeedWhen(() -> helper.assertTrue(mailbox.pendingCount() == 1 && helper.getBlockState(box).getValue(MailboxBlock.FLAG),
                "waiting for the notice to be delivered"));
    }

    @GameTest(template = "lawn", skyAccess = true, timeoutTicks = 600)
    public static void inspectorWalksUpAndLeavesTheNotice(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer p = player(helper);
        BlockPos box = new BlockPos(6, 2, 6);
        helper.setBlock(box, HoaViolation.MAILBOX.get());
        MailboxBlockEntity mailbox = helper.getBlockEntity(box);
        mailbox.setOwner(p);
        CompoundTag notice = new LotSurvey.Result(31, 40, 0, 0, false, true, false).toNotice("Tester", 7);
        InspectorEntity inspector = InspectorEntity.spawnAt(level, helper.absolutePos(box), helper.absolutePos(box),
                helper.absolutePos(new BlockPos(1, 2, 2)), notice);
        helper.assertTrue(inspector != null && inspector.isInvulnerable(), "an inspector should appear");
        helper.assertFalse(inspector.hurt(level.damageSources().generic(), 50.0f), "the inspector can't be hurt");
        helper.assertTrue(inspector.getMainHandItem().is(HoaViolation.CLIPBOARD.get()), "she carries her clipboard");
        // she walks across the lawn, writes it up, leaves the notice and goes
        helper.succeedWhen(() -> {
            helper.assertTrue(mailbox.pendingCount() == 1, "waiting for the inspector to deliver");
            helper.assertTrue(inspector.isRemoved(), "waiting for the inspector to leave");
        });
    }

    // --- added in the review ---------------------------------------------------------

    @GameTest(template = "lawn", skyAccess = true)
    public static void gooseWearsLeatherCapsAndBanners(GameTestHelper helper) {
        ServerPlayer p = player(helper);
        helper.setBlock(MID, HoaViolation.PORCH_GOOSE.get());

        ItemStack cap = new ItemStack(Items.LEATHER_HELMET);
        cap.set(DataComponents.DYED_COLOR, new DyedItemColor(0x3366CC, true));
        use(helper, MID, p, cap);
        helper.assertTrue(helper.getBlockState(MID).getValue(GooseBlock.OUTFIT) == GooseBlock.Outfit.LEATHER_CAP, "a leather helmet is a cap");
        GooseBlockEntity goose = helper.getBlockEntity(MID);
        helper.assertTrue((goose.capColor() & 0xFFFFFF) == 0x3366CC, "the cap is drawn in its dye colour");

        ItemStack banner = new ItemStack(Items.RED_BANNER);
        var patterns = helper.getLevel().registryAccess().registryOrThrow(Registries.BANNER_PATTERN);
        banner.set(DataComponents.BANNER_PATTERNS, new BannerPatternLayers.Builder()
                .add(patterns.getHolderOrThrow(BannerPatterns.STRIPE_CENTER), DyeColor.WHITE).build());
        use(helper, MID, p, banner);
        helper.assertTrue(helper.getBlockState(MID).getValue(GooseBlock.OUTFIT) == GooseBlock.Outfit.BANNER_CAPE, "a banner is a cape");
        ItemEntity oldCap = firstDropped(helper, Items.LEATHER_HELMET);
        helper.assertTrue(oldCap != null && (DyedItemColor.getOrDefault(oldCap.getItem(), 0) & 0xFFFFFF) == 0x3366CC,
                "the cap comes back off still dyed");

        // the same crafted outfit twice: the second is refused, not eaten
        use(helper, MID, p, new ItemStack(HoaViolation.OUTFIT_SANTA_SUIT.get(), 2));
        use(helper, MID, p, p.getMainHandItem());
        helper.assertTrue(p.getMainHandItem().getCount() == 1, "dressing in what it already wears does nothing");

        ItemEntity cape = firstDropped(helper, Items.RED_BANNER);
        helper.assertTrue(cape != null && cape.getItem().getOrDefault(DataComponents.BANNER_PATTERNS, BannerPatternLayers.EMPTY)
                .layers().size() == 1, "the banner comes back with its pattern");
        helper.succeed();
    }

    @GameTest(template = "lawn", skyAccess = true)
    public static void ghostWobblesOnlyInTheRain(GameTestHelper helper) {
        var random = net.minecraft.util.RandomSource.create(7L);
        helper.assertTrue(GhostBlock.nextWobble(0, false, random) == 0, "no rain, no wobble");
        helper.assertTrue(GhostBlock.nextWobble(2, false, random) == 0, "rain stops: it stands up straight");
        int lean = GhostBlock.nextWobble(0, true, random);
        helper.assertTrue(lean == 1 || lean == 2, "in the rain an upright ghost leans");
        helper.assertTrue(GhostBlock.nextWobble(lean, true, random) == 0, "then rights itself before leaning again");
        helper.assertTrue(helper.getLevel().getBlockState(helper.absolutePos(MID)).isAir()
                && HoaViolation.INFLATABLE_GHOST.get().defaultBlockState().hasProperty(GhostBlock.WOBBLE), "the ghost block has a wobble");
        helper.succeed();
    }

    @GameTest(template = "lawn", skyAccess = true)
    public static void owlCalmsAPhantomAlreadyDiving(GameTestHelper helper) {
        ServerPlayer p = player(helper);
        Phantom phantom = helper.spawnWithNoFreeWill(EntityType.PHANTOM, new Vec3(4.5, 6.0, 4.5));
        phantom.setTarget(p);
        helper.assertTrue(phantom.getTarget() == p, "with no owl about, the phantom goes for the player");
        helper.setBlock(MID, HoaViolation.PLASTIC_OWL.get());
        helper.assertTrue(GameEvents.calmPhantom(phantom), "once an owl is near, the phantom gives up");
        helper.assertTrue(phantom.getTarget() == null, "and has no target");
        phantom.setTarget(p);
        helper.assertTrue(phantom.getTarget() == null, "nor can it pick the player again while the owl is there");
        phantom.discard();
        helper.succeed();
    }

    @GameTest(template = "lawn", skyAccess = true)
    public static void grassSweepVisitsEveryColumnOnce(GameTestHelper helper) {
        for (int radius : new int[] {3, 16, 32}) {
            int side = radius * 2 + 1;
            boolean[] seen = new boolean[side * side];
            for (int i = 0; i < side * side; i++) {
                int[] c = MailboxBlockEntity.sweepColumn(i, radius, -987654321L);
                helper.assertTrue(Math.abs(c[0]) <= radius && Math.abs(c[1]) <= radius, "column out of the lot");
                int k = (c[1] + radius) * side + (c[0] + radius);
                helper.assertFalse(seen[k], "radius " + radius + ": column visited twice in one sweep");
                seen[k] = true;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "lawn", skyAccess = true)
    public static void mowingAnOvergrownLotEarnsLawnEnforcement(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer p = player(helper);
        BlockPos box = MID;
        helper.setBlock(box, HoaViolation.MAILBOX.get());
        MailboxBlockEntity mailbox = helper.getBlockEntity(box);
        mailbox.setOwner(p);
        // a 7x7 lot (radius 3): 48 columns of lawn around the mailbox; 20 of them tall grass is over a quarter
        java.util.List<BlockPos> tall = new java.util.ArrayList<>();
        for (int z = 1; z <= 3 && tall.size() < 20; z++) {
            for (int x = 1; x <= 7 && tall.size() < 20; x++) {
                BlockPos at = new BlockPos(x, 2, z);
                DoublePlantBlock.placeAt(level, Blocks.TALL_GRASS.defaultBlockState(), helper.absolutePos(at), Block.UPDATE_ALL);
                tall.add(at);
            }
        }
        helper.assertTrue(LotSurvey.lawn(level, helper.absolutePos(box), 3).violation(), "the lot starts overgrown");
        helper.assertFalse(mailbox.onMowed(level, p, 3), "mowing an overgrown lot earns nothing until it's tidy");
        for (BlockPos at : tall) {
            level.destroyBlock(helper.absolutePos(at), false);
        }
        helper.assertTrue(mailbox.onMowed(level, p, 3), "getting it back under the limit earns Lawn Enforcement");
        helper.assertTrue(hasAdvancement(p, "lawn_enforcement"), "the advancement is granted");
        helper.succeed();
    }

    @GameTest(template = "lawn", skyAccess = true)
    public static void tenFlamingosOnALotIsAFlock(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer p = player(helper);
        helper.setBlock(MID, HoaViolation.MAILBOX.get());
        int placed = 0;
        for (int z = 1; z <= 7 && placed < 10; z += 2) {
            for (int x = 1; x <= 7 && placed < 10; x += 2) {
                BlockPos at = new BlockPos(x, 2, z);
                if (!at.equals(MID)) {
                    helper.setBlock(at, HoaViolation.FLAMINGO.get());
                    placed++;
                }
            }
        }
        helper.assertTrue(Lots.covering(level, helper.absolutePos(new BlockPos(1, 2, 1))).size() >= 1, "the mailbox's lot is found");
        helper.assertTrue(Lots.checkFlock(level, helper.absolutePos(new BlockPos(1, 2, 1)), p), "ten flamingos on the lot");
        helper.assertTrue(hasAdvancement(p, "flock_together"), "Flock Together is granted to whoever set the tenth down");
        helper.succeed();
    }

    @GameTest(template = "lawn", skyAccess = true)
    public static void seatGoesAwayWithItsChair(GameTestHelper helper) {
        ServerPlayer p = player(helper);
        helper.setBlock(MID, HoaViolation.RECLINER.get());
        helper.assertTrue(SeatEntity.sit(helper.getLevel(), helper.absolutePos(MID), p, 7.0 / 16.0), "sit in the recliner");
        helper.setBlock(MID, Blocks.AIR);
        helper.runAfterDelay(3, () -> {
            helper.assertFalse(p.isPassenger(), "with the recliner gone you are standing again");
            helper.succeed();
        });
    }

    // --- data files ---------------------------------------------------------------

    @GameTest(template = "lawn", skyAccess = true)
    public static void dataFilesLoad(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        for (String id : List.of("porch_goose", "flamingo", "flamingo_flock", "gnome_fishing", "gnome_wheelbarrow", "gnome_napping",
                "gnome_lantern", "toilet_planter", "tire_planter", "minecart_on_blocks", "recliner", "lawn_couch", "cutout_gardener",
                "cutout_cow", "sign_beware_of_dog", "sign_live_laugh_mine", "sign_creeper_crossing", "string_lights",
                "inflatable_snowman", "inflatable_turkey", "inflatable_ghost", "plastic_owl", "bug_zapper", "whirligig", "wind_chimes",
                "gazing_ball", "plastic_deer", "mailbox", "push_mower", "outfit_rain_slicker", "outfit_santa_suit", "outfit_witch",
                "outfit_bunny", "outfit_pilgrim", "outfit_superhero", "outfit_graduate", "outfit_beach_day", "seasonal_wardrobe")) {
            helper.assertTrue(server.getRecipeManager().byKey(HoaViolation.id(id)).isPresent(), "missing recipe: " + id);
        }
        for (String id : List.of("root", "curb_appeal", "flock_together", "best_dressed", "lawn_enforcement", "three_strikes", "recipes/all")) {
            helper.assertTrue(server.getAdvancements().get(HoaViolation.id(id)) != null, "missing advancement: " + id);
        }
        for (String id : List.of("porch_goose", "flamingo", "lawn_couch", "tire_planter", "mailbox", "string_lights", "whirligig")) {
            LootTable table = server.reloadableRegistries().getLootTable(
                    ResourceKey.create(Registries.LOOT_TABLE, HoaViolation.id("blocks/" + id)));
            helper.assertTrue(table != LootTable.EMPTY, "missing loot table: " + id);
        }
        helper.succeed();
    }

    /**
     * Lays every one of the mod's recipes out on a crafting grid and asks the game what it makes.
     * It must be that recipe and no other, so nothing here can collide with a vanilla recipe (or with each other).
     */
    @GameTest(template = "lawn", skyAccess = true)
    public static void recipesDoNotCollide(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        var manager = level.getServer().getRecipeManager();
        int checked = 0;
        for (net.minecraft.world.item.crafting.RecipeHolder<?> holder : manager.getRecipes()) {
            if (!holder.id().getNamespace().equals(HoaViolation.MODID)
                    || !(holder.value() instanceof net.minecraft.world.item.crafting.CraftingRecipe recipe)) {
                continue;
            }
            int width = 3;
            int height = 3;
            if (recipe instanceof net.minecraft.world.item.crafting.ShapedRecipe shaped) {
                width = shaped.getWidth();
                height = shaped.getHeight();
            }
            java.util.List<ItemStack> grid = new java.util.ArrayList<>(java.util.Collections.nCopies(width * height, ItemStack.EMPTY));
            var ingredients = recipe.getIngredients();
            for (int i = 0; i < ingredients.size() && i < grid.size(); i++) {
                if (!ingredients.get(i).isEmpty()) {
                    grid.set(i, ingredients.get(i).getItems()[0].copy());
                }
            }
            var input = net.minecraft.world.item.crafting.CraftingInput.of(width, height, grid);
            var matches = manager.getRecipesFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING, input, level);
            helper.assertTrue(matches.size() == 1 && matches.get(0).id().equals(holder.id()),
                    holder.id() + " should be the only recipe for its ingredients, but the game found "
                            + matches.stream().map(m -> m.id().toString()).toList());
            checked++;
        }
        helper.assertTrue(checked == 38, "expected to check 38 recipes, checked " + checked);
        helper.succeed();
    }

    @GameTest(template = "lawn", skyAccess = true)
    public static void gnomesTurnUpInVillageChests(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        LootTable table = level.getServer().reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE,
                net.minecraft.resources.ResourceLocation.withDefaultNamespace("chests/village/village_plains_house")));
        var params = new net.minecraft.world.level.storage.loot.LootParams.Builder(level)
                .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN,
                        Vec3.atCenterOf(helper.absolutePos(MID)))
                .create(net.minecraft.world.level.storage.loot.parameters.LootContextParamSets.CHEST);
        int gnomes = 0;
        int chests = 400;
        for (int i = 0; i < chests; i++) {
            for (ItemStack stack : table.getRandomItems(params)) {
                if (stack.getItem() instanceof net.minecraft.world.item.BlockItem item && item.getBlock() instanceof GnomeBlock) {
                    gnomes++;
                }
            }
        }
        helper.assertTrue(gnomes > 20 && gnomes < 200, "about one village chest in five should hold a gnome; got "
                + gnomes + " in " + chests);
        helper.succeed();
    }

    // --- added with the mower pose -------------------------------------------------------

    @GameTest(template = "lawn", skyAccess = true)
    public static void decorationsSquareUpUnlessSneaking(GameTestHelper helper) {
        // yaw 0 looks south, so a decoration placed then faces north (rotation 8)
        int[][] squared = {{0, 8}, {30, 8}, {50, 12}, {90, 12}, {-90, 4}, {180, 0}, {-170, 0}, {-135, 4}};
        for (int[] c : squared) {
            int got = DecorBlock.placedRotation(c[0], false);
            helper.assertTrue(got == c[1], "yaw " + c[0] + " should square up to " + c[1] + ", got " + got);
        }
        helper.assertTrue(DecorBlock.placedRotation(30, true) == 9, "sneaking keeps the in-between angle");
        // and through real placement
        ServerPlayer p = player(helper);
        p.setYRot(30.0f);
        ItemStack flamingo = new ItemStack(HoaViolation.FLAMINGO.get());
        BlockPlaceContext context = new BlockPlaceContext(p, InteractionHand.MAIN_HAND, flamingo, hit(helper, new BlockPos(4, 1, 4)));
        BlockState state = HoaViolation.FLAMINGO.get().getStateForPlacement(context);
        helper.assertTrue(state != null && state.getValue(DecorBlock.ROTATION) == 8, "placed standing up: squared to the grid");
        p.setShiftKeyDown(true);
        state = HoaViolation.FLAMINGO.get().getStateForPlacement(
                new BlockPlaceContext(p, InteractionHand.MAIN_HAND, flamingo, hit(helper, new BlockPos(4, 1, 4))));
        helper.assertTrue(state != null && state.getValue(DecorBlock.ROTATION) == 9, "placed sneaking: at an angle");
        helper.succeed();
    }

    @GameTest(template = "lawn", skyAccess = true)
    public static void mowerCutsWhereTheReelIs(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer p = player(helper);       // standing at (1.5, 2, 1.5)
        p.setYRot(0.0f);                       // facing south, +z
        ItemStack mower = new ItemStack(HoaViolation.PUSH_MOWER.get());
        p.setItemInHand(InteractionHand.MAIN_HAND, mower);
        BlockPos ahead = new BlockPos(1, 2, 3);
        BlockPos behind = new BlockPos(1, 2, 0);
        helper.setBlock(ahead, Blocks.SHORT_GRASS);
        helper.setBlock(behind, Blocks.SHORT_GRASS);
        p.tickCount = 0;
        mower.getItem().inventoryTick(mower, level, p, p.getInventory().selected, true);
        helper.assertTrue(helper.getBlockState(ahead).isAir(), "the grass ahead, under the reel, is cut");
        helper.assertTrue(helper.getBlockState(behind).is(Blocks.SHORT_GRASS), "the grass behind the player is not");
        helper.assertTrue(mower.getDamageValue() == 1, "cutting wears the mower");
        helper.succeed();
    }

    @GameTest(template = "lawn", skyAccess = true, timeoutTicks = 1000)
    public static void inspectCommandInspectsTheLotYouAreOn(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer p = player(helper);
        BlockPos box = new BlockPos(4, 2, 4);
        helper.setBlock(box, HoaViolation.MAILBOX.get());
        MailboxBlockEntity mailbox = helper.getBlockEntity(box);
        mailbox.setOwner(p);
        helper.setBlock(new BlockPos(2, 2, 2), HoaViolation.MINECART_ON_BLOCKS.get());
        helper.setBlock(new BlockPos(6, 2, 2), HoaViolation.MINECART_ON_BLOCKS.get());
        helper.setBlock(new BlockPos(2, 2, 6), HoaViolation.TOILET_PLANTER.get());
        helper.setBlock(new BlockPos(6, 2, 6), HoaViolation.INFLATABLE_TURKEY.get());
        helper.setBlock(new BlockPos(4, 2, 6), HoaViolation.INFLATABLE_SNOWMAN.get());
        var commands = level.getServer().getCommands().getDispatcher();
        var source = level.getServer().createCommandSourceStack().withLevel(level).withSuppressedOutput();
        // a small lot, so the command can't reach the lots of the tests next door
        int radius = Config.LOT_RADIUS.get();
        Config.LOT_RADIUS.set(3);
        try {
            int far = commands.execute("hoa inspect", source.withPosition(helper.absoluteVec(new Vec3(4.5, 60.0, 4.5))));
            helper.assertTrue(far == 0, "high above the lot is nobody's lot");
            int here = commands.execute("hoa inspect", source.withPosition(helper.absoluteVec(new Vec3(3.5, 2.0, 3.5))));
            helper.assertTrue(here == 1, "standing on the lot inspects it: " + here);
        } catch (com.mojang.brigadier.exceptions.CommandSyntaxException e) {
            throw new net.minecraft.gametest.framework.GameTestAssertException("the command failed: " + e.getMessage());
        } finally {
            Config.LOT_RADIUS.set(radius);
        }
        helper.succeedWhen(() -> helper.assertTrue(mailbox.pendingCount() == 1 && helper.getBlockState(box).getValue(MailboxBlock.FLAG),
                "waiting for the notice the command brought"));
    }
}
