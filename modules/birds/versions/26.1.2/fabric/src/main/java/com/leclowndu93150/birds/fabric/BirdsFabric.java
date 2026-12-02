package com.leclowndu93150.birds.fabric;

import com.leclowndu93150.birds.Birds;
import com.leclowndu93150.birds.BirdsCommands;
import com.leclowndu93150.birds.config.BirdsConfig;
import com.leclowndu93150.birds.entities.bird.Bird;
import com.leclowndu93150.birds.pilot.BirdsPilot;
import com.leclowndu93150.birds.registry.BirdsSoundEvents;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.biome.v1.ModificationPhase;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.levelgen.Heightmap;

public class BirdsFabric implements ModInitializer {
    public static final TagKey<Biome> SPAWNS_BIRDS = TagKey.create(Registries.BIOME, Birds.id("spawns_birds"));

    @Override
    public void onInitialize() {
        Birds.loadConfig();

        ServerLifecycleEvents.SERVER_STARTING.register(server -> Birds.loadConfig());
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> BirdsCommands.register(dispatcher));

        if (BirdsPilot.ENABLED) {
            ServerLifecycleEvents.SERVER_STARTED.register(BirdsPilot::start);
            ServerTickEvents.END_SERVER_TICK.register(BirdsPilot::tick);
        }

        EntityType<Bird> birdType = Registry.register(
            BuiltInRegistries.ENTITY_TYPE,
            Birds.id("bird"),
            EntityType.Builder.of(Bird::new, MobCategory.AMBIENT).sized(1.5f, 0.6f).clientTrackingRange(16).build(ResourceKey.create(Registries.ENTITY_TYPE, Birds.id("bird")))
        );
        Birds.BIRD = birdType;

        FabricDefaultAttributeRegistry.register(birdType, Bird.createMobAttributes());

        ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, Birds.id("bird_spawn_egg"));
        Item birdItem = new SpawnEggItem(new Item.Properties().setId(itemKey).spawnEgg(birdType));
        Registry.register(BuiltInRegistries.ITEM, itemKey.identifier(), birdItem);
        Birds.BIRD_ITEM = birdItem;

        BiomeModifications.create(Birds.id("bird_spawns")).add(ModificationPhase.ADDITIONS, BiomeSelectors.tag(SPAWNS_BIRDS), context -> {
            var config = BirdsConfig.HANDLER.instance();
            if (config.spawnWeight > 0) {
                context.getMobSpawnSettings().addSpawn(MobCategory.AMBIENT, new MobSpawnSettings.SpawnerData(birdType, config.spawnGroupMin(), config.spawnGroupMax()), config.spawnWeight);
            }
        });
        SpawnPlacements.register(birdType, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING, Bird::checkBirdSpawnRule);

        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.SPAWN_EGGS).register(content -> {
            content.accept(birdItem);
        });

        CreativeModeTab birdsTab = FabricCreativeModeTab.builder()
            .icon(() -> new ItemStack(birdItem))
            .displayItems((context, entries) -> {
                entries.accept(birdItem);
            })
            .title(Component.translatable("itemGroup.birds.birds"))
            .build();
        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, Birds.id("birds"), birdsTab);

        registerSoundEvent(BirdsSoundEvents.BIRD_HURT);
        registerSoundEvent(BirdsSoundEvents.BIRD_DEATH);
        registerSoundEvent(BirdsSoundEvents.BIRD_FLAP);
    }

    private static void registerSoundEvent(SoundEvent soundEvent) {
        Registry.register(BuiltInRegistries.SOUND_EVENT, soundEvent.location(), soundEvent);
    }
}
