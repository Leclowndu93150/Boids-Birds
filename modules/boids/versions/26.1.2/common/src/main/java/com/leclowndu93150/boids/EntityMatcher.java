package com.leclowndu93150.boids;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

public final class EntityMatcher {
    private final List<Pattern> ids = new ArrayList<>();
    private final List<TagKey<EntityType<?>>> tags = new ArrayList<>();
    private final Map<EntityType<?>, Boolean> idMatches = new ConcurrentHashMap<>();

    public EntityMatcher(List<String> entries) {
        for (String raw : entries) {
            var entry = raw.trim().toLowerCase(Locale.ROOT);
            if (entry.startsWith("#")) {
                var tagId = Identifier.tryParse(entry.substring(1));
                if (tagId != null) {
                    tags.add(TagKey.create(Registries.ENTITY_TYPE, tagId));
                }
            } else if (!entry.isEmpty()) {
                ids.add(wildcard(entry));
            }
        }
    }

    public boolean isEmpty() {
        return ids.isEmpty() && tags.isEmpty();
    }

    public boolean matches(EntityType<?> type) {
        return idMatches.computeIfAbsent(type, this::matchesId) || matchesTag(type);
    }

    public static Pattern wildcard(String entry) {
        var target = entry.contains(":") ? entry : "*:" + entry;
        return Pattern.compile(Arrays.stream(target.split("\\*", -1))
            .map(Pattern::quote)
            .collect(Collectors.joining(".*")));
    }

    public static boolean matchesAny(List<Pattern> patterns, String id) {
        for (Pattern pattern : patterns) {
            if (pattern.matcher(id).matches()) {
                return true;
            }
        }
        return false;
    }

    private boolean matchesId(EntityType<?> type) {
        return matchesAny(ids, BuiltInRegistries.ENTITY_TYPE.getKey(type).toString());
    }

    private boolean matchesTag(EntityType<?> type) {
        for (TagKey<EntityType<?>> tag : tags) {
            if (type.builtInRegistryHolder().is(tag)) {
                return true;
            }
        }
        return false;
    }
}
