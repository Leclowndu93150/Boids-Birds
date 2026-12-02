package com.leclowndu93150.birds.goals;

import com.leclowndu93150.birds.Birds;
import com.leclowndu93150.birds.entities.bird.Bird;
import com.leclowndu93150.boids.BoidBrain;
import com.leclowndu93150.boids.duck.MobDuck;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public class Perching {
    private static final double LAND_MOOD = 0.25;
    private static final double SOCIAL_LAND_MOOD = 0.45;
    private static final double TAKEOFF_MOOD = 0.5;
    private static final int SEARCH_INTERVAL = 20;
    private static final double SEARCH_RADIUS = 16.0;
    private static final int LANDING_TIMEOUT = 300;
    private static final int MIN_REST_TICKS = 100;
    private static final int COOLDOWN_TICKS = 300;
    private static final double FINAL_APPROACH = 4.0;
    private static final double TOUCHDOWN = 0.3;
    private static final double DROP_HEIGHT = 1.2;
    private static final double OVERHEAD = 0.4;
    private static final double LANDING_PULL = 4.0;
    private static final double MIN_APPROACH_SPEED = 0.05;
    private static final double APPROACH_BRAKING = 0.15;
    private static final double TAKEOFF_LIFT = 0.35;
    private static final double TAKEOFF_PUSH = 0.25;
    private static final double PERCH_SPACING = 0.9;
    private static final double MAX_PERCH_HEIGHT = 1.5;
    private static final int LOOK_AROUND_CHANCE = 60;
    private static final int FLIGHT_MIN_TICKS = 1200;
    private static final int FLIGHT_SPREAD_TICKS = 2400;
    private static final int REST_MIN_TICKS = 400;
    private static final int REST_SPREAD_TICKS = 1200;
    private static final double REST_GOAL = 0.1;
    private static final double ACTIVE_GOAL = 0.9;
    private static final int PERCH_CANDIDATES = 12;
    private static final int FLOCK_CHECK_INTERVAL = 10;
    private static final double GROUP_READY = 0.4;

    private final Bird bird;
    private Phase phase = Phase.FLYING;
    private Vec3 perch;
    private int phaseTicks;
    private int cooldown;
    private int flightTicks;
    private int flightLimit;
    private int restLimit;
    private int perchedNearby;
    private int flyingNearby;
    private double groupMood;

    public Perching(Bird bird) {
        this.bird = bird;
        this.flightLimit = FLIGHT_MIN_TICKS + bird.getRandom().nextInt(FLIGHT_SPREAD_TICKS);
    }

    public Vec3 target() {
        return phase == Phase.FLYING ? null : perch;
    }

    public boolean steering() {
        return phase == Phase.FLYING || (phase == Phase.LANDING && bird.position().distanceTo(perch) > FINAL_APPROACH);
    }

    public Vec3 bias(Vec3 cruise) {
        if (phase != Phase.LANDING) {
            return cruise;
        }
        var offset = perch.add(0, DROP_HEIGHT * 2, 0).subtract(bird.position());
        return offset.lengthSqr() < 1.0E-6 ? Vec3.ZERO : offset.normalize().scale(LANDING_PULL);
    }

    public void tick() {
        var brain = bird instanceof MobDuck duck ? duck.boids$brain() : null;
        if (brain == null) {
            return;
        }
        switch (phase) {
            case FLYING -> considerLanding(brain);
            case LANDING -> land(brain);
            case PERCHED -> rest(brain);
        }
    }

    private void considerLanding(BoidBrain brain) {
        flightTicks++;
        if (cooldown > 0) {
            cooldown--;
            return;
        }
        if ((bird.tickCount + bird.getId()) % SEARCH_INTERVAL != 0 || brain.panic() > 0) {
            return;
        }
        var nearby = bird.level().getEntitiesOfClass(Bird.class, bird.getBoundingBox().inflate(SEARCH_RADIUS), other -> other != bird);
        var spots = nearby.stream().map(Bird::perchTarget).filter(spot -> spot != null).toList();
        var tired = flightTicks > flightLimit;
        var joining = !spots.isEmpty() && brain.activity() < SOCIAL_LAND_MOOD;
        if (!tired && !joining && brain.activity() > LAND_MOOD) {
            return;
        }
        perch = findPerch(nearby, spots);
        if (perch == null) {
            return;
        }
        if (tired && !joining) {
            brain.initiate(REST_GOAL);
        }
        phase = Phase.LANDING;
        phaseTicks = 0;
    }

    private void land(BoidBrain brain) {
        phaseTicks++;
        var offset = perch.subtract(bird.position());
        var distance = offset.length();
        if (brain.panic() > 0 || brain.activity() > TAKEOFF_MOOD || phaseTicks > LANDING_TIMEOUT || !supported()) {
            phase = Phase.FLYING;
            cooldown = COOLDOWN_TICKS;
            return;
        }
        if (distance > FINAL_APPROACH) {
            return;
        }
        brain.rest(Birds.settings());
        if (distance < TOUCHDOWN) {
            phase = Phase.PERCHED;
            phaseTicks = 0;
            restLimit = REST_MIN_TICKS + bird.getRandom().nextInt(REST_SPREAD_TICKS);
            bird.setPos(perch);
            bird.setDeltaMovement(Vec3.ZERO);
            bird.setXRot(0f);
            bird.setPerched(true);
            return;
        }
        var overhead = offset.horizontalDistance() < OVERHEAD;
        var aim = overhead ? offset : offset.add(0, DROP_HEIGHT, 0);
        var speed = Math.max(MIN_APPROACH_SPEED, Math.min(bird.getDeltaMovement().length(), distance * APPROACH_BRAKING));
        var velocity = aim.scale(speed / aim.length());
        bird.setDeltaMovement(velocity);
        face(velocity);
    }

    private void rest(BoidBrain brain) {
        phaseTicks++;
        brain.rest(Birds.settings());
        bird.setDeltaMovement(Vec3.ZERO);
        if (bird.position().distanceToSqr(perch) > 1.0E-4) {
            bird.setPos(perch);
        }
        var random = bird.getRandom();
        if (random.nextInt(LOOK_AROUND_CHANCE) == 0) {
            var yaw = bird.getYRot() + (random.nextFloat() - 0.5f) * 90f;
            bird.setYRot(yaw);
            bird.setYBodyRot(yaw);
            bird.setYHeadRot(yaw);
        }
        if (phaseTicks == restLimit) {
            brain.initiate(ACTIVE_GOAL);
        }
        if (phaseTicks % FLOCK_CHECK_INTERVAL == 1) {
            surveyFlock();
        }
        var spooked = brain.panic() > 0;
        var rested = phaseTicks > MIN_REST_TICKS;
        var restless = rested && brain.activity() > TAKEOFF_MOOD && (perchedNearby == 0 || groupMood > GROUP_READY);
        var leftBehind = rested && perchedNearby <= 1 && flyingNearby > perchedNearby;
        if (spooked || restless || leftBehind || !supported()) {
            takeOff();
        }
    }

    private void surveyFlock() {
        perchedNearby = 0;
        flyingNearby = 0;
        var moodSum = 0.0;
        for (Bird other : bird.level().getEntitiesOfClass(Bird.class, bird.getBoundingBox().inflate(SEARCH_RADIUS), other -> other != bird)) {
            if (other.isPerched()) {
                perchedNearby++;
                var brain = other instanceof MobDuck duck ? duck.boids$brain() : null;
                moodSum += brain == null ? 0.0 : brain.activity();
            } else if (other.perchTarget() == null) {
                flyingNearby++;
            }
        }
        groupMood = perchedNearby == 0 ? 0.0 : moodSum / perchedNearby;
    }

    private void takeOff() {
        phase = Phase.FLYING;
        cooldown = COOLDOWN_TICKS;
        flightTicks = 0;
        flightLimit = FLIGHT_MIN_TICKS + bird.getRandom().nextInt(FLIGHT_SPREAD_TICKS);
        bird.setPerched(false);
        var forward = Vec3.directionFromRotation(0f, bird.getYRot());
        bird.setDeltaMovement(forward.scale(TAKEOFF_PUSH).add(0, TAKEOFF_LIFT, 0));
    }

    private Vec3 findPerch(List<Bird> nearby, List<Vec3> spots) {
        var random = bird.getRandom();
        var motion = bird.getDeltaMovement();
        var heading = motion.horizontalDistanceSqr() > 1.0E-6
            ? new Vec3(motion.x, 0, motion.z).normalize()
            : Vec3.directionFromRotation(0f, bird.getYRot());
        Vec3 best = null;
        var bestScore = -1;
        for (int attempt = 0; attempt < PERCH_CANDIDATES; attempt++) {
            Vec3 point;
            if (!spots.isEmpty()) {
                var friend = spots.get(random.nextInt(spots.size()));
                point = friend.add(random.nextGaussian() * 2.5, 0, random.nextGaussian() * 2.5);
            } else {
                var distance = 6 + random.nextDouble() * 14;
                point = bird.position().add(heading.yRot((float) (random.nextGaussian() * 0.7)).scale(distance));
            }
            var spot = surface(point);
            if (spot == null || spot.y >= bird.getY() - 1 || !isFree(spot, nearby) || !fits(spot)) {
                continue;
            }
            var score = score(spot);
            if (score > bestScore) {
                best = spot;
                bestScore = score;
            }
        }
        return best;
    }

    private boolean fits(Vec3 spot) {
        return bird.level().noCollision(bird, Bird.PERCHED_DIMENSIONS.makeBoundingBox(spot).deflate(1.0E-3));
    }

    private int score(Vec3 spot) {
        var level = bird.level();
        var pos = BlockPos.containing(spot.x, spot.y - 0.5, spot.z);
        var score = level.getBlockState(pos).is(BlockTags.LEAVES) ? 2 : 0;
        if (pos.getY() >= level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos.getX(), pos.getZ()) + 2) {
            score++;
        }
        return score;
    }

    private boolean supported() {
        var spot = surface(perch);
        return spot != null && spot.distanceToSqr(perch) < 1.0E-4;
    }

    private Vec3 surface(Vec3 point) {
        var level = bird.level();
        int x = Mth.floor(point.x);
        int z = Mth.floor(point.z);
        var pos = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) - 1, z);
        if (!level.isLoaded(pos) || !level.getFluidState(pos).isEmpty() || !level.getBlockState(pos.above()).isAir()) {
            return null;
        }
        var shape = level.getBlockState(pos).getCollisionShape(level, pos);
        if (shape.isEmpty()) {
            return null;
        }
        var top = shape.max(Direction.Axis.Y);
        if (top <= 0.5 || top > MAX_PERCH_HEIGHT) {
            return null;
        }
        return new Vec3(x + 0.5, pos.getY() + top, z + 0.5);
    }

    private static boolean isFree(Vec3 spot, List<Bird> nearby) {
        for (Bird other : nearby) {
            var taken = other.perchTarget();
            if (taken != null && taken.distanceTo(spot) < PERCH_SPACING) {
                return false;
            }
        }
        return true;
    }

    private void face(Vec3 direction) {
        var yaw = (float) (Mth.atan2(direction.z, direction.x) * Mth.RAD_TO_DEG) - 90f;
        bird.setYRot(yaw);
        bird.setYBodyRot(yaw);
        bird.setYHeadRot(yaw);
        bird.setXRot((float) -(Mth.atan2(direction.y, direction.horizontalDistance()) * Mth.RAD_TO_DEG) * 0.5f);
    }

    private enum Phase {
        FLYING, LANDING, PERCHED
    }
}
