package com.leclowndu93150.boids;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import com.leclowndu93150.boids.duck.MobDuck;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

public final class BoidBrain {
    private static final double RAY_STEP = 0.5;
    private static final double MIN_LOOKAHEAD = 1.2;
    private static final double LOOKAHEAD_TICKS = 14.0;
    private static final double MAX_LOOKAHEAD = 6.0;
    private static final float WHISKER_YAW = 35f;
    private static final float WHISKER_PITCH = 25f;
    private static final float[] ESCAPE_YAWS = {60f, -60f, 110f, -110f};
    private static final float ESCAPE_PITCH = 40f;
    private static final int SENSE_INTERVAL = 4;
    private static final double OPEN_RANGE = 5.0;
    private static final double OPENNESS_WEIGHT = 0.5;
    private static final double COLUMN_PROBE = 8.0;
    private static final double DEPTH_MARGIN = 1.2;
    private static final double DEPTH_PREFERENCE_GAIN = 0.35;
    private static final double COMFORT_DEPTH = 4.0;
    private static final double DEEP_WATER_PROBE = 3.0;
    private static final double DEEP_WATER_WEIGHT = 0.6;
    private static final double COHESION_FULL_DISTANCE = 2.0;
    private static final double FORWARD_WEIGHT = 0.6;
    private static final double WANDER_JITTER = 0.12;
    private static final double LEADER_CHANCE = 0.15;
    private static final int LEADER_MIN_FOLLOWERS = 3;
    private static final double INITIATIVE_CHANCE = 1.0 / 3000.0;
    private static final int INITIATIVE_MIN_TICKS = 400;
    private static final int INITIATIVE_SPREAD_TICKS = 800;
    private static final double LEADER_WANDER = 3.0;
    private static final double LEADER_ALIGNMENT = 0.5;
    private static final double LEADER_WANDER_JITTER = 0.05;
    private static final double CRAMPED_SPEED = 0.45;
    private static final double ACCELERATION = 0.02;
    private static final double FLEE_ACCELERATION = 0.05;
    private static final double SOCIAL_VERTICAL = 0.4;
    private static final double STEERING_SMOOTHING = 0.2;
    private static final double MOOD_PULL = 0.0008;
    private static final double LEADER_MOOD_PULL = 0.02;
    private static final double MOOD_COUPLING = 0.03;
    private static final double LEADER_MOOD_COUPLING = 0.008;
    private static final double LEADER_MOOD_WEIGHT = 6.0;
    private static final double LONELY_MOOD = 0.8;
    private static final double LONELY_MOOD_PULL = 0.02;
    private static final double OPENNESS_SMOOTHING = 0.5;
    private static final int MOOD_MIN_TICKS = 300;
    private static final int MOOD_SPREAD_TICKS = 600;
    private static final double BURST_CHANCE = 0.006;
    private static final int BURST_TICKS = 5;
    private static final double BURST_BOOST = 1.7;
    private static final double BURST_MAX_SPEED = 1.4;
    private static final double BURST_ACCELERATION = 0.035;
    private static final double MIN_TURN_RADIUS = 0.9;
    private static final float MIN_TURN_RATE = 2f;
    private static final float PIVOT_TURN_RATE = 10f;
    private static final float MAX_PITCH_AQUATIC = 40f;
    private static final float MAX_PITCH = 55f;
    private static final int PANIC_TICKS = 24;
    private static final int PANIC_HOP_DECAY = 6;
    private static final int THREAT_SCAN_INTERVAL = 5;
    private static final double LOOP_MEMORY = 0.985;
    private static final float LOOP_LIMIT = 360f;
    private static final double ESCAPE_RANGE = 16.0;
    private static final int ESCAPE_TICKS = 160;
    private static final int TRACE_INTERVAL = 10;
    private static final int TRACE_LENGTH = 10;
    private static final double CIRCLING_RADIUS = 1.75;
    private static final double CIRCLING_PATH = 6.0;
    private static final Map<Mob, BoidBrain> PROBED = new WeakHashMap<>();

    public static boolean probing;

