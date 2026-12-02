package com.leclowndu93150.boids;

import com.leclowndu93150.boids.config.BoidsConfig;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.animal.WaterAnimal;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Boids {
    public static final String MOD_ID = "boids";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    private static volatile BoidsSettings settings = BoidsSettings.from(new BoidsConfig());
    private static volatile EntityFilter filter = new EntityFilter(new BoidsConfig());

    public static boolean loadConfig() {
        var loaded = BoidsConfig.load();
        applyConfig();
        return loaded;
    }

    public static void applyConfig() {
        var config = BoidsConfig.HANDLER.instance();
        settings = BoidsSettings.from(config);
        filter = new EntityFilter(config);
    }

    public static BoidsSettings settings() {
        return settings;
    }

    public static boolean isAffected(Mob mob) {
        return filter.test(mob);
    }

    public static boolean isAquatic(Mob mob) {
        if (mob instanceof WaterAnimal) {
            return true;
        }
        var category = mob.getType().getCategory();
        return category == MobCategory.WATER_CREATURE
            || category == MobCategory.WATER_AMBIENT
            || category == MobCategory.UNDERGROUND_WATER_CREATURE
            || category == MobCategory.AXOLOTLS;
    }
}
