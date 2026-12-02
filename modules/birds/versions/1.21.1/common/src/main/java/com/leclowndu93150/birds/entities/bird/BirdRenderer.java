package com.leclowndu93150.birds.entities.bird;

import com.leclowndu93150.birds.Birds;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.NotNull;

public class BirdRenderer extends MobRenderer<Bird, BirdModel<Bird>> {
    private static final ResourceLocation TEXTURE_LOCATION = Birds.id("textures/entity/bird/bird.png");

    public BirdRenderer(EntityRendererProvider.Context context) {
        super(context, new BirdModel<>(context.bakeLayer(BirdModel.LAYER_LOCATION)), 0.5f);
    }

    @Override
    protected void setupRotations(Bird bird, PoseStack poseStack, float bob, float yBodyRot, float partialTick, float scale) {
        super.setupRotations(bird, poseStack, bob, yBodyRot, partialTick, scale);
        if (bird.isPerched()) {
            return;
        }
        poseStack.mulPose(Axis.XP.rotationDegrees(-Mth.lerp(partialTick, bird.xRotO, bird.getXRot())));
        poseStack.mulPose(Axis.ZP.rotationDegrees(-Mth.lerp(partialTick, bird.bankO, bird.bank)));
    }

    @Override
    public @NotNull ResourceLocation getTextureLocation(Bird entity) {
        return TEXTURE_LOCATION;
    }
}