    private final Mob mob;
    private final NearbyMobTracker neighbors;
    private final BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
    private final double speedFactor;
    private final double preferredDepth;
    private int turnSide;
    private float looping;
    private final Vec3[] trace = new Vec3[TRACE_LENGTH];
    private int traceCount;
    private int escapeTicks;
    private int leaderTicks;
    private Vec3 wander;
    private Vec3 steering;
    private double activity;
    private double moodGoal;
    private int moodTimer;
    private int burst;
    private Vec3 lastPosition;
    private int lastTick = Integer.MIN_VALUE;
    private int panic;
    private List<Entity> threats = List.of();
    private Vec3 openness = Vec3.ZERO;
    private Vec3 deepWater = Vec3.ZERO;
    private double depthPull;
    private double roominess = 1.0;
    private boolean sensed;
    private Probe probe;

    public BoidBrain(Mob mob) {
        this.mob = mob;
        this.neighbors = new NearbyMobTracker(mob);
        var random = mob.getRandom();
        this.speedFactor = 0.85 + random.nextDouble() * 0.3;
        this.activity = 0.3 + random.nextDouble() * 0.4;
        this.moodGoal = activity;
        this.moodTimer = random.nextInt(MOOD_SPREAD_TICKS);
        this.preferredDepth = 0.35 + random.nextDouble() * 0.3;
        this.turnSide = random.nextBoolean() ? 1 : -1;
        this.leaderTicks = random.nextDouble() < LEADER_CHANCE ? random.nextInt(INITIATIVE_MIN_TICKS + INITIATIVE_SPREAD_TICKS) : 0;
        this.wander = randomUnit();
        if (probing) {
            PROBED.put(mob, this);
        }
    }

    public static BoidBrain probed(Mob mob) {
        return PROBED.get(mob);
    }

    public void tick(BoidsSettings settings, boolean aquatic) {
        tick(settings, aquatic, Vec3.ZERO);
    }

