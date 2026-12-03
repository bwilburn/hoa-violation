package network.wilburn.hoaviolation;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Supplier;

import com.mojang.logging.LogUtils;
import org.slf4j.Logger;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import network.wilburn.hoaviolation.block.ChimesBlock;
import network.wilburn.hoaviolation.block.CouchBlock;
import network.wilburn.hoaviolation.block.DecorBlock;
import network.wilburn.hoaviolation.block.DeerBlock;
import network.wilburn.hoaviolation.block.FlamingoBlock;
import network.wilburn.hoaviolation.block.GhostBlock;
import network.wilburn.hoaviolation.block.GooseBlockEntity;
import network.wilburn.hoaviolation.block.GnomeBlock;
import network.wilburn.hoaviolation.block.GooseBlock;
import network.wilburn.hoaviolation.block.InflatableBlock;
import network.wilburn.hoaviolation.block.MailboxBlock;
import network.wilburn.hoaviolation.block.MailboxBlockEntity;
import network.wilburn.hoaviolation.block.NoticeBlock;
import network.wilburn.hoaviolation.block.NoticeBlockEntity;
import network.wilburn.hoaviolation.block.PlanterBlockEntity;
import network.wilburn.hoaviolation.block.ReclinerBlock;
import network.wilburn.hoaviolation.block.StringLightsBlock;
import network.wilburn.hoaviolation.block.TireBlock;
import network.wilburn.hoaviolation.block.ToiletBlock;
import network.wilburn.hoaviolation.block.WhirligigBlock;
import network.wilburn.hoaviolation.block.ZapperBlock;
import network.wilburn.hoaviolation.entity.InspectorEntity;
import network.wilburn.hoaviolation.entity.SeatEntity;
import network.wilburn.hoaviolation.item.FlockItem;
import network.wilburn.hoaviolation.item.MowerItem;
import network.wilburn.hoaviolation.item.WardrobeItem;
import network.wilburn.hoaviolation.item.NoticeItem;
import network.wilburn.hoaviolation.item.OutfitItem;
import network.wilburn.hoaviolation.net.HoaNetwork;
import network.wilburn.hoaviolation.test.HoaTests;

