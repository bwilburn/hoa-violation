package network.wilburn.hoaviolation.showcase;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

import com.mojang.authlib.GameProfile;

import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

import network.wilburn.hoaviolation.HoaViolation;
import network.wilburn.hoaviolation.client.MailboxScreen;
import network.wilburn.hoaviolation.client.NoticeScreen;
import network.wilburn.hoaviolation.net.HoaNetwork;

/**
 * Development only, and left out of the jar. With -Dhoaviolation.showcase=true (the runShowcase task) the client makes a
 * flat creative world, sets out every decoration, takes screenshots into run-showcase/screenshots, and quits.
 * CI runs it so the models can be looked at without anyone starting the game.
 */
@Mod(value = HoaViolation.MODID, dist = Dist.CLIENT)
public class Showcase {
    private static final boolean ENABLED = Boolean.getBoolean("hoaviolation.showcase");

    private record Shot(String name, double x, double y, double z, float yaw, float pitch, int settle,
            Runnable onServer, Supplier<Screen> screen, boolean firstPerson) {}

    /** A second player, client-side only, pushing the mower for the third-person shots. */
    private static RemotePlayer neighbor;

    private static final List<Shot> SHOTS = new ArrayList<>();
    private static int stage;
    private static int ticks;
    private static int shot;
    private static int ground;

    public Showcase(IEventBus modBus) {
        if (ENABLED) {
            NeoForge.EVENT_BUS.addListener(Showcase::tick);
        }
    }