    public void tick(BoidsSettings settings, boolean aquatic, Vec3 bias) {
        var position = mob.position();
        var velocity = currentVelocity(position);
        var speed = velocity.length();
        var heading = speed > 1.0E-3 ? velocity.scale(1.0 / speed) : mob.getLookAngle();
        var nearby = neighbors.tick(settings.neighborRange(), settings.maxNeighbors());

        var desire = heading.scale(FORWARD_WEIGHT);
        var neighborSpeed = 0.0;
        var movingNeighbors = 0;
        var separationRange = settings.separationRange() * (0.8 + 0.2 * roominess) * (1.25 - 0.25 * activity);
        var panicked = Vec3.ZERO;
        var contagion = 0;
        var moodSum = 0.0;
        var moodWeight = 0.0;

        var separation = Vec3.ZERO;
        var alignment = Vec3.ZERO;
        var cohesion = Vec3.ZERO;
        int alignmentCount = 0;
        int cohesionCount = 0;
        int neighborCount = 0;

        for (Entity other : nearby) {
            if (other == mob) {
                continue;
            }
            neighborCount++;
            var offset = other.position().subtract(position);
            var distance = Math.max(1.0E-4, offset.length());
            var direction = offset.scale(1.0 / distance);
            var facing = heading.dot(direction);

            if (distance < separationRange && facing >= settings.separationAngle()) {
                separation = separation.subtract(direction.scale(1.0 - distance / separationRange));
            }

            var otherVelocity = velocityOf(other);
            var otherSpeed = otherVelocity.length();
            var otherBrain = other instanceof MobDuck duck ? duck.boids$brain() : null;
            if (otherBrain != null) {
                var weight = otherBrain.leader() ? LEADER_MOOD_WEIGHT : 1.0;
                moodSum += otherBrain.activity * weight;
                moodWeight += weight;
                if (otherBrain.panic > PANIC_HOP_DECAY) {
                    contagion = Math.max(contagion, otherBrain.panic - PANIC_HOP_DECAY);
                    if (otherSpeed > 1.0E-3) {
                        panicked = panicked.add(otherVelocity.scale(1.0 / otherSpeed));
                    }
                }
            }
            if (otherSpeed > 1.0E-3) {
                neighborSpeed += otherSpeed;
                movingNeighbors++;
                if (facing >= settings.alignmentAngle()) {
                    alignment = alignment.add(otherVelocity.scale(1.0 / otherSpeed));
                    alignmentCount++;
                }
            }

            if (facing >= settings.cohesionAngle()) {
                cohesion = cohesion.add(offset);
                cohesionCount++;
            }
        }

        updateMood(moodWeight > 0 ? moodSum / moodWeight : activity, neighborCount == 0);
        var escaping = escapeTicks > 0;
        if (escaping) {
            escapeTicks--;
        }
        var leading = escaping || leader() && neighborCount >= LEADER_MIN_FOLLOWERS;

        var alignmentTerm = Vec3.ZERO;
        if (alignmentCount > 0) {
            alignmentTerm = flatten(alignment.scale(settings.alignmentInfluence() * (leading ? LEADER_ALIGNMENT : 1.0) * (0.2 + 0.8 * activity * Math.sqrt(activity)) / alignmentCount));
        }
        var cohesionTerm = Vec3.ZERO;
        if (cohesionCount > 0 && !escaping) {
            var center = cohesion.scale(1.0 / cohesionCount);
            cohesionTerm = flatten(center.scale(settings.cohesionInfluence() * (0.6 + 0.4 * activity) / Math.max(center.length(), COHESION_FULL_DISTANCE)));
        }
        var separationTerm = flatten(separation.scale(settings.separationInfluence()));

        wander = wander.add(randomUnit().scale(leading ? LEADER_WANDER_JITTER : WANDER_JITTER)).normalize();
        var wanderTerm = wander.scale(settings.randomness() * (leading ? LEADER_WANDER : 1.0) * (1.6 - 0.8 * activity));
        desire = desire.add(alignmentTerm).add(cohesionTerm).add(separationTerm).add(wanderTerm);

        var fleeTerm = Vec3.ZERO;

        if (panic > 0) {
            panic--;
        }
        if (settings.fleeFromThreats()) {
            if ((mob.tickCount + mob.getId()) % THREAT_SCAN_INTERVAL == 0) {
                scanThreats(settings);
            }
            var flee = Steering.flee(mob, settings.fleeRange(), threats);
            if (flee.lengthSqr() > 0) {
                panic = PANIC_TICKS;
                fleeTerm = flee.normalize().scale(settings.fleeInfluence() * Math.min(1.0, flee.length() + 0.25));
            } else if (contagion > panic) {
                panic = contagion;
            }
            if (panic > 0 && panicked.lengthSqr() > 0) {
                fleeTerm = fleeTerm.add(panicked.normalize().scale(settings.fleeInfluence() * 0.5 * panic / PANIC_TICKS));
            }
            desire = desire.add(fleeTerm);
        }
        var fleeing = panic > 0;
        if (burst > 0) {
            burst--;
        } else if (!fleeing && roominess > 0.5 && mob.getRandom().nextDouble() < BURST_CHANCE * (0.4 + activity)) {
            burst = BURST_TICKS;
            wander = wander.add(randomUnit().scale(0.8)).normalize();
        }

        var lookahead = Math.clamp(speed * LOOKAHEAD_TICKS, MIN_LOOKAHEAD, MAX_LOOKAHEAD);
        if (sensed) {
            lookahead = Math.min(lookahead, Math.max(MIN_LOOKAHEAD, roominess * OPEN_RANGE));
        }
        var urgency = 0.0;
        var avoidanceTerm = Vec3.ZERO;
        var terrainTerm = Vec3.ZERO;
        if (settings.obstacleAvoidance() > 0) {
            if (!sensed || (mob.tickCount + mob.getId()) % SENSE_INTERVAL == 0) {
                sense(heading, aquatic);
            }
            var avoidance = avoidObstacles(heading, lookahead, aquatic);
            urgency = Math.min(1.0, avoidance.length());
            avoidanceTerm = avoidance.scale(settings.obstacleAvoidance());
            terrainTerm = openness.scale(settings.obstacleAvoidance() * OPENNESS_WEIGHT * roominess * roominess)
                .add(deepWater.scale(settings.obstacleAvoidance() * DEEP_WATER_WEIGHT))
                .add(0, depthPull * settings.obstacleAvoidance(), 0);
            desire = desire.add(avoidanceTerm).add(terrainTerm);
        }

        desire = desire.add(bias);
        var desiredDirection = desire.lengthSqr() > 1.0E-6 ? desire.normalize() : heading;
        var responsiveness = fleeing ? 1.0 : STEERING_SMOOTHING + (1.0 - STEERING_SMOOTHING) * Math.min(1.0, urgency * 3.0);
        steering = steering == null ? desiredDirection : steering.scale(1.0 - responsiveness).add(desiredDirection.scale(responsiveness));
        var target = steering.lengthSqr() > 1.0E-6 ? steering.normalize() : heading;

        var cruise = settings.minSpeed() + (settings.maxSpeed() - settings.minSpeed()) * (0.15 + 0.7 * activity) * speedFactor;
        if (movingNeighbors > 0) {
            cruise = (cruise + neighborSpeed / movingNeighbors) * 0.5;
        }
        cruise *= 1.0 - CRAMPED_SPEED * (1.0 - roominess);
        var targetSpeed = fleeing
            ? settings.maxSpeed() * settings.fleeSpeedMultiplier()
            : Math.clamp(cruise * (1.0 - 0.5 * urgency), settings.minSpeed(), settings.maxSpeed());
        var acceleration = fleeing ? FLEE_ACCELERATION : ACCELERATION;
        if (burst > 0 && !fleeing && urgency == 0) {
            targetSpeed = Math.min(settings.maxSpeed() * BURST_MAX_SPEED, targetSpeed * BURST_BOOST);
            acceleration = BURST_ACCELERATION;
        }

        var newSpeed = approach(speed, targetSpeed, acceleration);
        var radiusLimit = (float) Math.toDegrees(Math.max(speed, newSpeed) / MIN_TURN_RADIUS);
        var turnRate = Math.max(MIN_TURN_RATE + PIVOT_TURN_RATE * (float) urgency, Math.min(settings.turnRate() * (fleeing ? 2f : 1f), radiusLimit));
        var newDirection = turn(heading, target, turnRate, aquatic ? MAX_PITCH_AQUATIC : MAX_PITCH);
        looping = (float) (looping * LOOP_MEMORY) + Mth.wrapDegrees(yawOf(newDirection) - yawOf(heading));
        if (aquatic && !fleeing && (Math.abs(looping) > LOOP_LIMIT || circlingInPlace(position))) {
            breakLoop();
        }
        var newVelocity = newDirection.scale(newSpeed);

        mob.setDeltaMovement(newVelocity);
        face(newDirection);

        if (probing) {
            var wantedTurn = (float) Math.toDegrees(Math.acos(Math.clamp(heading.dot(target), -1.0, 1.0)));
            probe = new Probe(alignmentTerm, cohesionTerm, separationTerm, wanderTerm, fleeTerm, avoidanceTerm, terrainTerm, bias,
                neighborCount, panic, roominess, targetSpeed, turnRate, wantedTurn, activity, burst);
        }

        lastPosition = position;
        lastTick = mob.tickCount;
    }

