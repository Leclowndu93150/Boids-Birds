package com.leclowndu93150.birds.forge;

import com.leclowndu93150.birds.config.BirdsConfig;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraftforge.common.world.BiomeModifier;
import net.minecraftforge.common.world.ModifiableBiomeInfo;

public record BirdSpawnsBiomeModifier(HolderSet<Biome> biomes) implements BiomeModifier {
    public static final Codec<BirdSpawnsBiomeModifier> CODEC = RecordCodecBuilder.create(instance -> instance.group(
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
            new MobSpawnSettings.SpawnerData(BirdsForge.BIRD.get(), config.spawnWeight, config.spawnGroupMin(), config.spawnGroupMax())
        );
    }

    @Override
    public Codec<? extends BiomeModifier> codec() {
        return BirdsForge.BIRD_SPAWNS.get();
    }
}
