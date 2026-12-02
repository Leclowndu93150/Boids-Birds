package com.leclowndu93150.birds.entities.bird;

import com.leclowndu93150.birds.Birds;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

public class BirdRenderer extends MobRenderer<Bird, BirdRenderState, BirdModel<Bird>> {
    private static final Identifier TEXTURE_LOCATION = Birds.id("textures/entity/bird/bird.png");

    public BirdRenderer(EntityRendererProvider.Context context) {
        super(context, new BirdModel<>(context.bakeLayer(BirdModel.LAYER_LOCATION)), 0.5f);
    }

    @Override
    public BirdRenderState createRenderState() {
        return new BirdRenderState();
    }

    @Override
    public Identifier getTextureLocation(BirdRenderState renderState) {
        return TEXTURE_LOCATION;
    }

    @Override
    public void extractRenderState(Bird bird, BirdRenderState renderState, float f) {
        super.extractRenderState(bird, renderState, f);
        renderState.flyAnimationState.copyFrom(bird.flyAnimationState);
        renderState.bank = Mth.lerp(f, bird.bankO, bird.bank);
        renderState.perched = bird.isPerched();
    }

    @Override
    protected void setupRotations(BirdRenderState state, PoseStack poseStack, float bodyRot, float entityScale) {
        super.setupRotations(state, poseStack, bodyRot, entityScale);
        if (state.perched) {
            return;
        }
        poseStack.mulPose(Axis.XP.rotationDegrees(-state.xRot));
        poseStack.mulPose(Axis.ZP.rotationDegrees(-state.bank));
    }
}
