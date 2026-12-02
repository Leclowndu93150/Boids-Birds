package com.leclowndu93150.birds.entities.bird;

import com.leclowndu93150.birds.Birds;
import net.minecraft.client.animation.KeyframeAnimation;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

public class BirdModel<T extends Bird> extends EntityModel<BirdRenderState> {
    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(Birds.id("birdentitymodel"), "main");

    private static final float TUCK_SCALE = 0.4f;
    private static final float TUCK_X = -60f * Mth.DEG_TO_RAD;
    private static final float TUCK_Y = 70f * Mth.DEG_TO_RAD;
    private static final float TUCK_Z = 80f * Mth.DEG_TO_RAD;

    private final KeyframeAnimation flapAnimation;
    private final ModelPart rightWing;
    private final ModelPart leftWing;

    public BirdModel(ModelPart root) {
        super(root);
        flapAnimation = BirdAnimation.FLAP.bake(root);
        rightWing = root.getChild("root").getChild("right_wing");
        leftWing = root.getChild("root").getChild("left_wing");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition meshdefinition = new MeshDefinition();
        PartDefinition partdefinition = meshdefinition.getRoot();

        PartDefinition root = partdefinition.addOrReplaceChild("root", CubeListBuilder.create(), PartPose.offset(0.0F, 22.0F, -1.0F));

        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create(), PartPose.offset(0.0F, 2.0F, 1.0F));

        body.addOrReplaceChild("cube_r1", CubeListBuilder.create().texOffs(2, 10).addBox(-3.0F, -4.0F, -6.0F, 6.0F, 4.0F, 10.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));

