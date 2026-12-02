package com.leclowndu93150.birds.entities.bird;

import com.leclowndu93150.birds.Birds;
import com.leclowndu93150.birds.goals.AltitudeKeeper;
import com.leclowndu93150.birds.goals.Perching;
import com.leclowndu93150.boids.goals.BoidBrainGoal;
import com.leclowndu93150.birds.registry.BirdsSoundEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.AnimationState;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.FlyingMob;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import org.jetbrains.annotations.NotNull;

public class Bird extends FlyingMob {
    private static final EntityDataAccessor<Boolean> DATA_PERCHED = SynchedEntityData.defineId(Bird.class, EntityDataSerializers.BOOLEAN);
    public static final EntityDimensions PERCHED_DIMENSIONS = EntityDimensions.scalable(0.5f, 0.4f);
    private static final float BANK_PER_DEGREE = 6f;
    private static final float MAX_BANK = 50f;
    private static final float BANK_SMOOTHING = 0.2f;
    private static final double CLIMB_FLAP = 0.03;
    private static final double DIVE_GLIDE = -0.03;
    private static final int FLAP_MIN_TICKS = 20;
    private static final int FLAP_SPREAD_TICKS = 30;
    private static final int GLIDE_MIN_TICKS = 10;
    private static final int GLIDE_SPREAD_TICKS = 30;

    public final AnimationState flyAnimationState = new AnimationState();
    public float bank;
    public float bankO;
    final int flapOffset;
    private boolean gliding;
    private int wingTicks;
    private Perching perching;

    public Bird(EntityType<? extends FlyingMob> entityType, Level level) {
        super(entityType, level);
        this.noCulling = true;
        flapOffset = getRandom().nextInt(0, 10);
        lookControl = new BirdLookControl(this);
    }

    public static AttributeSupplier.@NotNull Builder createMobAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 2.0);
    }

    protected void registerGoals() {
        var altitude = new AltitudeKeeper(this);
        perching = new Perching(this);
        this.goalSelector.addGoal(1, new BoidBrainGoal(this, Birds::settings, () -> perching.bias(altitude.bias()), false, perching::steering));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder entityData) {
        super.defineSynchedData(entityData);
        entityData.define(DATA_PERCHED, false);
    }

    public boolean isPerched() {
        return entityData.get(DATA_PERCHED);
    }

    public void setPerched(boolean perched) {
        entityData.set(DATA_PERCHED, perched);
    }

    public Vec3 perchTarget() {
        return perching == null ? null : perching.target();
    }

    @Override
    public EntityDimensions getDefaultDimensions(Pose pose) {
        return isPerched() ? PERCHED_DIMENSIONS : super.getDefaultDimensions(pose);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DATA_PERCHED.equals(key)) {
            refreshDimensions();
        }
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        perching.tick();
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return source.is(DamageTypes.IN_WALL) || super.isInvulnerableTo(source);
    }

    @Override
    public boolean isPushable() {
        return !isPerched() && super.isPushable();
    }

    public static boolean checkAnimalSpawnRules(EntityType<Bird> entityType, LevelAccessor levelAccessor, MobSpawnType mobSpawnType, BlockPos blockPos, RandomSource randomSource) {
        boolean isBrightEnough = MobSpawnType.ignoresLightRequirements(mobSpawnType) || isBrightEnoughToSpawn(levelAccessor, blockPos);
        return levelAccessor.getBlockState(blockPos.below()).is(BlockTags.ANIMALS_SPAWNABLE_ON) && isBrightEnough;
    }

    protected static boolean isBrightEnoughToSpawn(BlockAndTintGetter blockAndTintGetter, BlockPos blockPos) {
        return blockAndTintGetter.getRawBrightness(blockPos, 0) > 8;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            updateBank();
            updateWings();
        }
    }

    private void updateBank() {
        bankO = bank;
        var target = Mth.clamp(Mth.wrapDegrees(getYRot() - yRotO) * BANK_PER_DEGREE, -MAX_BANK, MAX_BANK);
        bank += (target - bank) * BANK_SMOOTHING;
    }

    private void updateWings() {
        if (isPerched()) {
            flyAnimationState.stop();
            return;
        }
        if (--wingTicks <= 0) {
            gliding = !gliding;
            wingTicks = gliding ? GLIDE_MIN_TICKS + random.nextInt(GLIDE_SPREAD_TICKS) : FLAP_MIN_TICKS + random.nextInt(FLAP_SPREAD_TICKS);
        }
        var climb = getY() - yo;
        var flapping = climb > CLIMB_FLAP || (!gliding && climb > DIVE_GLIDE);
        if (!flapping) {
            flyAnimationState.stop();
            return;
        }
        flyAnimationState.startIfStopped(tickCount + flapOffset);
        if ((tickCount + flapOffset) % 10 == 3) {
            level().playLocalSound(getX(), getY(), getZ(), BirdsSoundEvents.BIRD_FLAP, getSoundSource(), 0.1f + random.nextFloat() * 0.05F, 1.95F + random.nextFloat() * 0.05F, false);
        }
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 65536;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return distance > 65536;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return super.getBoundingBoxForCulling().inflate(256);
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return BirdsSoundEvents.BIRD_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return BirdsSoundEvents.BIRD_DEATH;
    }
}
