package com.leclowndu93150.boids.goals;

import com.leclowndu93150.boids.Steering;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;

import java.util.function.DoubleSupplier;

public class LimitSpeedAndLookInVelocityDirectionGoal extends Goal {
    private final Mob mob;
    private final DoubleSupplier minSpeed;
    private final DoubleSupplier maxSpeed;

    public LimitSpeedAndLookInVelocityDirectionGoal(Mob mob, DoubleSupplier minSpeed, DoubleSupplier maxSpeed) {
        this.mob = mob;
        this.minSpeed = minSpeed;
        this.maxSpeed = maxSpeed;
    }

    public LimitSpeedAndLookInVelocityDirectionGoal(Mob mob, float minSpeed, float maxSpeed) {
        this(mob, () -> minSpeed, () -> maxSpeed);
    }

    @Override
    public boolean canUse() {
        return true;
    }

    @Override
    public void tick() {
        Steering.limitSpeed(mob, minSpeed.getAsDouble(), maxSpeed.getAsDouble());
    }
}
