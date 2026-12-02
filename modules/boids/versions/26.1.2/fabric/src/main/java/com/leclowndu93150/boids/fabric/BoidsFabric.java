package com.leclowndu93150.boids.fabric;

import com.leclowndu93150.boids.Boids;
import com.leclowndu93150.boids.BoidsCommands;
import com.leclowndu93150.boids.pilot.BoidsPilot;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

public class BoidsFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        Boids.loadConfig();

        ServerLifecycleEvents.SERVER_STARTING.register(server -> Boids.loadConfig());
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> BoidsCommands.register(dispatcher));

        if (BoidsPilot.ENABLED) {
            ServerLifecycleEvents.SERVER_STARTED.register(BoidsPilot::start);
            ServerTickEvents.END_SERVER_TICK.register(BoidsPilot::tick);
        }
    }
}