    public void rest(BoidsSettings settings) {
        var nearby = neighbors.tick(settings.neighborRange(), settings.maxNeighbors());
        var moodSum = 0.0;
        var moodWeight = 0.0;
        var contagion = 0;
        for (Entity other : nearby) {
            var otherBrain = other instanceof MobDuck duck ? duck.boids$brain() : null;
            if (otherBrain == null) {
                continue;
            }
            var weight = otherBrain.leader() ? LEADER_MOOD_WEIGHT : 1.0;
            moodSum += otherBrain.activity * weight;
            moodWeight += weight;
            if (otherBrain.panic > PANIC_HOP_DECAY) {
                contagion = Math.max(contagion, otherBrain.panic - PANIC_HOP_DECAY);
            }
        }
        updateMood(moodWeight > 0 ? moodSum / moodWeight : activity, nearby.isEmpty());

        if (panic > 0) {
            panic--;
        }
        if (settings.fleeFromThreats()) {
            if ((mob.tickCount + mob.getId()) % THREAT_SCAN_INTERVAL == 0) {
                scanThreats(settings);
            }
            if (Steering.flee(mob, settings.fleeRange(), threats).lengthSqr() > 0) {
                panic = PANIC_TICKS;
            } else if (contagion > panic) {
                panic = contagion;
            }
        }
    }

    public int panic() {
        return panic;
    }

