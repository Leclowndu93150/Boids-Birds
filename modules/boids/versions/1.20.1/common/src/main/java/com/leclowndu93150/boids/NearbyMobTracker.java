package com.leclowndu93150.boids;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.entity.EntityTypeTest;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class NearbyMobTracker {
    private static final int RESCAN_INTERVAL = 40;
    private static final int LONELY_RESCAN_INTERVAL = 10;
    private static final double LONELY_RANGE = 3.0;
    private static final double DEFAULT_RANGE = 6.0;

    private final Mob mob;
    private List<Mob> nearbyMobs = new ArrayList<>();
    private int ticksUntilRescan = 0;

    public NearbyMobTracker(Mob mob) {
        this.mob = mob;
    }

    public List<? extends Entity> tick() {
        return tick(DEFAULT_RANGE, Integer.MAX_VALUE);
    }

    public List<? extends Entity> tick(double range, int maxNeighbors) {
        if (--this.ticksUntilRescan <= 0) {
            var lonely = nearbyMobs.isEmpty();
            var interval = lonely ? LONELY_RESCAN_INTERVAL : RESCAN_INTERVAL;
            this.ticksUntilRescan = interval / 2 + mob.getRandom().nextInt(interval);
            nearbyMobs = findNeighbors(lonely ? range * LONELY_RANGE : range, maxNeighbors);
        } else {
            nearbyMobs.removeIf(other -> other.isRemoved() || other.isDeadOrDying());
        }

        return nearbyMobs;
    }

    private List<Mob> findNeighbors(double range, int maxNeighbors) {
        var type = mob.getType();
        var boundingBox = mob.getBoundingBox().inflate(range);
        List<Mob> found = mob.level().getEntities(EntityTypeTest.forClass(Mob.class), boundingBox, other -> other != mob && other.getType() == type);

        if (found.size() <= maxNeighbors) {
            return found;
        }

        found.sort(Comparator.comparingDouble(other -> other.distanceToSqr(mob)));
        return new ArrayList<>(found.subList(0, maxNeighbors));
    }
}
