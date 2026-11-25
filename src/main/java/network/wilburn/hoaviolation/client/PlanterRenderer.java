package network.wilburn.hoaviolation.client;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.level.block.state.BlockState;

import network.wilburn.hoaviolation.block.PlanterBlockEntity;
import network.wilburn.hoaviolation.block.TireBlock;

/** Draws the plant growing out of a toilet or a stack of tires: the plant's own block model, a bit smaller. */
public class PlanterRenderer implements BlockEntityRenderer<PlanterBlockEntity> {
    private final BlockRenderDispatcher blocks;

    public PlanterRenderer(BlockEntityRendererProvider.Context context) {
        this.blocks = context.getBlockRenderDispatcher();
    }

    @Override
    public void render(PlanterBlockEntity planter, float partialTick, PoseStack pose, MultiBufferSource buffers,
            int packedLight, int packedOverlay) {
        BlockState plant = planter.getPlantState();
        if (plant == null) {
            return;
        }
        BlockState holder = planter.getBlockState();
        // the top of the dirt: in the highest tire, or in the toilet bowl
        double y = holder.hasProperty(TireBlock.TIRES) ? (4 * holder.getValue(TireBlock.TIRES) - 1) / 16.0 : 6.0 / 16.0;
        pose.pushPose();
        pose.translate(0.5, y, 0.5);
        pose.scale(0.6f, 0.6f, 0.6f);
        pose.translate(-0.5, 0.0, -0.5);
        this.blocks.renderSingleBlock(plant, pose, buffers, packedLight, OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }
}
