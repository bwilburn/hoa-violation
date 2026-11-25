package network.wilburn.hoaviolation.client;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

import network.wilburn.hoaviolation.HoaViolation;
import network.wilburn.hoaviolation.entity.InspectorEntity;

/** The inspector is a plain humanoid figure with her own skin, holding her clipboard. */
public class InspectorRenderer extends HumanoidMobRenderer<InspectorEntity, HumanoidModel<InspectorEntity>> {
    private static final ResourceLocation TEXTURE = HoaViolation.id("textures/entity/inspector.png");

    public InspectorRenderer(EntityRendererProvider.Context context) {
        super(context, new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER)), 0.5f);
    }

    @Override
    public ResourceLocation getTextureLocation(InspectorEntity entity) {
        return TEXTURE;
    }
}
