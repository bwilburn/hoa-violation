package network.wilburn.hoaviolation.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.component.DyedItemColor;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.common.NeoForge;

import network.wilburn.hoaviolation.HoaViolation;
import network.wilburn.hoaviolation.block.FlamingoBlock;
import network.wilburn.hoaviolation.block.GooseBlockEntity;
import network.wilburn.hoaviolation.block.PlanterBlockEntity;
import network.wilburn.hoaviolation.item.NoticeItem;
import network.wilburn.hoaviolation.net.HoaNetwork;

@Mod(value = HoaViolation.MODID, dist = Dist.CLIENT)
public class HoaClient {
    public HoaClient(IEventBus modBus) {
        HoaViolation.openNotice = stack -> Minecraft.getInstance().setScreen(new NoticeScreen(NoticeItem.dataOf(stack)));
        HoaNetwork.onShowNotice = data -> Minecraft.getInstance().setScreen(new NoticeScreen(data));
        HoaNetwork.onMailboxStatus = status -> Minecraft.getInstance().setScreen(new MailboxScreen(status));
        modBus.addListener(HoaClient::registerRenderers);
        modBus.addListener(HoaClient::blockColors);
        modBus.addListener(HoaClient::itemColors);
        NeoForge.EVENT_BUS.addListener(HoaClient::clientTick);
    }

    private static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(HoaViolation.SEAT.get(), NoopRenderer::new);
        event.registerEntityRenderer(HoaViolation.INSPECTOR.get(), InspectorRenderer::new);
        event.registerBlockEntityRenderer(HoaViolation.PLANTER_BE.get(), PlanterRenderer::new);
        event.registerBlockEntityRenderer(HoaViolation.GOOSE_BE.get(), GooseRenderer::new);
    }

    /** Flamingos take their dye colour; each tire of a stack takes its own paint; a goose's leather cap its dye. */
    private static void blockColors(RegisterColorHandlersEvent.Block event) {
        event.register((state, level, pos, tint) -> 0xFF000000 | state.getValue(FlamingoBlock.COLOR).getTextureDiffuseColor(),
                HoaViolation.FLAMINGO.get());
        event.register((state, level, pos, tint) ->
                level != null && pos != null && level.getBlockEntity(pos) instanceof PlanterBlockEntity planter
                        ? planter.colorOf(tint) : PlanterBlockEntity.RUBBER,
                HoaViolation.TIRE_PLANTER.get());
        event.register((state, level, pos, tint) ->
                level != null && pos != null && level.getBlockEntity(pos) instanceof GooseBlockEntity goose
                        ? goose.capColor() : 0xFF000000 | DyedItemColor.LEATHER_COLOR,
                HoaViolation.PORCH_GOOSE.get());
    }

    private static void itemColors(RegisterColorHandlersEvent.Item event) {
        event.register((stack, tint) -> 0xFF000000 | DyeColor.PINK.getTextureDiffuseColor(), HoaViolation.FLAMINGO.get());
        event.register((stack, tint) -> PlanterBlockEntity.RUBBER, HoaViolation.TIRE_PLANTER.get());
    }

    private static void clientTick(ClientTickEvent.Post event) {
        LoopSounds.tick();
    }
}
