package network.wilburn.hoaviolation.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BannerRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.resources.model.ModelBakery;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.BannerItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BannerPatternLayers;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import network.wilburn.hoaviolation.block.DecorBlock;
import network.wilburn.hoaviolation.block.GooseBlock;
import network.wilburn.hoaviolation.block.GooseBlockEntity;

/**
 * Draws a banner the goose is wearing as a cape, in the banner's own colours and patterns, streaming back from the
 * clasp at its throat and flapping a little.
 */
public class GooseRenderer implements BlockEntityRenderer<GooseBlockEntity> {
    private final ModelPart flag;

    public GooseRenderer(BlockEntityRendererProvider.Context context) {
        this.flag = context.bakeLayer(ModelLayers.BANNER).getChild("flag");
    }

    @Override
    public void render(GooseBlockEntity goose, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        BlockState state = goose.getBlockState();
        if (!state.hasProperty(GooseBlock.OUTFIT) || state.getValue(GooseBlock.OUTFIT) != GooseBlock.Outfit.BANNER_CAPE) {
            return;
        }
        ItemStack worn = goose.getWorn();
        if (!(worn.getItem() instanceof BannerItem banner)) {
            return;
        }
        BannerPatternLayers patterns = worn.getOrDefault(DataComponents.BANNER_PATTERNS, BannerPatternLayers.EMPTY);
        float time = (goose.getLevel() == null ? 0L : goose.getLevel().getGameTime()) + partialTick;
        float flap = (float) Math.sin(time * 0.12 + (goose.getBlockPos().asLong() & 0xFF)) * 5.0f;

        pose.pushPose();
        // turn with the goose: rotation r faces r * 22.5 degrees clockwise from south
        pose.translate(0.5, 0.0, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(-state.getValue(DecorBlock.ROTATION) * 22.5f));
        // the clasp at the base of the neck (model x 8, y 11, just in front of z 8.5)
        pose.translate(0.0, 11.0 / 16.0, 0.5 / 16.0);
        // stream the flag back and a little up, clear of the body and the tail, like a cape in the wind
        pose.mulPose(Axis.XP.rotationDegrees(-72.0f + flap));
        pose.scale(0.3f, 0.3f, 0.3f);
        this.flag.x = 0.0f;
        this.flag.y = 0.0f;
        this.flag.z = 0.0f;
        this.flag.xRot = 0.0f;
        this.flag.yRot = 0.0f;
        this.flag.zRot = 0.0f;
        BannerRenderer.renderPatterns(pose, buffers, light, overlay, this.flag, ModelBakery.BANNER_BASE, true, banner.getColor(), patterns);
        pose.popPose();
    }

    /** The cape sticks out past the goose's own block. */
    @Override
    public AABB getRenderBoundingBox(GooseBlockEntity goose) {
        return new AABB(goose.getBlockPos()).inflate(1.0);
    }
}
