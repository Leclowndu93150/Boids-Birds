package com.leclowndu93150.boids.config;

import com.leclowndu93150.boids.Boids;
import dev.isxander.yacl3.api.ConfigCategory;
import dev.isxander.yacl3.api.LabelOption;
import dev.isxander.yacl3.api.ListOption;
import dev.isxander.yacl3.api.Option;
import dev.isxander.yacl3.api.OptionDescription;
import dev.isxander.yacl3.api.YetAnotherConfigLib;
import dev.isxander.yacl3.api.controller.FloatSliderControllerBuilder;
import dev.isxander.yacl3.api.controller.IntegerSliderControllerBuilder;
import dev.isxander.yacl3.api.controller.StringControllerBuilder;
import dev.isxander.yacl3.api.controller.TickBoxControllerBuilder;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

public class BoidsConfigScreen {
    public static Screen create(Screen parent) {
        var defaults = new BoidsConfig();
        var config = BoidsConfig.HANDLER.instance();

        return YetAnotherConfigLib.createBuilder()
            .title(Component.translatable("boids.config.title"))
            .category(ConfigCategory.createBuilder()
                .name(Component.translatable("boids.config.category.simulation"))
                .option(LabelOption.create(Component.translatable("boids.config.server_note")))
                .option(floatSlider("separation_influence", 0f, 5f, 0.05f,
                    defaults.separationInfluence, () -> config.separationInfluence, v -> config.separationInfluence = v))
                .option(floatSlider("separation_range", 0.5f, 6f, 0.1f,
                    defaults.separationRange, () -> config.separationRange, v -> config.separationRange = v))
                .option(floatSlider("separation_angle", 0f, 180f, 1f,
                    defaults.separationAngle, () -> config.separationAngle, v -> config.separationAngle = v))
                .option(floatSlider("alignment_influence", 0f, 5f, 0.05f,
                    defaults.alignmentInfluence, () -> config.alignmentInfluence, v -> config.alignmentInfluence = v))
                .option(floatSlider("alignment_angle", 0f, 180f, 1f,
                    defaults.alignmentAngle, () -> config.alignmentAngle, v -> config.alignmentAngle = v))
                .option(floatSlider("cohesion_influence", 0f, 5f, 0.05f,
                    defaults.cohesionInfluence, () -> config.cohesionInfluence, v -> config.cohesionInfluence = v))
                .option(floatSlider("cohesion_angle", 0f, 180f, 1f,
                    defaults.cohesionAngle, () -> config.cohesionAngle, v -> config.cohesionAngle = v))
                .option(floatSlider("randomness", 0f, 2f, 0.01f,
                    defaults.randomness, () -> config.randomness, v -> config.randomness = v))
                .option(floatSlider("neighbor_range", 2f, 16f, 0.5f,
                    defaults.neighborRange, () -> config.neighborRange, v -> config.neighborRange = v))
                .option(intSlider("max_neighbors", 1, 32, 1,
                    defaults.maxNeighbors, () -> config.maxNeighbors, v -> config.maxNeighbors = v))
                .build())
            .category(ConfigCategory.createBuilder()
                .name(Component.translatable("boids.config.category.speed"))
                .option(floatSlider("min_speed", 0f, 1f, 0.01f,
                    defaults.minSpeed, () -> config.minSpeed, v -> config.minSpeed = v))
                .option(floatSlider("max_speed", 0f, 1f, 0.01f,
                    defaults.maxSpeed, () -> config.maxSpeed, v -> config.maxSpeed = v))
                .option(floatSlider("turn_rate", 1f, 45f, 0.5f,
                    defaults.turnRate, () -> config.turnRate, v -> config.turnRate = v))
                .build())
            .category(ConfigCategory.createBuilder()
                .name(Component.translatable("boids.config.category.behavior"))
                .option(tickBox("flee_from_threats",
                    defaults.fleeFromThreats, () -> config.fleeFromThreats, v -> config.fleeFromThreats = v))
                .option(floatSlider("flee_range", 1f, 16f, 0.5f,
                    defaults.fleeRange, () -> config.fleeRange, v -> config.fleeRange = v))
                .option(floatSlider("flee_influence", 0f, 10f, 0.1f,
                    defaults.fleeInfluence, () -> config.fleeInfluence, v -> config.fleeInfluence = v))
                .option(floatSlider("flee_speed_multiplier", 1f, 3f, 0.05f,
                    defaults.fleeSpeedMultiplier, () -> config.fleeSpeedMultiplier, v -> config.fleeSpeedMultiplier = v))
                .option(floatSlider("obstacle_avoidance", 0f, 10f, 0.1f,
                    defaults.obstacleAvoidance, () -> config.obstacleAvoidance, v -> config.obstacleAvoidance = v))
                .group(entityList("threat_entities",
                    defaults.threatEntities, () -> config.threatEntities, v -> config.threatEntities = v))
                .build())
            .category(ConfigCategory.createBuilder()
                .name(Component.translatable("boids.config.category.entities"))
                .option(tickBox("include_default_fish",
                    defaults.includeDefaultFish, () -> config.includeDefaultFish, v -> config.includeDefaultFish = v))
                .option(tickBox("include_modded_fish",
                    defaults.includeModdedFish, () -> config.includeModdedFish, v -> config.includeModdedFish = v))
                .group(entityList("included_entities",
                    defaults.includedEntities, () -> config.includedEntities, v -> config.includedEntities = v))
                .group(entityList("exclude_entities",
                    defaults.excludeEntities, () -> config.excludeEntities, v -> config.excludeEntities = v))
                .build())
            .save(() -> {
                BoidsConfig.HANDLER.save();
                Boids.applyConfig();
            })
            .build()
            .generateScreen(parent);
    }

    private static Option<Float> floatSlider(String key, float min, float max, float step,
                                             float defaultVal, Supplier<Float> getter,
                                             Consumer<Float> setter) {
        return Option.<Float>createBuilder()
            .name(Component.translatable("boids.config." + key))
            .description(OptionDescription.of(Component.translatable("boids.config." + key + ".desc")))
            .controller(opt -> FloatSliderControllerBuilder.create(opt).range(min, max).step(step))
            .binding(defaultVal, getter, setter)
            .build();
    }

    private static Option<Integer> intSlider(String key, int min, int max, int step,
                                             int defaultVal, Supplier<Integer> getter,
                                             Consumer<Integer> setter) {
        return Option.<Integer>createBuilder()
            .name(Component.translatable("boids.config." + key))
            .description(OptionDescription.of(Component.translatable("boids.config." + key + ".desc")))
            .controller(opt -> IntegerSliderControllerBuilder.create(opt).range(min, max).step(step))
            .binding(defaultVal, getter, setter)
            .build();
    }

    private static Option<Boolean> tickBox(String key, boolean defaultVal, Supplier<Boolean> getter,
                                           Consumer<Boolean> setter) {
        return Option.<Boolean>createBuilder()
            .name(Component.translatable("boids.config." + key))
            .description(OptionDescription.of(Component.translatable("boids.config." + key + ".desc")))
            .controller(TickBoxControllerBuilder::create)
            .binding(defaultVal, getter, setter)
            .build();
    }

    private static ListOption<String> entityList(String key, List<String> defaultVal, Supplier<List<String>> getter,
                                                 Consumer<List<String>> setter) {
        return ListOption.<String>createBuilder()
            .name(Component.translatable("boids.config." + key))
            .description(OptionDescription.of(Component.translatable("boids.config." + key + ".desc")))
            .binding(defaultVal, getter, setter)
            .controller(StringControllerBuilder::create)
            .initial("")
            .build();
    }
}
