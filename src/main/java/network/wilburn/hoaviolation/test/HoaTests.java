package network.wilburn.hoaviolation.test;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Silverfish;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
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
import network.wilburn.hoaviolation.HoaViolation;
import network.wilburn.hoaviolation.block.CouchBlock;
import network.wilburn.hoaviolation.block.DecorBlock;
import network.wilburn.hoaviolation.block.FlamingoBlock;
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
}
