package com.leclowndu93150.boids;

import com.leclowndu93150.boids.config.BoidsConfig;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.entity.Mob;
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
        return mob instanceof WaterAnimal || mob.getType().is(EntityTypeTags.AQUATIC);
    }
}
