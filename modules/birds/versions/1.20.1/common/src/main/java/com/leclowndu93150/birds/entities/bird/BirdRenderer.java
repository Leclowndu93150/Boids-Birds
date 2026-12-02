package com.leclowndu93150.birds.entities.bird;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.NotNull;

public class BirdRenderer extends MobRenderer<Bird, BirdModel<Bird>> {
    private static final ResourceLocation TEXTURE_LOCATION = new ResourceLocation("birds", "textures/entity/bird/bird.png");

    public BirdRenderer(EntityRendererProvider.Context context) {
        super(context, new BirdModel<>(context.bakeLayer(BirdModel.LAYER_LOCATION)), 0.5f);
    }

    @Override
    protected void setupRotations(Bird bird, PoseStack poseStack, float ageInTicks, float rotationYaw, float partialTick) {
        super.setupRotations(bird, poseStack, ageInTicks, rotationYaw, partialTick);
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
