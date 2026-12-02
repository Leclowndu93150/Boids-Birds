package com.leclowndu93150.birds;

import com.leclowndu93150.birds.config.BirdsConfig;
import com.leclowndu93150.boids.BoidsSettings;
import com.leclowndu93150.boids.BoidsSimulation;
import com.leclowndu93150.boids.EntityMatcher;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;

import java.util.List;

public class Birds {
    public static final String MOD_ID = "birds";

    public static EntityType<?> BIRD;
    public static Item BIRD_ITEM;

    private static volatile BoidsSettings settings = settingsFrom(new BirdsConfig());

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }

    public static boolean loadConfig() {
        var loaded = BirdsConfig.load();
        applyConfig();
        return loaded;
    }

    public static void applyConfig() {
        settings = settingsFrom(BirdsConfig.HANDLER.instance());
    }

    public static BoidsSettings settings() {
        return settings;
    }

    private static BoidsSettings settingsFrom(BirdsConfig config) {
        return new BoidsSettings(
            config.separationInfluence,
            config.separationRange,
            BoidsSimulation.degrees(180f),
            config.alignmentInfluence,
            BoidsSimulation.degrees(150f),
            config.cohesionInfluence,
            BoidsSimulation.degrees(150f),
            0.3f,
            config.minSpeed,
            Math.max(config.minSpeed, config.maxSpeed),
            config.turnRate,
            12f,
            7,
            config.fleeFromThreats,
            config.fleeRange,
            config.fleeInfluence,
            1.5f,
            2.0f,
            new EntityMatcher(List.of("#birds:bird_predators"))
        );
    }
}
