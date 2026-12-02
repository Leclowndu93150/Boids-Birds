package com.leclowndu93150.birds.neoforge;

import com.leclowndu93150.birds.config.BirdsConfig;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.neoforged.neoforge.common.world.BiomeModifier;
import net.neoforged.neoforge.common.world.ModifiableBiomeInfo;

public record BirdSpawnsBiomeModifier(HolderSet<Biome> biomes) implements BiomeModifier {
    public static final MapCodec<BirdSpawnsBiomeModifier> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
        Biome.LIST_CODEC.fieldOf("biomes").forGetter(BirdSpawnsBiomeModifier::biomes)
    ).apply(instance, BirdSpawnsBiomeModifier::new));

    @Override
    public void modify(Holder<Biome> biome, Phase phase, ModifiableBiomeInfo.BiomeInfo.Builder builder) {
        var config = BirdsConfig.HANDLER.instance();
        if (phase != Phase.ADD || config.spawnWeight <= 0 || !biomes.contains(biome)) {
            return;
        }

        builder.getMobSpawnSettings().addSpawn(
            MobCategory.AMBIENT,
            config.spawnWeight,
            new MobSpawnSettings.SpawnerData(BirdsNeoForge.BIRD.get(), config.spawnGroupMin(), config.spawnGroupMax())
        );
    }

    @Override
    public MapCodec<? extends BiomeModifier> codec() {
        return BirdsNeoForge.BIRD_SPAWNS.get();
    }
}
