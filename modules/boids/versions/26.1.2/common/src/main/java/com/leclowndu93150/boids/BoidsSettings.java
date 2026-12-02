package com.leclowndu93150.boids;

import com.leclowndu93150.boids.config.BoidsConfig;

public record BoidsSettings(
    float separationInfluence,
    float separationRange,
    float separationAngle,
    float alignmentInfluence,
    float alignmentAngle,
    float cohesionInfluence,
    float cohesionAngle,
    float randomness,
    float minSpeed,
    float maxSpeed,
    float turnRate,
    float neighborRange,
    int maxNeighbors,
    boolean fleeFromThreats,
    float fleeRange,
    float fleeInfluence,
    float fleeSpeedMultiplier,
    float obstacleAvoidance,
    EntityMatcher threats
) {
    public static BoidsSettings from(BoidsConfig config) {
        return new BoidsSettings(
            config.separationInfluence,
            config.separationRange,
            BoidsSimulation.degrees(config.separationAngle),
            config.alignmentInfluence,
            BoidsSimulation.degrees(config.alignmentAngle),
            config.cohesionInfluence,
            BoidsSimulation.degrees(config.cohesionAngle),
            config.randomness,
            config.minSpeed,
            Math.max(config.minSpeed, config.maxSpeed),
            config.turnRate,
            config.neighborRange,
            Math.max(1, config.maxNeighbors),
            config.fleeFromThreats,
            config.fleeRange,
            config.fleeInfluence,
            config.fleeSpeedMultiplier,
            config.obstacleAvoidance,
            new EntityMatcher(config.threatEntities)
        );
    }
}
