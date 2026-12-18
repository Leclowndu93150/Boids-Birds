package com.leclowndu93150.birds.goals;

import com.leclowndu93150.birds.config.BirdsConfig;
import com.leclowndu93150.boids.duck.MobDuck;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

public class AltitudeKeeper {
    private static final double[] LOOKAHEAD = {0, 8, 16, 24};
    private static final int SAMPLE_INTERVAL = 5;
    private static final double STRENGTH = 2.0;
    private static final double OUT_OF_BAND_RAMP = 4.0;
    private static final double IN_BAND_RAMP = 24.0;
    private static final double LOW_CRUISE_FRACTION = 0.04;
    private static final double HIGH_CRUISE_FRACTION = 0.2;

    private final Mob mob;
    private final BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
    private double ground = Double.NaN;
    private int ticksUntilSample;

    public AltitudeKeeper(Mob mob) {
        this.mob = mob;
    }

    public Vec3 bias() {
        if (--ticksUntilSample <= 0 || Double.isNaN(ground)) {
            ticksUntilSample = SAMPLE_INTERVAL;
            sampleGround();
        }
        if (Double.isNaN(ground)) {
            return Vec3.ZERO;
        }

        var config = BirdsConfig.HANDLER.instance();
        var floor = ground + config.heightOffset;
        var ceiling = floor + config.heightRange;
        var brain = mob instanceof MobDuck duck ? duck.boids$brain() : null;
        var activity = brain == null ? 0.5 : brain.activity();
        var target = floor + config.heightRange * Mth.lerp(activity, LOW_CRUISE_FRACTION, HIGH_CRUISE_FRACTION);
        var y = mob.getY();

        double pull;
        if (y < floor) {
            pull = 1.0 + Math.min(1.0, (floor - y) / OUT_OF_BAND_RAMP);
        } else if (y > ceiling) {
            pull = -1.0 - Math.min(1.0, (y - ceiling) / OUT_OF_BAND_RAMP);
        } else {
            pull = Math.clamp((target - y) / IN_BAND_RAMP, -0.5, 0.5);
        }
        return new Vec3(0, pull * STRENGTH, 0);
    }

    private void sampleGround() {
        var level = mob.level();
        var velocity = mob.getDeltaMovement();
        var horizontal = new Vec3(velocity.x, 0, velocity.z);
        var direction = horizontal.lengthSqr() > 1.0E-6 ? horizontal.normalize() : Vec3.ZERO;

        var highest = Double.NaN;
        for (double distance : LOOKAHEAD) {
            int x = Mth.floor(mob.getX() + direction.x * distance);
            int z = Mth.floor(mob.getZ() + direction.z * distance);
            if (!level.isLoaded(cursor.set(x, mob.getBlockY(), z))) {
                continue;
            }
            var height = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
            highest = Double.isNaN(highest) ? height : Math.max(highest, height);
        }
        ground = highest;
    }
}
