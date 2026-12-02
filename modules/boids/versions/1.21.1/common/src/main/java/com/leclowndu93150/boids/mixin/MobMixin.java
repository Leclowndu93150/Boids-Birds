package com.leclowndu93150.boids.mixin;

import com.leclowndu93150.boids.BoidBrain;
import com.leclowndu93150.boids.Boids;
import com.leclowndu93150.boids.duck.MobDuck;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Mob.class)
public abstract class MobMixin extends LivingEntity implements MobDuck {
    @Unique
    private BoidBrain boids$brain;
    @Unique
    private Boolean boids$override;
    @Unique
    private boolean boids$attached;

    protected MobMixin(EntityType<? extends LivingEntity> entityType, Level level) {
        super(entityType, level);
    }

    @Inject(method = "serverAiStep", at = @At("HEAD"), cancellable = true)
    private void boids$serverAiStep(CallbackInfo ci) {
        if (boids$attached) {
            return;
        }
        var mob = (Mob) (Object) this;
        var settings = Boids.settings();

        if (!boids$isSimulated(mob)) {
            boids$brain = null;
            return;
        }

        var aquatic = Boids.isAquatic(mob);
        if (aquatic && !isInWater()) {
            return;
        }

        ci.cancel();
        noActionTime++;

        if (boids$brain == null) {
            boids$brain = new BoidBrain(mob);
        }
        boids$brain.tick(settings, aquatic);
    }

    @Unique
    private boolean boids$isSimulated(Mob mob) {
        return boids$override != null ? boids$override : Boids.isAffected(mob);
    }

    @Override
    public void boids$enable() {
        boids$override = true;
    }

    @Override
    public BoidBrain boids$brain() {
        return boids$brain;
    }

    @Override
    public void boids$attach(BoidBrain brain) {
        boids$brain = brain;
        boids$attached = true;
    }

    @Override
    public void boids$disable() {
        boids$override = false;
        if (!boids$attached) {
            boids$brain = null;
        }
    }
}
