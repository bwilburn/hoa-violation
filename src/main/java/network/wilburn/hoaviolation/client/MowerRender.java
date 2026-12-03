package network.wilburn.hoaviolation.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.model.data.ModelData;

import network.wilburn.hoaviolation.HoaViolation;

/**
 * Pushing the mower. While a player walks with it in the main hand, the held item is shrunk away (see the
 * push_mower_pushing item model) and the mower is drawn on the ground ahead instead, with both hands on its handle
 * and the wheels and reel turning as the player walks: by a layer on the player in third person, and in place of
 * the hands in first person.
 *
 * <p>Frames: "feet frame" means origin at the player's feet, y up, -z ahead, in the player model's units (0.9375 of
 * a block). The player model's own frame is that turned upside down and lifted by 1.501 (see LivingEntityRenderer).
 */
public final class MowerRender {
    private MowerRender() {}

    public static final ModelResourceLocation BODY = part("push_mower_body");
    public static final ModelResourceLocation WHEELS = part("push_mower_wheels");
    public static final ModelResourceLocation REEL = part("push_mower_reel");

    /** How far ahead of the player's middle the grips are, at the height the posed hands reach (pixels). */
    private static final float GRIP_AHEAD = 9.0f * Mth.sin(-MowerPose.ARM_ANGLE);
    /** Where the grips are in the mower's own model (pixels): the cross bar spans z -1 to 0. */
    private static final float GRIP_Z = -0.5f;
    /** The wheels and reel turn about this line (pixels, in the mower's model). */
    private static final float AXLE_Y = 3.0f;
    private static final float AXLE_Z = 12.0f;
    private static final float WHEEL_RADIUS = 3.0f / 16.0f * 0.9375f;
    private static final float REEL_GEARING = 2.5f;
    /** First person: the mower is drawn as if looking down at least this far (degrees), so it stays in view. */
    private static final float FIRST_PERSON_PITCH = 48.0f;
    /** First person: the eye sits this far ahead of the player's middle (blocks), leaning over the handle. */
    private static final float FIRST_PERSON_LEAN = 0.25f;

    private static ModelResourceLocation part(String name) {
        return ModelResourceLocation.standalone(ResourceLocation.fromNamespaceAndPath(HoaViolation.MODID, "block/" + name));
    }

    public static void registerModels(ModelEvent.RegisterAdditional event) {
        event.register(BODY);
        event.register(WHEELS);
        event.register(REEL);
    }

    /** Whether this entity is walking behind the mower right now (and not flying, swimming, riding or asleep). */
    public static boolean pushing(LivingEntity entity) {
        return entity.getMainHandItem().is(HoaViolation.PUSH_MOWER.get())
                && !entity.isSpectator()
                && !entity.isPassenger()
                && !entity.isFallFlying()
                && !entity.isVisuallySwimming()
                && !entity.isSleeping()
                && !(entity instanceof Player player && player.getAbilities().flying);
    }

    /** The "hoaviolation:pushing" item property: 1 for the mower being pushed, which hides the held sprite. */
    public static float pushingProperty(ItemStack stack, LivingEntity entity) {
        return entity != null && entity.getMainHandItem() == stack && pushing(entity) ? 1.0f : 0.0f;
    }

    /** How far this entity has walked, in blocks, for turning the wheels. */
    private static float walked(LivingEntity entity, float partialTick) {
        return Mth.lerp(partialTick, entity.walkDistO, entity.walkDist) / 0.6f;
    }

    private static void draw(PoseStack poseStack, VertexConsumer consumer, ModelResourceLocation location, int light) {
        Minecraft mc = Minecraft.getInstance();
        BakedModel model = mc.getModelManager().getModel(location);
        mc.getBlockRenderer().getModelRenderer().renderModel(poseStack.last(), consumer, null, model, 1.0f, 1.0f, 1.0f, light,
                OverlayTexture.NO_OVERLAY, ModelData.EMPTY, null);
    }

    private static void turning(PoseStack poseStack, VertexConsumer consumer, ModelResourceLocation location, int light, float angle) {
        poseStack.pushPose();
        poseStack.translate(0.0f, AXLE_Y / 16.0f, AXLE_Z / 16.0f);
        poseStack.mulPose(Axis.XP.rotation(angle));
        poseStack.translate(0.0f, -AXLE_Y / 16.0f, -AXLE_Z / 16.0f);
        draw(poseStack, consumer, location, light);
        poseStack.popPose();
    }

