package com.leclowndu93150.boids.fabric;

import com.leclowndu93150.boids.pilot.PilotClient;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;

public class BoidsFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        if (PilotClient.ENABLED) {
            ClientTickEvents.END_CLIENT_TICK.register(PilotClient::tick);
            ClientReceiveMessageEvents.GAME.register((message, overlay) -> PilotClient.onMessage(message));
            ClientPlayConnectionEvents.DISCONNECT.register((listener, client) -> PilotClient.disconnected(client));
        }
    }
}
