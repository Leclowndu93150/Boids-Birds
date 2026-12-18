package com.leclowndu93150.boids;

import com.leclowndu93150.boids.config.BoidsConfig;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.fish.WaterAnimal;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;
import java.util.stream.Stream;

public final class EntityFilter {
    private static final Set<EntityType<?>> DEFAULT_FISH = Set.of(
        EntityTypes.SALMON,
        EntityTypes.COD,
        EntityTypes.TROPICAL_FISH
    );

    private static final List<Pattern> FISH_NAMES = Stream.of(
        "*cod",
        "*salmon",
        "*trout",
        "*bass",
        "*carp",
        "*catfish",
        "*perch",
        "*pike",
        "*walleye",
        "*bluegill",
        "*crappie",
        "*sturgeon",
        "*gar",
        "*minnow",
        "*herring",
        "*anchovy",
        "*sardine",
        "*mackerel",
        "*tuna",
        "*swordfish",
        "*marlin",
        "*halibut",
        "*flounder",
        "*sole",
        "*plaice",
        "*pollock",
        "*haddock",
        "*grouper",
        "*snapper",
        "*barracuda",
        "*tilapia",
        "*piranha",
        "*arapaima",
        "*coelacanth",
        "*anglerfish",
        "*pufferfish",
        "*blowfish",
        "*clownfish",
        "*fish",
        "*muskellunge",
        "*tambaqui",
        "*boulti",
        "*bayad",
        "*capitaine",
        "*synodontis",
        "*shrooma"
    ).map(EntityMatcher::wildcard).toList();

    private static final List<Pattern> NOT_FISH = Stream.of(
        "*jellyfish",
        "*crayfish",
        "*starfish",
        "*shellfish"
    ).map(EntityMatcher::wildcard).toList();

    private final boolean includeDefaultFish;
    private final boolean includeModdedFish;
    private final EntityMatcher included;
    private final EntityMatcher excluded;
    private final Map<EntityType<?>, Match> matches = new ConcurrentHashMap<>();

    public EntityFilter(BoidsConfig config) {
        this.includeDefaultFish = config.includeDefaultFish;
        this.includeModdedFish = config.includeModdedFish;
        this.included = new EntityMatcher(config.includedEntities);
        this.excluded = new EntityMatcher(config.excludeEntities);
    }

    public boolean test(Mob mob) {
        var type = mob.getType();

        if (excluded.matches(type)) {
            return false;
        }
        if (included.matches(type)) {
            return true;
        }

        var match = matches.computeIfAbsent(type, this::match);
        if (match == Match.MODDED_FISH) {
            return mob instanceof WaterAnimal;
        }
        return match == Match.DEFAULT_FISH;
    }

    private Match match(EntityType<?> type) {
        var id = BuiltInRegistries.ENTITY_TYPE.getKey(type).toString();

        if (includeDefaultFish && DEFAULT_FISH.contains(type)) {
            return Match.DEFAULT_FISH;
        }
        if (includeModdedFish && !id.startsWith("minecraft:") && EntityMatcher.matchesAny(FISH_NAMES, id) && !EntityMatcher.matchesAny(NOT_FISH, id)) {
            return Match.MODDED_FISH;
        }
        return Match.NONE;
    }

    private enum Match {
        DEFAULT_FISH,
        MODDED_FISH,
        NONE
    }
}
