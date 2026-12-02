package com.leclowndu93150.boids.config;

import dev.isxander.yacl3.config.v2.api.ConfigClassHandler;
import dev.isxander.yacl3.config.v2.api.SerialEntry;
import dev.isxander.yacl3.config.v2.api.serializer.GsonConfigSerializerBuilder;
import net.minecraft.resources.ResourceLocation;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class BoidsConfig {
    public static final int CURRENT_VERSION = 2;
    private static final int LEGACY_VERSION = 1;

    public static final ConfigClassHandler<BoidsConfig> HANDLER = ConfigClassHandler.createBuilder(BoidsConfig.class)
        .id(ResourceLocation.fromNamespaceAndPath("boids", "config"))
        .serializer(config -> GsonConfigSerializerBuilder.create(config)
            .setPath(getConfigPath())
            .setJson5(true)
            .build())
        .build();

    @SerialEntry(comment = "Used to upgrade this file between mod versions. Do not edit.")
    public int configVersion = LEGACY_VERSION;

    @SerialEntry public float separationInfluence = 1.5f;
    @SerialEntry public float separationRange = 1.6f;
    @SerialEntry public float separationAngle = 180f;

    @SerialEntry public float alignmentInfluence = 1.0f;
    @SerialEntry public float alignmentAngle = 135f;

    @SerialEntry public float cohesionInfluence = 0.7f;
    @SerialEntry public float cohesionAngle = 135f;

    @SerialEntry(comment = "Minimum and maximum cruising speed in blocks per tick.")
    public float minSpeed = 0.05f;
    @SerialEntry public float maxSpeed = 0.2f;
    @SerialEntry(comment = "Maximum turning speed in degrees per tick. Lower values give smoother, wider turns.")
    public float turnRate = 9f;

    @SerialEntry(comment = "How strongly boids meander on their own.")
    public float randomness = 0.25f;

    @SerialEntry(comment = "How far (in blocks) a boid looks for flockmates of the same type.")
    public float neighborRange = 8f;
    @SerialEntry(comment = "Number of nearest flockmates each boid follows. Real flocks track around 7.")
    public int maxNeighbors = 7;

    @SerialEntry(comment = "Boids scatter away from threats, nearby players they can see and whatever hurt them. Panic spreads to nearby flockmates.")
    public boolean fleeFromThreats = true;
    @SerialEntry public float fleeRange = 6f;
    @SerialEntry public float fleeInfluence = 3.0f;
    @SerialEntry public float fleeSpeedMultiplier = 1.8f;
    @SerialEntry(comment = "Mobs that boids flee from, in the same format as includedEntities. The default tag covers dolphins, axolotls, guardians and drowned.")
    public List<String> threatEntities = new ArrayList<>(List.of("#boids:fish_predators"));

    @SerialEntry(comment = "How strongly boids steer around terrain they see ahead and keep away from the surface and floor. 0 disables it.")
    public float obstacleAvoidance = 2.5f;

    @SerialEntry(comment = "Vanilla salmon, cod and tropical fish.")
    public boolean includeDefaultFish = true;
    @SerialEntry(comment = "Water mobs from other mods whose name looks like a fish (e.g. aquaculture:atlantic_cod).")
    public boolean includeModdedFish = true;
    @SerialEntry(comment = "Extra mobs to simulate. Accepts ids (minecraft:silverfish), wildcards (aquaculture:*, *_fish) and entity tags (#minecraft:aquatic). Entries without a namespace match any mod.")
    public List<String> includedEntities = new ArrayList<>();
    @SerialEntry(comment = "Mobs that are never simulated. Same format as includedEntities, and wins over it.")
    public List<String> excludeEntities = new ArrayList<>();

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
            includedEntities = qualifyLegacyIds(includedEntities);
            excludeEntities = qualifyLegacyIds(excludeEntities);

            var defaults = new BoidsConfig();
            separationInfluence = rescale(separationInfluence, 0.6f, defaults.separationInfluence);
            separationRange = rescale(separationRange, 2.5f, defaults.separationRange);
            alignmentInfluence = rescale(alignmentInfluence, 0.4f, defaults.alignmentInfluence);
            cohesionInfluence = rescale(cohesionInfluence, 0.4f, defaults.cohesionInfluence);
            randomness = rescale(randomness, 0.005f, defaults.randomness);
            minSpeed = rescale(minSpeed, 0.2f, defaults.minSpeed);
            maxSpeed = rescale(maxSpeed, 0.3f, defaults.maxSpeed);
            separationAngle = replaceDefault(separationAngle, 70f, defaults.separationAngle);
            alignmentAngle = replaceDefault(alignmentAngle, 100f, defaults.alignmentAngle);
            cohesionAngle = replaceDefault(cohesionAngle, 70f, defaults.cohesionAngle);
        }
    }

    private static float rescale(float value, float oldDefault, float newDefault) {
        return oldDefault == 0 ? newDefault : value / oldDefault * newDefault;
    }

    private static float replaceDefault(float value, float oldDefault, float newDefault) {
        return value == oldDefault ? newDefault : value;
    }

    private static List<String> qualifyLegacyIds(List<String> entries) {
        var qualified = new ArrayList<String>();
        for (String entry : entries) {
            var trimmed = entry.trim();
            var isPlainId = !trimmed.isEmpty() && !trimmed.contains(":") && !trimmed.startsWith("#") && !trimmed.contains("*");
            qualified.add(isPlainId ? "minecraft:" + trimmed : trimmed);
        }
        return qualified;
    }

    private static Path getConfigPath() {
        return Path.of("config", "boids.json5");
    }
}
