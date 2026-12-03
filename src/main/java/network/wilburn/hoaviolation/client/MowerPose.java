package network.wilburn.hoaviolation.client;

import net.minecraft.client.model.HumanoidModel;
import net.neoforged.fml.common.asm.enumextension.EnumProxy;
import net.neoforged.neoforge.client.IArmPoseTransformer;

/**
 * The arm pose for pushing the mower: both hands out on the handle. Added to HumanoidModel.ArmPose by
 * META-INF/enumextensions.json; the angle puts the hands on the mower's grips (see MowerRender).
 */
public final class MowerPose {
    private MowerPose() {}

    /** Both arms out and down at this angle (radians) reach the grips. */
    public static final float ARM_ANGLE = -0.913f;

    public static final EnumProxy<HumanoidModel.ArmPose> PUSHING = new EnumProxy<>(HumanoidModel.ArmPose.class, true,
            (IArmPoseTransformer) (model, entity, arm) -> {
                // crouching adds 0.4 to both arms afterwards; take it back off so the hands stay on the handle
                float x = ARM_ANGLE - (model.crouching ? 0.4f : 0.0f);
                model.rightArm.xRot = x;
                model.rightArm.yRot = 0.0f;
                model.rightArm.zRot = 0.0f;
                model.leftArm.xRot = x;
                model.leftArm.yRot = 0.0f;
                model.leftArm.zRot = 0.0f;
            });
}
