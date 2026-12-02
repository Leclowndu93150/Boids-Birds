package com.leclowndu93150.boids.goals;

import com.leclowndu93150.boids.BoidsSimulation;
import com.leclowndu93150.boids.NearbyMobTracker;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;

import java.util.function.Supplier;

public class BoidGoal extends Goal {
    private final Supplier<BoidsSimulation> simulation;
    private final Mob mob;
    private final NearbyMobTracker nearbyMobs;

    public BoidGoal(Mob mob, Supplier<BoidsSimulation> simulation) {
        this.mob = mob;
        this.simulation = simulation;
        this.nearbyMobs = new NearbyMobTracker(mob);
    }

    public BoidGoal(Mob mob, BoidsSimulation simulation) {
        this(mob, () -> simulation);
    }

    @Deprecated
    public BoidGoal(Mob mob, float separationInfluence, float separationRange, float alignmentInfluence, float cohesionInfluence) {
        this(mob, new BoidsSimulation(
            separationInfluence,
            separationRange,
            Float.NEGATIVE_INFINITY,
            alignmentInfluence,
            Float.NEGATIVE_INFINITY,
            cohesionInfluence,
            Float.NEGATIVE_INFINITY,
            0.04f
        ));
    }

    @Override
    public boolean canUse() {
        return true;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        mob.addDeltaMovement(simulation.get().apply(mob, nearbyMobs.tick()));
    }
}
