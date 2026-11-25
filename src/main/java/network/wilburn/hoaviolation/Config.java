package network.wilburn.hoaviolation;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * SERVER settings live in world/serverconfig/hoaviolation-server.toml and are synced to clients.
 * CLIENT settings live in config/hoaviolation-client.toml and are each player's own.
 */
public final class Config {
    private Config() {}

    // ------------------------------------------------------------------ server
    private static final ModConfigSpec.Builder S = new ModConfigSpec.Builder();

    static { S.push("hoa"); }

    public static final ModConfigSpec.BooleanValue HOA_ENABLED = S
            .comment("Mailboxes claim lots, lots get inspected at dawn. Off = the decorations are just decorations.")
            .define("enabled", true);
    public static final ModConfigSpec.IntValue LOT_RADIUS = S
            .comment("A lot reaches this many blocks in every direction from its mailbox.")
            .defineInRange("lotRadius", 16, 4, 32);
    public static final ModConfigSpec.IntValue TACKINESS_LIMIT = S
            .comment("A lot with this much tackiness or more gets a notice.")
            .defineInRange("tackinessLimit", 20, 1, 1000);
    public static final ModConfigSpec.BooleanValue INSPECTOR_VISITS = S
            .comment("The inspector walks over to deliver a notice. Off = notices just appear.")
            .define("inspectorVisits", true);
    public static final ModConfigSpec.BooleanValue GRASS_GROWS = S
            .comment("Grass slowly grows on lots: bare turf, then short grass, then tall grass.")
            .define("grassGrows", true);
    public static final ModConfigSpec.DoubleValue GRASS_DAYS_PER_STAGE = S
            .comment("About how many in-game days a patch of lawn takes to grow one stage.")
            .defineInRange("grassDaysPerStage", 3.0, 0.1, 100.0);
    public static final ModConfigSpec.IntValue OVERGROWN_PERCENT = S
            .comment("More than this share of a lot's lawn in tall grass is a violation.")
            .defineInRange("overgrownPercent", 25, 1, 100);

    static { S.pop(); S.push("effects"); }

    public static final ModConfigSpec.BooleanValue INFLATABLES_DEFLATE = S
            .comment("Inflatables sag during the day. Off = always inflated.")
            .define("inflatablesDeflateByDay", true);
    public static final ModConfigSpec.BooleanValue GNOMES_TURN = S
            .comment("Gnomes turn to face the nearest player when nobody is looking at them.")
            .define("gnomesTurn", true);
    public static final ModConfigSpec.IntValue OWL_RANGE = S
            .comment("Phantoms will not go after a player this close to a plastic owl. 0 = off.")
            .defineInRange("owlRange", 16, 0, 64);
    public static final ModConfigSpec.IntValue ZAPPER_RANGE = S
            .comment("The bug zapper kills silverfish, endermites and angry pinata bees this close. 0 = off.")
            .defineInRange("zapperRange", 4, 0, 16);
    public static final ModConfigSpec.BooleanValue DEER_FOOLS_WOLVES = S
            .comment("Wild wolves stalk the plastic deer.")
            .define("deerFoolsWolves", true);
    public static final ModConfigSpec.BooleanValue WEATHER_EFFECTS = S
            .comment("Whirligigs and wind chimes follow the weather.")
            .define("weatherEffects", true);

    static { S.pop(); }

    public static final ModConfigSpec SERVER = S.build();

    // ------------------------------------------------------------------ client
    private static final ModConfigSpec.Builder C = new ModConfigSpec.Builder();

    public static final ModConfigSpec.BooleanValue BACKGROUND_LOOPS = C
            .comment("Play the looping background sounds: blower fans, zapper buzz, light hum, whirligig ticks.")
            .define("backgroundLoops", true);

    public static final ModConfigSpec CLIENT = C.build();

    public static int lotRadius() { return SERVER.isLoaded() ? LOT_RADIUS.get() : 16; }
    public static int tackinessLimit() { return SERVER.isLoaded() ? TACKINESS_LIMIT.get() : 20; }
}
