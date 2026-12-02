package com.leclowndu93150.birds.config;

import dev.isxander.yacl3.config.v2.api.ConfigClassHandler;
import dev.isxander.yacl3.config.v2.api.SerialEntry;
import dev.isxander.yacl3.config.v2.api.serializer.GsonConfigSerializerBuilder;
import net.minecraft.resources.ResourceLocation;

import java.nio.file.Files;
import java.nio.file.Path;

public class BirdsConfig {
    public static final int CURRENT_VERSION = 3;
    private static final int LEGACY_VERSION = 1;

    public static final ConfigClassHandler<BirdsConfig> HANDLER = ConfigClassHandler.createBuilder(BirdsConfig.class)
        .id(ResourceLocation.fromNamespaceAndPath("birds", "config"))
        .serializer(config -> GsonConfigSerializerBuilder.create(config)
            .setPath(getConfigPath())
            .setJson5(true)
            .build())
        .build();

    @SerialEntry(comment = "Used to upgrade this file between mod versions. Do not edit.")
    public int configVersion = LEGACY_VERSION;

    @SerialEntry(comment = "Lowest height above the terrain birds fly at.")
    public float heightOffset = 8f;
    @SerialEntry(comment = "How far above the lowest height birds may climb.")
    public float heightRange = 120f;

    @SerialEntry public float separationInfluence = 1.5f;
    @SerialEntry public float separationRange = 2.5f;
    @SerialEntry public float alignmentInfluence = 1.0f;
    @SerialEntry public float cohesionInfluence = 1.2f;

    @SerialEntry(comment = "Minimum and maximum cruising speed in blocks per tick.")
    public float minSpeed = 0.25f;
    @SerialEntry public float maxSpeed = 0.55f;
    @SerialEntry(comment = "Maximum turning speed in degrees per tick.")
    public float turnRate = 6f;

    @SerialEntry(comment = "Birds scatter away from nearby players they can see and from whatever hurt them.")
    public boolean fleeFromThreats = true;
    @SerialEntry public float fleeRange = 10f;
    @SerialEntry public float fleeInfluence = 3.0f;

    @SerialEntry(comment = "Spawn settings apply to worlds loaded after the change. A weight of 0 disables natural spawning.")
    public int spawnWeight = 50;
    @SerialEntry public int spawnMinGroup = 7;
    @SerialEntry public int spawnMaxGroup = 10;

    public static boolean load() {
        var existed = Files.exists(getConfigPath());
        if (!HANDLER.load()) {
            return false;
        }

        var config = HANDLER.instance();
        if (config.configVersion < CURRENT_VERSION) {
            if (existed) {
                config.migrate();
            }
            config.configVersion = CURRENT_VERSION;
            HANDLER.save();
        }
        return true;
    }

    private void migrate() {
        if (configVersion < 2) {
            var defaults = new BirdsConfig();
            separationInfluence = rescale(separationInfluence, 0.1f, defaults.separationInfluence);
            separationRange = rescale(separationRange, 2f, defaults.separationRange);
            alignmentInfluence = rescale(alignmentInfluence, 0.4f, defaults.alignmentInfluence);
            cohesionInfluence = rescale(cohesionInfluence, 0.04f, defaults.cohesionInfluence);
            minSpeed = rescale(minSpeed, 0.3f, defaults.minSpeed);
            maxSpeed = rescale(maxSpeed, 0.7f, defaults.maxSpeed);
        }
        if (configVersion < 3 && heightOffset == 15f) {
            heightOffset = new BirdsConfig().heightOffset;
        }
    }

    private static float rescale(float value, float oldDefault, float newDefault) {
        return value / oldDefault * newDefault;
    }

    public int spawnGroupMin() {
        return Math.max(1, spawnMinGroup);
    }

    public int spawnGroupMax() {
        return Math.max(spawnGroupMin(), spawnMaxGroup);
    }

    private static Path getConfigPath() {
        return Path.of("config", "birds.json5");
    }
}