    public boolean leader() {
        return leaderTicks > 0;
    }

    public double activity() {
        return activity;
    }

    public void initiate(double goal) {
        leaderTicks = INITIATIVE_MIN_TICKS + mob.getRandom().nextInt(INITIATIVE_SPREAD_TICKS);
        moodGoal = goal;
        moodTimer = leaderTicks;
    }

    private void updateMood(double social, boolean lonely) {
        var random = mob.getRandom();
        if (leaderTicks > 0) {
            leaderTicks--;
        } else if (random.nextDouble() < INITIATIVE_CHANCE) {
            leaderTicks = INITIATIVE_MIN_TICKS + random.nextInt(INITIATIVE_SPREAD_TICKS);
            moodGoal = activity < 0.5 ? 0.7 + random.nextDouble() * 0.3 : random.nextDouble() * 0.25;
            moodTimer = leaderTicks;
        }
        if (--moodTimer <= 0) {
            moodGoal = random.nextBoolean() ? random.nextDouble() * 0.25 : 0.7 + random.nextDouble() * 0.3;
            moodTimer = (MOOD_MIN_TICKS + random.nextInt(MOOD_SPREAD_TICKS)) / (leader() ? 2 : 1);
        }
        if (lonely) {
            activity += (LONELY_MOOD - activity) * LONELY_MOOD_PULL;
            return;
        }
        var pull = (moodGoal - activity) * (leader() ? LEADER_MOOD_PULL : MOOD_PULL);
        var coupling = (social - activity) * (leader() ? LEADER_MOOD_COUPLING : MOOD_COUPLING);
        activity = Math.clamp(activity + pull + coupling, 0.0, 1.0);
    }

    private static Vec3 flatten(Vec3 vector) {
        return new Vec3(vector.x, vector.y * SOCIAL_VERTICAL, vector.z);
    }

    public Probe probe() {
        return probe;
    }

    private boolean circlingInPlace(Vec3 position) {
        if (mob.tickCount % TRACE_INTERVAL != 0) {
            return false;
        }
        trace[traceCount++ % TRACE_LENGTH] = position;
        if (traceCount < TRACE_LENGTH) {
            return false;
        }
        var center = Vec3.ZERO;
        for (Vec3 point : trace) {
            center = center.add(point);
        }
        center = center.scale(1.0 / TRACE_LENGTH);
        var spread = 0.0;
        var path = 0.0;
        for (int i = 0; i < TRACE_LENGTH; i++) {
            var point = trace[(traceCount + i) % TRACE_LENGTH];
            spread += point.distanceToSqr(center);
            if (i > 0) {
                path += point.distanceTo(trace[(traceCount + i - 1) % TRACE_LENGTH]);
            }
        }
        return path >= CIRCLING_PATH && Math.sqrt(spread / TRACE_LENGTH) < CIRCLING_RADIUS;
    }

    private void breakLoop() {
        turnSide = looping > 0 ? -1 : 1;
        looping = 0;
        traceCount = 0;
        var origin = mob.getBoundingBox().getCenter();
        var best = wander;
        var bestRoom = -1.0;
        var offset = mob.getRandom().nextFloat() * 45f;
        for (int i = 0; i < 8; i++) {
            var candidate = direction(i * 45f + offset, 0f);
            var room = clearance(origin, candidate, ESCAPE_RANGE, true);
            if (room > bestRoom) {
                bestRoom = room;
                best = candidate;
            }
        }
        wander = best;
        steering = best;
        leaderTicks = Math.max(leaderTicks, ESCAPE_TICKS);
        escapeTicks = ESCAPE_TICKS;
    }

    private void scanThreats(BoidsSettings settings) {
        if (settings.threats().isEmpty()) {
            threats = List.of();
            return;
        }
        threats = mob.level().getEntities(mob, mob.getBoundingBox().inflate(settings.fleeRange()),
            other -> other instanceof LivingEntity && other.isAlive() && settings.threats().matches(other.getType()));
    }

    private Vec3 currentVelocity(Vec3 position) {
        if (lastPosition == null || lastTick != mob.tickCount - 1) {
            return mob.getDeltaMovement();
        }
        var displacement = position.subtract(lastPosition);
        return displacement.lengthSqr() > 4.0 ? mob.getDeltaMovement() : displacement;
    }

