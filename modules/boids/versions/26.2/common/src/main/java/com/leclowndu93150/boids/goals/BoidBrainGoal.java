package com.leclowndu93150.boids.goals;

import com.leclowndu93150.boids.BoidBrain;
import com.leclowndu93150.boids.BoidsSettings;
import com.leclowndu93150.boids.duck.MobDuck;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

public class BoidBrainGoal extends Goal {
    private final Mob mob;
    private final BoidBrain brain;
    private final Supplier<BoidsSettings> settings;
    private final Supplier<Vec3> bias;
    private final boolean aquatic;
    private final BooleanSupplier active;

    public BoidBrainGoal(Mob mob, Supplier<BoidsSettings> settings, Supplier<Vec3> bias, boolean aquatic) {
        this(mob, settings, bias, aquatic, () -> true);
    }

    public BoidBrainGoal(Mob mob, Supplier<BoidsSettings> settings, Supplier<Vec3> bias, boolean aquatic, BooleanSupplier active) {
        this.active = active;
        this.mob = mob;
        this.brain = new BoidBrain(mob);
        this.settings = settings;
        this.bias = bias;
        this.aquatic = aquatic;
    }

    @Override
    public boolean canUse() {
        return active.getAsBoolean();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        if (mob instanceof MobDuck duck) {
            duck.boids$attach(brain);
        }
    }

    @Override
    public void tick() {
        brain.tick(settings.get(), aquatic, bias.get());
    }
}