        root.addOrReplaceChild("neck", CubeListBuilder.create(), PartPose.offset(0.0F, 0.0F, -5.0F));

        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(45, 21).addBox(-0.5F, 1.0F, -1.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 1.0F, -6.0F, -1.5708F, 0.0F, 0.0F));

        head.addOrReplaceChild("cube_r2", CubeListBuilder.create().texOffs(39, 11).addBox(-2.0F, -2.0F, -2.0F, 4.0F, 4.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -2.0F, 3.1416F, 0.0F, 3.1416F));

        PartDefinition right_wing = root.addOrReplaceChild("right_wing", CubeListBuilder.create(), PartPose.offsetAndRotation(-2.0F, -1.0F, -4.0F, 0.0F, 0.0F, -0.2618F));

        right_wing.addOrReplaceChild("cube_r3", CubeListBuilder.create().texOffs(0, 0).mirror().addBox(-1.0F, -1.5F, -3.0F, 19.0F, 0.0F, 8.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offsetAndRotation(0.0F, 3.0F, 5.0F, 3.1416F, 0.0F, -2.618F));

        right_wing.addOrReplaceChild("cube_r4", CubeListBuilder.create().texOffs(34, 26).mirror().addBox(-5.0F, -2.0F, 7.0F, 1.0F, 1.0F, 3.0F, new CubeDeformation(0.0F)).mirror(false).texOffs(29, 21).mirror().addBox(-5.0F, -2.5F, 0.0F, 2.0F, 2.0F, 7.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offsetAndRotation(0.0F, 3.0F, 5.0F, 0.0F, -1.5708F, 0.5236F));

        PartDefinition left_wing = root.addOrReplaceChild("left_wing", CubeListBuilder.create(), PartPose.offsetAndRotation(2.0F, -1.0F, -4.0F, 0.0F, 0.0F, 0.2618F));

        left_wing.addOrReplaceChild("cube_r6", CubeListBuilder.create().texOffs(0, 0).addBox(-18.0F, -1.5F, -3.0F, 19.0F, 0.0F, 8.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 3.0F, 5.0F, 3.1416F, 0.0F, 2.618F));

        left_wing.addOrReplaceChild("cube_r5", CubeListBuilder.create().texOffs(29, 21).addBox(3.0F, -2.5F, 0.0F, 2.0F, 2.0F, 7.0F, new CubeDeformation(0.0F)).texOffs(34, 26).addBox(4.0F, -2.0F, 7.0F, 1.0F, 1.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 3.0F, 5.0F, 0.0F, 1.5708F, -0.5236F));

        PartDefinition tail = root.addOrReplaceChild("tail", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, -1.0F, 5.0F, -0.2182F, 0.0F, 0.0F));

        tail.addOrReplaceChild("cube_r7", CubeListBuilder.create().texOffs(-1, 31).mirror().addBox(-0.5F, -3.0F, -12.0F, 1.0F, 0.0F, 7.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offsetAndRotation(0.0F, 4.948F, -3.7867F, 2.7053F, 0.0F, 3.1416F));

        tail.addOrReplaceChild("cube_r8", CubeListBuilder.create().texOffs(0, 31).mirror().addBox(0.0F, -3.0F, -11.0F, 1.0F, 0.0F, 6.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offsetAndRotation(0.0F, 4.948F, -3.7867F, 2.696F, 0.1974F, 3.0482F));

        tail.addOrReplaceChild("cube_r9", CubeListBuilder.create().texOffs(0, 31).mirror().addBox(0.0F, -3.0F, -11.0F, 1.0F, 0.0F, 6.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offsetAndRotation(0.0F, 4.948F, -3.7867F, 2.681F, 0.3152F, 2.989F));

        tail.addOrReplaceChild("cube_r10", CubeListBuilder.create().texOffs(-1, 31).mirror().addBox(0.0F, -3.0F, -12.0F, 1.0F, 0.0F, 7.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offsetAndRotation(0.0F, 4.948F, -3.7867F, 2.7042F, 0.0791F, 3.1231F));

        tail.addOrReplaceChild("cube_r11", CubeListBuilder.create().texOffs(0, 32).addBox(-1.0F, -3.0F, -11.0F, 1.0F, 0.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 4.948F, -3.7867F, 2.681F, -0.3152F, -2.989F));

        tail.addOrReplaceChild("cube_r12", CubeListBuilder.create().texOffs(0, 31).addBox(-1.0F, -3.0F, -11.0F, 1.0F, 0.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 4.948F, -3.7867F, 2.696F, -0.1974F, -3.0482F));

        tail.addOrReplaceChild("cube_r13", CubeListBuilder.create().texOffs(-1, 31).addBox(-0.5F, -3.0F, -12.0F, 1.0F, 0.0F, 7.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 4.948F, -3.7867F, 2.7053F, 0.0F, -3.1416F));

        tail.addOrReplaceChild("cube_r14", CubeListBuilder.create().texOffs(-1, 31).addBox(-1.0F, -3.0F, -12.0F, 1.0F, 0.0F, 7.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 4.948F, -3.7867F, 2.7042F, -0.0791F, -3.1231F));

        PartDefinition legs = root.addOrReplaceChild("legs", CubeListBuilder.create(), PartPose.offset(0.0F, 2.0F, 5.0F));

        legs.addOrReplaceChild("LegRight", CubeListBuilder.create().texOffs(0, 0).mirror().addBox(1.0F, 0.0F, -8.0F, 1.0F, 1.0F, 2.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offset(0.0F, 0.0F, 7.0F));

        legs.addOrReplaceChild("LegLeft", CubeListBuilder.create().texOffs(0, 0).addBox(-2.0F, 0.0F, -8.0F, 1.0F, 1.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 0.0F, 7.0F));

        return LayerDefinition.create(meshdefinition, 64, 64);
    }

    @Override
    public void setupAnim(BirdRenderState renderState) {
        super.setupAnim(renderState);
        if (renderState.perched) {
            tuck(rightWing, 1f);
            tuck(leftWing, -1f);
            return;
        }
        flapAnimation.apply(renderState.flyAnimationState, renderState.ageInTicks);
    }

    private static void tuck(ModelPart wing, float side) {
        wing.xRot += TUCK_X;
        wing.yRot += TUCK_Y * side;
        wing.zRot += TUCK_Z * side;
        wing.xScale = TUCK_SCALE;
        wing.yScale = TUCK_SCALE;
        wing.zScale = TUCK_SCALE;
    }
}
