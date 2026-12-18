package com.leclowndu93150.birds.fabric;

import com.leclowndu93150.birds.Birds;
import com.leclowndu93150.birds.entities.bird.Bird;
import com.leclowndu93150.birds.entities.bird.BirdModel;
import com.leclowndu93150.birds.entities.bird.BirdRenderer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;

public class BirdsFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        EntityRendererProvider<Bird> renderer = BirdRenderer::new;
        Registry.register(BuiltInClientRegistries.ENTITY_RENDERER, ResourceKey.create(ClientRegistries.ENTITY_RENDERER, Birds.id("bird")), renderer);
        ModelLayerRegistry.registerModelLayer(BirdModel.LAYER_LOCATION, BirdModel::createBodyLayer);
    }
}