    private static Vec3 velocityOf(Entity other) {
        var displacement = new Vec3(other.getX() - other.xo, other.getY() - other.yo, other.getZ() - other.zo);
        return displacement.lengthSqr() > 4.0 ? other.getDeltaMovement() : displacement;
    }

    private void sense(Vec3 heading, boolean aquatic) {
        sensed = true;
        var origin = mob.getBoundingBox().getCenter();

        var push = Vec3.ZERO;
        var totalRoom = 0.0;
        for (int i = 0; i < 8; i++) {
            var direction = direction(i * 45f, 0f);
            var room = clearance(origin, direction, OPEN_RANGE, aquatic);
            totalRoom += room;
            if (room < OPEN_RANGE) {
                var weight = 1.0 - room / OPEN_RANGE;
                push = push.subtract(direction.scale(weight * weight));
            }
        }
        openness = openness.scale(1.0 - OPENNESS_SMOOTHING).add(push.scale(OPENNESS_SMOOTHING));
        roominess = totalRoom / (8 * OPEN_RANGE);

        if (!aquatic) {
            depthPull = 0;
            deepWater = Vec3.ZERO;
            return;
        }

        var up = clearance(origin, new Vec3(0, 1, 0), COLUMN_PROBE, true);
        var down = clearance(origin, new Vec3(0, -1, 0), COLUMN_PROBE, true);
        var column = up + down;
        var margin = Math.max(0.3, Math.min(DEPTH_MARGIN, column / 2.0 - 0.1));

        if (down < margin) {
            depthPull = (margin - down) / margin;
        } else if (up < margin) {
            depthPull = -(margin - up) / margin;
        } else {
            var target = Math.clamp(column * preferredDepth, margin, column - margin);
            depthPull = Math.clamp((target - down) / Math.max(2.0, column / 2.0), -1.0, 1.0) * DEPTH_PREFERENCE_GAIN;
        }

        deepWater = Vec3.ZERO;
        if (column < COMFORT_DEPTH) {
            var yaw = yawOf(heading);
            var best = column;
            for (float offset : new float[]{0f, 45f, -45f}) {
                var direction = direction(yaw + offset, 0f);
                var probe = origin.add(direction.scale(DEEP_WATER_PROBE));
                if (clearance(origin, direction, DEEP_WATER_PROBE, true) < DEEP_WATER_PROBE) {
                    continue;
                }
                var depth = clearance(probe, new Vec3(0, 1, 0), COLUMN_PROBE, true) + clearance(probe, new Vec3(0, -1, 0), COLUMN_PROBE, true);
                if (depth > best + 0.5) {
                    best = depth;
                    deepWater = direction.scale(Math.min(1.0, (depth - column) / COMFORT_DEPTH));
                }
            }
        }
    }

    private Vec3 avoidObstacles(Vec3 heading, double lookahead, boolean aquatic) {
        var origin = mob.getBoundingBox().getCenter();
        var yaw = yawOf(heading);
        var pitch = pitchOf(heading);
        var push = Vec3.ZERO;

        var forward = clearance(origin, heading, lookahead, aquatic);
        push = push.add(repulsion(heading, forward, lookahead));
        for (float offset : new float[]{WHISKER_YAW, -WHISKER_YAW}) {
            var direction = direction(yaw + offset, pitch);
            push = push.add(repulsion(direction, clearance(origin, direction, lookahead, aquatic), lookahead));
        }
        for (float offset : new float[]{WHISKER_PITCH, -WHISKER_PITCH}) {
            var direction = direction(yaw, Math.clamp(pitch + offset, -89f, 89f));
            push = push.add(repulsion(direction, clearance(origin, direction, lookahead, aquatic), lookahead));
        }

        if (forward < lookahead) {
            var best = Vec3.ZERO;
            var bestClearance = -1.0;
            for (float offset : ESCAPE_YAWS) {
                var direction = direction(yaw + offset * turnSide, 0f);
                var room = clearance(origin, direction, aquatic ? Math.max(lookahead, OPEN_RANGE) : lookahead, aquatic);
                if (room > bestClearance) {
                    bestClearance = room;
                    best = direction;
                }
            }
            for (float offset : new float[]{ESCAPE_PITCH, -ESCAPE_PITCH}) {
                var direction = direction(yaw, offset);
                var room = clearance(origin, direction, aquatic ? Math.max(lookahead, OPEN_RANGE) : lookahead, aquatic);
                if (room > bestClearance + 0.5) {
                    bestClearance = room;
                    best = direction;
                }
            }
            push = push.add(best.scale(1.5 * (1.0 - forward / lookahead)));
        }

        return push;
    }

