package com.leclowndu93150.boids.goals;

import com.leclowndu93150.boids.Steering;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;

import java.util.function.DoubleSupplier;

public class FleeThreatsGoal extends Goal {
    private final Mob mob;
    private final DoubleSupplier range;
    private final DoubleSupplier influence;

    public FleeThreatsGoal(Mob mob, DoubleSupplier range, DoubleSupplier influence) {
        this.mob = mob;
        this.range = range;
        this.influence = influence;
    }

    @Override
    public boolean canUse() {
        return range.getAsDouble() > 0;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        mob.addDeltaMovement(Steering.flee(mob, range.getAsDouble()).scale(influence.getAsDouble()));
    }
}
