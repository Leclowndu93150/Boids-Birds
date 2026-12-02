package com.leclowndu93150.boids.pilot;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;

import java.util.List;
import java.util.function.Consumer;

public record PilotScenario(
    String name,
    int x0,
    int z0,
    int sizeX,
    int sizeZ,
    int baseY,
    int topY,
    Consumer<PilotTerrain> terrain,
    List<Spawn> spawns
) {
    public record Spawn(EntityType<? extends Mob> type, int count) {}

    public boolean contains(double x, double z) {
        return x >= x0 - 1 && z >= z0 - 1 && x <= x0 + sizeX + 1 && z <= z0 + sizeZ + 1;
    }
}