    private static Vec3 repulsion(Vec3 direction, double clearance, double lookahead) {
        if (clearance >= lookahead) {
            return Vec3.ZERO;
        }
        var weight = 1.0 - clearance / lookahead;
        return direction.scale(-weight * weight);
    }

    private double clearance(Vec3 origin, Vec3 direction, double max, boolean aquatic) {
        var level = mob.level();
        for (double distance = RAY_STEP; distance <= max; distance += RAY_STEP) {
            cursor.set(
                Mth.floor(origin.x + direction.x * distance),
                Mth.floor(origin.y + direction.y * distance),
                Mth.floor(origin.z + direction.z * distance)
            );
            if (!level.isLoaded(cursor) || isBlocked(level, aquatic)) {
                return distance - RAY_STEP;
            }
        }
        return max;
    }

    private boolean isBlocked(Level level, boolean aquatic) {
        if (aquatic) {
            return !level.getFluidState(cursor).is(FluidTags.WATER);
        }
        return !level.getBlockState(cursor).getCollisionShape(level, cursor).isEmpty();
    }

    private Vec3 turn(Vec3 from, Vec3 to, float maxDegrees, float maxPitch) {
        var fromYaw = yawOf(from);
        var fromPitch = Math.clamp(pitchOf(from), -maxPitch, maxPitch);
        var deltaYaw = Mth.wrapDegrees(yawOf(to) - fromYaw);
        if (Math.abs(deltaYaw) > 170f) {
            deltaYaw = 180f * turnSide;
        }
        var toPitch = Math.clamp(pitchOf(to), -maxPitch, maxPitch);
        var pitchRate = maxDegrees * 0.6f;
        var yaw = fromYaw + Math.clamp(deltaYaw, -maxDegrees, maxDegrees);
        var pitch = fromPitch + Math.clamp(toPitch - fromPitch, -pitchRate, pitchRate);
        return direction(yaw, pitch);
    }

    private void face(Vec3 direction) {
        var yaw = (float) (Mth.atan2(direction.z, direction.x) * Mth.RAD_TO_DEG) - 90f;
        var pitch = (float) -(Mth.atan2(direction.y, direction.horizontalDistance()) * Mth.RAD_TO_DEG);
        mob.setYRot(yaw);
        mob.setXRot(pitch);
        mob.setYHeadRot(yaw);
        mob.setYBodyRot(yaw);
    }

    private Vec3 randomUnit() {
        var random = mob.getRandom();
        return new Vec3(random.nextGaussian(), random.nextGaussian() * 0.35, random.nextGaussian()).normalize();
    }

    private static double approach(double current, double target, double step) {
        return current < target ? Math.min(target, current + step) : Math.max(target, current - step);
    }

    private static float yawOf(Vec3 direction) {
        return (float) (Mth.atan2(direction.z, direction.x) * Mth.RAD_TO_DEG);
    }

    private static float pitchOf(Vec3 direction) {
        return (float) (Mth.atan2(direction.y, direction.horizontalDistance()) * Mth.RAD_TO_DEG);
    }

    private static Vec3 direction(float yaw, float pitch) {
        var yawRad = yaw * Mth.DEG_TO_RAD;
        var pitchRad = pitch * Mth.DEG_TO_RAD;
        var horizontal = Mth.cos(pitchRad);
        return new Vec3(horizontal * Mth.cos(yawRad), Mth.sin(pitchRad), horizontal * Mth.sin(yawRad));
    }

    public record Probe(Vec3 alignment, Vec3 cohesion, Vec3 separation, Vec3 wander, Vec3 flee, Vec3 avoidance, Vec3 terrain, Vec3 bias,
                        int neighbors, int panic, double roominess, double targetSpeed, float turnLimit, float wantedTurn, double activity, int burst) {
    }
}