    private static void tick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        try {
            switch (stage) {
                case 0 -> {
                    if (mc.getOverlay() == null && mc.screen != null && mc.level == null && ++ticks > 40) {
                        createWorld(mc);
                        stage = 1;
                        ticks = 0;
                    }
                }
                case 1 -> {
                    IntegratedServer server = mc.getSingleplayerServer();
                    if (mc.level != null && mc.player != null && server != null && mc.screen == null && ++ticks > 60) {
                        int ground = mc.level.getHeight(Heightmap.Types.MOTION_BLOCKING, 0, 0);
                        HoaViolation.LOGGER.info("Showcase: building the scene at y={}", ground);
                        ServerLevel level = server.overworld();
                        server.execute(() -> Scene.build(level, ground));
                        mc.options.hideGui = true;
                        Showcase.ground = ground;
                        planShots(level, ground);
                        stage = 2;
                        ticks = 0;
                    }
                }
                case 2 -> shoot(mc);
                default -> {
                    if (++ticks > 80) {
                        HoaViolation.LOGGER.info("Showcase: done, {} shots", SHOTS.size());
                        mc.stop();
                    }
                }
            }
        } catch (Throwable t) {
            HoaViolation.LOGGER.error("Showcase failed", t);
            stage = 3;
            ticks = 0;
        }
    }

    private static void createWorld(Minecraft mc) {
        GameRules rules = new GameRules();
        rules.getRule(GameRules.RULE_DAYLIGHT).set(false, null);
        rules.getRule(GameRules.RULE_WEATHER_CYCLE).set(false, null);
        rules.getRule(GameRules.RULE_DOMOBSPAWNING).set(false, null);
        LevelSettings settings = new LevelSettings("hoa-showcase", GameType.CREATIVE, false, Difficulty.PEACEFUL, true, rules,
                WorldDataConfiguration.DEFAULT);
        mc.createWorldOpenFlows().createFreshLevel("hoa-showcase", settings, new WorldOptions(1234L, false, false),
                registries -> registries.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT).value()
                        .createWorldDimensions(),
                mc.screen);
    }

    private static void add(String name, double x, double y, double z, float yaw, float pitch, int settle, Runnable onServer) {
        SHOTS.add(new Shot(name, x, y, z, yaw, pitch, settle, onServer, null, false));
    }

    private static void planShots(ServerLevel level, int g) {
        // yaw 180 looks north, at the fronts of things placed facing south
        add("01-geese", Scene.GEESE + 6.0, g + 1.6, 7.0, 180f, 20f, 240, null);
        add("02-cap-and-cape", Scene.CLOSE + 2.5, g + 0.2, 3.6, 180f, 14f, 80, null);
        add("03-flamingos-gnomes", Scene.BIRDS + 5.0, g + 1.6, 7.5, 180f, 20f, 100, null);
        add("04-planters-junk", Scene.JUNK + 7.5, g + 2.0, 8.5, 180f, 22f, 100, null);
        add("05-effects-day", Scene.EFFECTS + 5.0, g + 1.8, 8.0, 180f, 20f, 100, () -> Scene.inflate(level, g, true));
        add("05b-ghost-lean", Scene.EFFECTS + 5.5, g + 0.3, 4.2, 180f, 8f, 30, () -> Scene.leanGhost(level, g));
        add("06-inflatables-deflated", Scene.EFFECTS + 4.0, g + 1.0, 5.5, 180f, 22f, 60, () -> Scene.inflate(level, g, false));
        add("07-effects-night", Scene.EFFECTS + 5.0, g + 1.8, 8.0, 180f, 20f, 140, () -> Scene.night(level, g));
        add("08-hoa-lot", Scene.HOA + 2.5, g + 2.0, 9.5, 180f, 18f, 100, () -> Scene.inspector(level, g));
        add("09-notice-on-door", Scene.HOA + 1.5, g - 0.2, 0.8, 180f, 4f, 60, null);
        SHOTS.add(new Shot("10-items", 0, 0, 0, 0, 0, 60, null, ItemSheetScreen::new, false));
        SHOTS.add(new Shot("11-notice-screen", 0, 0, 0, 0, 0, 40, null, () -> new NoticeScreen(Scene.sampleNotice()), false));
        SHOTS.add(new Shot("12-mailbox-screen", 0, 0, 0, 0, 0, 40, null,
                () -> new MailboxScreen(new HoaNetwork.MailboxStatus("Dev", 23, 20, 12, 25, 16)), false));
        // the mower being pushed: the neighbour from the side and from ahead, then through our own eyes
        add("13-mower-side", Scene.MOW + 5.4, g + 0.9, 4.2, 180f, 6f, 60, null);
        add("14-mower-front", Scene.MOW + 8.6, g + 1.5, 2.9, 125f, 16f, 40, null);
        add("15-mower-back", Scene.MOW + 2.0, g + 1.6, 2.4, -127f, 18f, 40, null);
        Runnable giveMower = () -> level.getServer().getPlayerList().getPlayers().forEach(p ->
                p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(HoaViolation.PUSH_MOWER.get())));
        SHOTS.add(new Shot("16-mower-first-person", Scene.MOW + 2.5, g, -4.5, -90f, 12f, 80, giveMower, null, true));
        SHOTS.add(new Shot("17-mower-looking-down", Scene.MOW + 2.5, g, -4.5, -90f, 62f, 40, null, null, true));
    }

    /** Puts the neighbour at the near end of the mown stripe, pushing east, a step into the walk. */
    private static void placeNeighbor(Minecraft mc, int g) {
        if (neighbor == null) {
            neighbor = new RemotePlayer(mc.level, new GameProfile(UUID.fromString("6f1b2c3d-4e5f-4a6b-8c7d-9e0f1a2b3c4d"), "Neighbor"));
            neighbor.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(HoaViolation.PUSH_MOWER.get()));
            mc.level.addEntity(neighbor);
        }
        float yaw = -90f;
        neighbor.moveTo(Scene.MOW + 4.5, g, 0.5, yaw, 10f);
        neighbor.setYHeadRot(yaw);
        neighbor.yHeadRotO = yaw;
        neighbor.yBodyRot = yaw;
        neighbor.yBodyRotO = yaw;
        neighbor.walkDist = 1.3f;
        neighbor.walkDistO = 1.3f;
    }

    private static void shoot(Minecraft mc) {
        Shot s = SHOTS.get(shot);
        if (ticks == 0) {
            HoaViolation.LOGGER.info("Showcase: shot {}", s.name());
            if (s.onServer() != null && mc.getSingleplayerServer() != null) {
                mc.getSingleplayerServer().execute(s.onServer());
            }
            if (s.screen() != null) {
                mc.options.guiScale().set(2);
                mc.resizeDisplay();
                mc.setScreen(s.screen().get());
            } else if (mc.screen != null) {
                mc.setScreen(null);
            }
        }
        LocalPlayer player = mc.player;
        if (s.screen() == null && player != null && mc.level != null) {
            placeNeighbor(mc, ground);
            mc.options.hideGui = !s.firstPerson();
            player.getAbilities().flying = !s.firstPerson();
            player.moveTo(s.x(), s.y(), s.z(), s.yaw(), s.pitch());
            player.setDeltaMovement(Vec3.ZERO);
            player.setYHeadRot(s.yaw());
            player.yHeadRotO = s.yaw();
            player.yBodyRot = s.yaw();
            player.yBodyRotO = s.yaw();
        }
        if (++ticks >= s.settle()) {
            Screenshot.grab(mc.gameDirectory, s.name() + ".png", mc.getMainRenderTarget(),
                    message -> HoaViolation.LOGGER.info("Showcase: {}", message.getString()));
            shot++;
            ticks = 0;
            if (shot >= SHOTS.size()) {
                stage = 3;
            }
        }
    }
}