@Mod(HoaViolation.MODID)
public class HoaViolation {
    public static final String MODID = "hoaviolation";
    public static final Logger LOGGER = LogUtils.getLogger();

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MODID, path);
    }

    /** Set by the client half of the mod; the server never opens screens. */
    public static Consumer<ItemStack> openNotice = stack -> {};

    // --- registers -------------------------------------------------------
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, MODID);
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(Registries.ENTITY_TYPE, MODID);
    public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, MODID);
    public static final DeferredRegister<PoiType> POIS = DeferredRegister.create(Registries.POINT_OF_INTEREST_TYPE, MODID);
    public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);

    /** Everything shown in the creative tab, in order. */
    private static final List<Supplier<? extends ItemLike>> TAB_ITEMS = new ArrayList<>();

    private static BlockBehaviour.Properties props(SoundType sound) {
        return BlockBehaviour.Properties.of().strength(0.6f).sound(sound).noOcclusion().pushReaction(PushReaction.DESTROY);
    }

    private static <T extends Block> DeferredBlock<T> block(String id, Supplier<T> supplier) {
        DeferredBlock<T> block = BLOCKS.register(id, supplier);
        DeferredItem<BlockItem> item = ITEMS.register(id, () -> new BlockItem(block.get(), new Item.Properties()));
        TAB_ITEMS.add(item);
        return block;
    }

    private static DeferredBlock<DecorBlock> decor(String id, SoundType sound) {
        int[] d = Gen.dim(id);
        return block(id, () -> new DecorBlock(props(sound), d[0], d[1]));
    }

    private static <T extends Item> DeferredItem<T> item(String id, Supplier<T> supplier) {
        DeferredItem<T> item = ITEMS.register(id, supplier);
        TAB_ITEMS.add(item);
        return item;
    }

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String id) {
        return SOUNDS.register(id, () -> SoundEvent.createVariableRangeEvent(id(id)));
    }

    // --- sounds ----------------------------------------------------------
    public static final DeferredHolder<SoundEvent, SoundEvent> GOOSE_HONK = sound("goose_honk");
    public static final DeferredHolder<SoundEvent, SoundEvent> TOILET_FLUSH = sound("toilet_flush");
    public static final DeferredHolder<SoundEvent, SoundEvent> BLOWER_LOOP = sound("blower_loop");
    public static final DeferredHolder<SoundEvent, SoundEvent> INFLATE = sound("inflate");
    public static final DeferredHolder<SoundEvent, SoundEvent> DEFLATE = sound("deflate");
    public static final DeferredHolder<SoundEvent, SoundEvent> ZAPPER_LOOP = sound("zapper_loop");
    public static final DeferredHolder<SoundEvent, SoundEvent> ZAP = sound("zap");
    public static final DeferredHolder<SoundEvent, SoundEvent> CHIME = sound("chime");
    public static final DeferredHolder<SoundEvent, SoundEvent> WHIRLIGIG_LOOP = sound("whirligig_loop");
    public static final DeferredHolder<SoundEvent, SoundEvent> LIGHTS_LOOP = sound("lights_loop");
    public static final DeferredHolder<SoundEvent, SoundEvent> GNOME_SCRAPE = sound("gnome_scrape");
    public static final DeferredHolder<SoundEvent, SoundEvent> MOWER = sound("mower");
    public static final DeferredHolder<SoundEvent, SoundEvent> INSPECTOR_SIGH = sound("inspector_sigh");
    public static final DeferredHolder<SoundEvent, SoundEvent> PEN_SCRATCH = sound("pen_scratch");
    public static final DeferredHolder<SoundEvent, SoundEvent> HAMMER_TAP = sound("hammer_tap");
    public static final DeferredHolder<SoundEvent, SoundEvent> RECLINER_CREAK = sound("recliner_creak");
    public static final DeferredHolder<SoundEvent, SoundEvent> SPRING_BOING = sound("spring_boing");

    // --- blocks (each with its item) -------------------------------------
    public static final DeferredBlock<GooseBlock> PORCH_GOOSE = block("porch_goose",
            () -> new GooseBlock(props(SoundType.STONE).randomTicks(), Gen.dim("porch_goose")[0], Gen.dim("porch_goose")[1]));
    public static final DeferredBlock<FlamingoBlock> FLAMINGO = block("flamingo",
            () -> new FlamingoBlock(props(SoundType.BAMBOO), 4, 16));
    public static final DeferredBlock<GnomeBlock> GNOME_FISHING = block("gnome_fishing",
            () -> new GnomeBlock(props(SoundType.STONE), 6, 16));
    public static final DeferredBlock<GnomeBlock> GNOME_WHEELBARROW = block("gnome_wheelbarrow",
            () -> new GnomeBlock(props(SoundType.STONE), 7, 16));
    public static final DeferredBlock<GnomeBlock> GNOME_NAPPING = block("gnome_napping",
            () -> new GnomeBlock(props(SoundType.STONE), 6, 14));
    public static final DeferredBlock<GnomeBlock> GNOME_LANTERN = block("gnome_lantern",
            () -> new GnomeBlock(props(SoundType.STONE).lightLevel(state -> 14), 6, 16));   // as bright as a torch
    public static final DeferredBlock<ToiletBlock> TOILET_PLANTER = block("toilet_planter",
            () -> new ToiletBlock(props(SoundType.STONE), 6, 14));
    public static final DeferredBlock<TireBlock> TIRE_PLANTER = block("tire_planter",
            () -> new TireBlock(props(SoundType.WOOL)));
    public static final DeferredBlock<DecorBlock> MINECART_ON_BLOCKS = decor("minecart_on_blocks", SoundType.METAL);
    public static final DeferredBlock<ReclinerBlock> RECLINER = block("recliner",
            () -> new ReclinerBlock(props(SoundType.WOOL), 7, 8));
    public static final DeferredBlock<CouchBlock> LAWN_COUCH = block("lawn_couch",
            () -> new CouchBlock(props(SoundType.WOOL)));
    public static final DeferredBlock<DecorBlock> CUTOUT_GARDENER = decor("cutout_gardener", SoundType.WOOD);
    public static final DeferredBlock<DecorBlock> CUTOUT_COW = decor("cutout_cow", SoundType.WOOD);
    public static final DeferredBlock<DecorBlock> SIGN_BEWARE_OF_DOG = decor("sign_beware_of_dog", SoundType.WOOD);
    public static final DeferredBlock<DecorBlock> SIGN_LIVE_LAUGH_MINE = decor("sign_live_laugh_mine", SoundType.WOOD);
    public static final DeferredBlock<DecorBlock> SIGN_CREEPER_CROSSING = decor("sign_creeper_crossing", SoundType.WOOD);
    public static final DeferredBlock<StringLightsBlock> STRING_LIGHTS = block("string_lights",
            () -> new StringLightsBlock(props(SoundType.WOOL).noCollission().instabreak().lightLevel(state -> 10)));
    public static final DeferredBlock<InflatableBlock> INFLATABLE_SNOWMAN = block("inflatable_snowman",
            () -> new InflatableBlock(props(SoundType.WOOL), 6, 16));
    public static final DeferredBlock<InflatableBlock> INFLATABLE_TURKEY = block("inflatable_turkey",
            () -> new InflatableBlock(props(SoundType.WOOL), 6, 16));
    public static final DeferredBlock<GhostBlock> INFLATABLE_GHOST = block("inflatable_ghost",
            () -> new GhostBlock(props(SoundType.WOOL), 6, 16));
    public static final DeferredBlock<DecorBlock> PLASTIC_OWL = decor("plastic_owl", SoundType.BAMBOO);
    public static final DeferredBlock<ZapperBlock> BUG_ZAPPER = block("bug_zapper",
            () -> new ZapperBlock(props(SoundType.METAL).lightLevel(state -> state.getValue(ZapperBlock.LIT) ? 12 : 0), 4, 16));
    public static final DeferredBlock<WhirligigBlock> WHIRLIGIG = block("whirligig",
            () -> new WhirligigBlock(props(SoundType.WOOD), 4, 16));
    public static final DeferredBlock<ChimesBlock> WIND_CHIMES = block("wind_chimes",
            () -> new ChimesBlock(props(SoundType.METAL), 4, 16));
    public static final DeferredBlock<DecorBlock> GAZING_BALL = decor("gazing_ball", SoundType.GLASS);
    public static final DeferredBlock<DeerBlock> PLASTIC_DEER = block("plastic_deer",
            () -> new DeerBlock(props(SoundType.BAMBOO), 5, 16));
    public static final DeferredBlock<MailboxBlock> MAILBOX = block("mailbox",
            () -> new MailboxBlock(props(SoundType.METAL), 5, 16));

    /** The nailed-up notice has no block item: the item form is the readable notice below. */
    public static final DeferredBlock<NoticeBlock> NOTICE_BLOCK = BLOCKS.register("violation_notice",
            () -> new NoticeBlock(props(SoundType.WOOL).noCollission().instabreak()));

    // --- items -----------------------------------------------------------
    public static final DeferredItem<FlockItem> FLAMINGO_FLOCK = item("flamingo_flock",
            () -> new FlockItem(new Item.Properties()));
    public static final DeferredItem<OutfitItem> OUTFIT_RAIN_SLICKER = outfit(GooseBlock.Outfit.RAIN_SLICKER);
    public static final DeferredItem<OutfitItem> OUTFIT_SANTA_SUIT = outfit(GooseBlock.Outfit.SANTA_SUIT);
    public static final DeferredItem<OutfitItem> OUTFIT_WITCH = outfit(GooseBlock.Outfit.WITCH);
    public static final DeferredItem<OutfitItem> OUTFIT_BUNNY = outfit(GooseBlock.Outfit.BUNNY);
    public static final DeferredItem<OutfitItem> OUTFIT_PILGRIM = outfit(GooseBlock.Outfit.PILGRIM);
    public static final DeferredItem<OutfitItem> OUTFIT_SUPERHERO = outfit(GooseBlock.Outfit.SUPERHERO);
    public static final DeferredItem<OutfitItem> OUTFIT_GRADUATE = outfit(GooseBlock.Outfit.GRADUATE);
    public static final DeferredItem<OutfitItem> OUTFIT_BEACH_DAY = outfit(GooseBlock.Outfit.BEACH_DAY);
    public static final DeferredItem<WardrobeItem> SEASONAL_WARDROBE = item("seasonal_wardrobe",
            () -> new WardrobeItem(new Item.Properties().stacksTo(16)));
    public static final DeferredItem<MowerItem> PUSH_MOWER = item("push_mower",
            () -> new MowerItem(new Item.Properties().durability(600)));
    public static final DeferredItem<NoticeItem> VIOLATION_NOTICE = ITEMS.register("violation_notice",
            () -> new NoticeItem(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<Item> CLIPBOARD = ITEMS.register("clipboard",
            () -> new Item(new Item.Properties().stacksTo(1)));

    private static DeferredItem<OutfitItem> outfit(GooseBlock.Outfit outfit) {
        return item("outfit_" + outfit.getSerializedName(), () -> new OutfitItem(outfit, new Item.Properties().stacksTo(16)));
    }

    // --- block entities --------------------------------------------------
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<GooseBlockEntity>> GOOSE_BE =
            BLOCK_ENTITIES.register("porch_goose", () -> BlockEntityType.Builder
                    .of(GooseBlockEntity::new, PORCH_GOOSE.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<PlanterBlockEntity>> PLANTER_BE =
            BLOCK_ENTITIES.register("planter", () -> BlockEntityType.Builder
                    .of(PlanterBlockEntity::new, TOILET_PLANTER.get(), TIRE_PLANTER.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<MailboxBlockEntity>> MAILBOX_BE =
            BLOCK_ENTITIES.register("mailbox", () -> BlockEntityType.Builder
                    .of(MailboxBlockEntity::new, MAILBOX.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<NoticeBlockEntity>> NOTICE_BE =
            BLOCK_ENTITIES.register("violation_notice", () -> BlockEntityType.Builder
                    .of(NoticeBlockEntity::new, NOTICE_BLOCK.get()).build(null));

    // --- entities --------------------------------------------------------
    public static final DeferredHolder<EntityType<?>, EntityType<SeatEntity>> SEAT =
            ENTITY_TYPES.register("seat", () -> EntityType.Builder.<SeatEntity>of(SeatEntity::new, MobCategory.MISC)
                    .sized(0.25f, 0.01f).clientTrackingRange(8).updateInterval(20).noSummon().build("seat"));
    public static final DeferredHolder<EntityType<?>, EntityType<InspectorEntity>> INSPECTOR =
            ENTITY_TYPES.register("inspector", () -> EntityType.Builder.<InspectorEntity>of(InspectorEntity::new, MobCategory.MISC)
                    .sized(0.6f, 1.8f).clientTrackingRange(10).build("inspector"));

    // --- points of interest: let the game find owls and mailboxes cheaply --
    public static final DeferredHolder<PoiType, PoiType> OWL_POI = POIS.register("plastic_owl",
            () -> new PoiType(Set.copyOf(PLASTIC_OWL.get().getStateDefinition().getPossibleStates()), 0, 1));
    public static final DeferredHolder<PoiType, PoiType> MAILBOX_POI = POIS.register("mailbox",
            () -> new PoiType(Set.copyOf(MAILBOX.get().getStateDefinition().getPossibleStates()), 0, 1));

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB = CREATIVE_TABS.register(MODID,
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup." + MODID))
                    .withTabsBefore(CreativeModeTabs.SPAWN_EGGS)
                    .icon(() -> new ItemStack(PORCH_GOOSE.get()))
                    .displayItems((params, output) -> {
                        for (Supplier<? extends ItemLike> entry : TAB_ITEMS) {
                            output.accept(entry.get());
                        }
                    })
                    .build());

    public HoaViolation(IEventBus modBus, ModContainer container) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        ENTITY_TYPES.register(modBus);
        SOUNDS.register(modBus);
        POIS.register(modBus);
        CREATIVE_TABS.register(modBus);

        container.registerConfig(ModConfig.Type.SERVER, Config.SERVER);
        container.registerConfig(ModConfig.Type.CLIENT, Config.CLIENT);

        modBus.addListener(EntityAttributeCreationEvent.class, event -> event.put(INSPECTOR.get(),
                Mob.createMobAttributes()
                        .add(Attributes.MAX_HEALTH, 20.0)
                        .add(Attributes.MOVEMENT_SPEED, 0.25)
                        .add(Attributes.FOLLOW_RANGE, 32.0)
                        .build()));
        modBus.addListener(RegisterGameTestsEvent.class, event -> event.register(HoaTests.class));
        modBus.addListener(RegisterPayloadHandlersEvent.class, HoaNetwork::register);
        NeoForge.EVENT_BUS.register(GameEvents.class);
    }
}
