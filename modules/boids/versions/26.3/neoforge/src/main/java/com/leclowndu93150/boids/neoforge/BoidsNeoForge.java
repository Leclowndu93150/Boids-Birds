package com.leclowndu93150.boids.neoforge;

import com.leclowndu93150.boids.Boids;
import com.leclowndu93150.boids.BoidsCommands;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;

@Mod(Boids.MOD_ID)
public class BoidsNeoForge {
    public BoidsNeoForge(ModContainer container) {
        Boids.loadConfig();

        NeoForge.EVENT_BUS.addListener(this::onServerAboutToStart);
        NeoForge.EVENT_BUS.addListener(this::onRegisterCommands);

        if (FMLEnvironment.getDist() == Dist.CLIENT) {
            BoidsNeoForgeClient.init(container);
        }
    }

    private void onServerAboutToStart(ServerAboutToStartEvent event) {
        Boids.loadConfig();
    }

    private void onRegisterCommands(RegisterCommandsEvent event) {
        BoidsCommands.register(event.getDispatcher());
    }
}
