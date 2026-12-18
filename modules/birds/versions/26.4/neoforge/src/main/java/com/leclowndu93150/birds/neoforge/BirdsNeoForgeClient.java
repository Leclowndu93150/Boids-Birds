package com.leclowndu93150.birds.neoforge;

import com.leclowndu93150.birds.Birds;
import com.leclowndu93150.birds.config.BirdsConfigScreen;
import com.leclowndu93150.birds.entities.bird.BirdModel;
import com.leclowndu93150.birds.entities.bird.BirdRenderer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.client.registries.DependentDeferredRegister;

public final class BirdsNeoForgeClient {
    private BirdsNeoForgeClient() {}

    public static void init(IEventBus modBus, ModContainer container) {
        container.registerExtensionPoint(
            IConfigScreenFactory.class,
            (c, parent) -> BirdsConfigScreen.create(parent)
        );

        var renderers = DependentDeferredRegister.createEntityRenderers(Birds.MOD_ID);
        renderers.registerRenderer(BirdsNeoForge.BIRD, BirdRenderer::new);
        renderers.register(modBus);
        modBus.addListener(BirdsNeoForgeClient::onRegisterLayerDefinitions);
    }

    private static void onRegisterLayerDefinitions(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(BirdModel.LAYER_LOCATION, BirdModel::createBodyLayer);
    }
}
