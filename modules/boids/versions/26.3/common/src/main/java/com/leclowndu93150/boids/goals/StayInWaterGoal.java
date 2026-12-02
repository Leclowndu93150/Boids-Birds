package com.leclowndu93150.boids.goals;

import com.leclowndu93150.boids.Steering;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;

public class StayInWaterGoal extends Goal {
    private final Mob mob;

    public StayInWaterGoal(Mob mob) {
        this.mob = mob;
    }

    @Override
    public boolean canUse() {
        return true;
    }

    @Override
    public void tick() {
        Steering.stayInWater(mob);
    }
}