    /** Draws the mower on the ground ahead, its grips where the posed hands are. The pose stack is in the feet frame. */
    public static void renderMower(PoseStack poseStack, MultiBufferSource buffers, int light, LivingEntity entity, float partialTick) {
        float wheels = walked(entity, partialTick) / WHEEL_RADIUS;
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0f));          // now +z is ahead, as in the mower's model
        poseStack.translate(-0.5f, 0.0f, (GRIP_AHEAD - GRIP_Z) / 16.0f);
        VertexConsumer consumer = buffers.getBuffer(Sheets.cutoutBlockSheet());
        draw(poseStack, consumer, BODY, light);
        turning(poseStack, consumer, WHEELS, light, wheels);
        turning(poseStack, consumer, REEL, light, wheels * REEL_GEARING);
        poseStack.popPose();
    }

    /** Third person: the mower ahead of any player pushing one. */
    public static class Layer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
        public Layer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack poseStack, MultiBufferSource buffers, int light, AbstractClientPlayer player, float limbSwing,
                float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
            if (!pushing(player) || player.isInvisible()) {
                return;
            }
            poseStack.pushPose();
            // a crouching player is drawn 2 pixels lower (PlayerRenderer.getRenderOffset), but the ground isn't
            float lowered = player.isCrouching() ? 2.0f / 16.0f / 0.9375f : 0.0f;
            poseStack.translate(0.0f, 1.501f - lowered, 0.0f);
            poseStack.scale(-1.0f, -1.0f, 1.0f);
            renderMower(poseStack, buffers, light, player, partialTick);
            poseStack.popPose();
        }
    }

    /**
     * First person: instead of the hands, the mower on the ground ahead and both arms reaching out to its handle,
     * as if looking down at it (or further down, if the player is).
     */
    public static void onRenderHand(RenderHandEvent event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || !pushing(player)) {
            return;
        }
        event.setCanceled(true);
        if (event.getHand() != InteractionHand.MAIN_HAND) {
            return;   // the off hand is on the handle too, drawn with the main hand
        }
        PoseStack poseStack = event.getPoseStack();
        poseStack.pushPose();
        poseStack.translate(0.0f, event.getEquipProgress() * -0.6f, 0.0f);
        poseStack.mulPose(Axis.XP.rotationDegrees(Math.max(event.getInterpolatedPitch(), FIRST_PERSON_PITCH)));
        poseStack.translate(0.0f, -player.getEyeHeight(), FIRST_PERSON_LEAN);
        float scale = player.getScale() * 0.9375f;
        poseStack.scale(scale, scale, scale);
        renderMower(poseStack, event.getMultiBufferSource(), event.getPackedLight(), player, event.getPartialTick());
        poseStack.scale(-1.0f, -1.0f, 1.0f);
        poseStack.translate(0.0f, -1.501f, 0.0f);
        renderArms(poseStack, event.getMultiBufferSource(), event.getPackedLight(), player);
        poseStack.popPose();
    }

    private static void renderArms(PoseStack poseStack, MultiBufferSource buffers, int light, AbstractClientPlayer player) {
        EntityRenderer<? super AbstractClientPlayer> renderer = Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(player);
        if (!(renderer instanceof PlayerRenderer playerRenderer)) {
            return;
        }
        PlayerModel<AbstractClientPlayer> model = playerRenderer.getModel();
        ResourceLocation skin = player.getSkin().texture();
        arm(poseStack, buffers, light, skin, model.rightArm, model.rightSleeve, player.isModelPartShown(PlayerModelPart.RIGHT_SLEEVE));
        arm(poseStack, buffers, light, skin, model.leftArm, model.leftSleeve, player.isModelPartShown(PlayerModelPart.LEFT_SLEEVE));
    }

    private static void arm(PoseStack poseStack, MultiBufferSource buffers, int light, ResourceLocation skin, ModelPart arm,
            ModelPart sleeve, boolean sleeveShown) {
        for (ModelPart part : new ModelPart[] {arm, sleeve}) {
            part.resetPose();
            part.xRot = MowerPose.ARM_ANGLE;
        }
        arm.visible = true;
        sleeve.visible = sleeveShown;
        arm.render(poseStack, buffers.getBuffer(RenderType.entitySolid(skin)), light, OverlayTexture.NO_OVERLAY);
        sleeve.render(poseStack, buffers.getBuffer(RenderType.entityTranslucent(skin)), light, OverlayTexture.NO_OVERLAY);
    }

    /** The arm pose, for the item's client extensions. */
    public static final IClientItemExtensions EXTENSIONS = new IClientItemExtensions() {
        @Override
        public HumanoidModel.ArmPose getArmPose(LivingEntity entity, InteractionHand hand, ItemStack stack) {
            return hand == InteractionHand.MAIN_HAND && pushing(entity) ? MowerPose.PUSHING.getValue() : null;
        }
    };
}
