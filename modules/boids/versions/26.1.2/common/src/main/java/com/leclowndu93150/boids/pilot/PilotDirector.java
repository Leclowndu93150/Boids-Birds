package com.leclowndu93150.boids.pilot;

import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public final class PilotDirector {
    public static final String VISIT_PREFIX = "pilot-visit ";

    private final ServerLevel level;
    private final List<Visit> visits = new ArrayList<>();
    private int index = -1;
    private int visitTick;

    public PilotDirector(ServerLevel level) {
        this.level = level;
    }

    public void visit(PilotScenario scenario, double height, int ticks) {
        visits.add(new Visit(scenario, height, ticks));
    }

    public boolean finished() {
        return index >= visits.size();
    }

    public void tick(MinecraftServer server) {
        var players = server.getPlayerList().getPlayers();
        if (players.isEmpty() || finished()) {
            return;
        }
        if (index >= 0 && ++visitTick < visits.get(index).ticks()) {
            return;
        }
        index++;
        visitTick = 0;
        if (finished()) {
            return;
        }
        var visit = visits.get(index);
        var scenario = visit.scenario();
        var x = scenario.x0() + scenario.sizeX() / 2.0;
        var z = scenario.z0() + scenario.sizeZ() / 2.0;
        for (ServerPlayer player : players) {
            player.setGameMode(GameType.SPECTATOR);
            player.teleportTo(level, x, scenario.topY() + visit.height(), z, Set.of(), 0f, 90f, false);
            player.sendSystemMessage(Component.literal(VISIT_PREFIX + scenario.name()));
        }
    }

    private record Visit(PilotScenario scenario, double height, int ticks) {
    }
}
