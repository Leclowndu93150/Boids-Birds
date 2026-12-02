package com.leclowndu93150.boids.pilot;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.leclowndu93150.boids.BoidBrain;
import com.leclowndu93150.boids.Boids;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class PilotRecorder {
    private static final int WARMUP_TICKS = 200;
    private static final int HISTORY = 40;
    private static final int TRACE_INTERVAL = Integer.getInteger("pilot.trace.interval", 2);
    private static final String[] TERMS = {"ali", "coh", "sep", "wan", "fle", "avo", "ter", "bia"};
    private static final int SAMPLE_INTERVAL = 10;
    private static final int SNAPSHOT_INTERVAL = 200;
    private static final double RAY_STEP = 0.25;
    private static final double RAY_MAX = 6.0;
    private static final double SCHOOL_LINK = 3.0;
    private static final double OVERLAP_DISTANCE = 0.35;
    private static final double MOVING = 0.02;

    private final ServerLevel level;
    private final List<Track> tracks = new ArrayList<>();
    private final Map<String, Stats> stats = new LinkedHashMap<>();
    private final Map<String, Entity> threats = new LinkedHashMap<>();
    private final StringBuilder trace = new StringBuilder(traceHeader());
    private final StringBuilder snapshots = new StringBuilder("scenario,tick,id,type,x,y,z,vx,vy,vz\n");
    private final StringBuilder terrain = new StringBuilder("scenario,x,z,solidTop,waterBottom,waterTop\n");
    private final BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
    private double tickMillisSum;
    private int tickMillisSamples;

    public PilotRecorder(ServerLevel level) {
        this.level = level;
        BoidBrain.probing = true;
    }

    private static String traceHeader() {
        var header = new StringBuilder("scenario,id,type,tick,x,y,z,yaw,pitch,inWater,collision,ahead,altitude,leader,neighbors,panic,roominess,targetSpeed,turnLimit,wantedTurn,mood,burst");
        for (String term : TERMS) {
            header.append(',').append(term).append("L,").append(term).append('V');
        }
        return header.append('\n').toString();
    }

    public void track(PilotScenario scenario, Mob mob, boolean traced) {
        var track = new Track(scenario, mob, traced, tracks.size());
        tracks.add(track);
        track.stats.spawned++;
    }

    public void trackThreat(PilotScenario scenario, Entity threat) {
        threats.put(scenario.name(), threat);
    }

    public void terrain(PilotScenario scenario, PilotTerrain world) {
        for (int x = scenario.x0() - 1; x <= scenario.x0() + scenario.sizeX(); x++) {
            for (int z = scenario.z0() - 1; z <= scenario.z0() + scenario.sizeZ(); z++) {
                int solidTop = Integer.MIN_VALUE;
                int waterBottom = Integer.MIN_VALUE;
                int waterTop = Integer.MIN_VALUE;
                for (int y = scenario.baseY(); y <= scenario.topY() + 2; y++) {
                    if (world.isWater(x, y, z)) {
                        if (waterBottom == Integer.MIN_VALUE) {
                            waterBottom = y;
                        }
                        waterTop = y;
                    }
                    if (world.isSolid(x, y, z)) {
                        solidTop = y;
                    }
                }
                terrain.append(scenario.name()).append(',').append(x).append(',').append(z).append(',')
                    .append(value(solidTop)).append(',').append(value(waterBottom)).append(',').append(value(waterTop)).append('\n');
            }
        }
    }

    public void tick(int tick, MinecraftServer server) {
        var measuring = tick >= WARMUP_TICKS;

        for (Track track : tracks) {
            track.tick(tick, measuring);
        }

        if (measuring && tick % SAMPLE_INTERVAL == 0) {
            sampleGroups();
        }
        if (tick % SNAPSHOT_INTERVAL == 0) {
            snapshot(tick);
        }
        if (measuring) {
            tickMillisSum += server.getAverageTickTimeNanos() / 1_000_000.0;
            tickMillisSamples++;
        }
    }

    public void write(Path directory) {
        var root = new JsonObject();
        root.addProperty("averageTickMillis", tickMillisSamples == 0 ? 0 : tickMillisSum / tickMillisSamples);
        root.addProperty("settings", Boids.settings().toString());
        var groups = new JsonArray();
        stats.values().forEach(group -> groups.add(group.toJson()));
        root.add("groups", groups);

        try {
            Files.createDirectories(directory);
            Files.writeString(directory.resolve("summary.json"), new GsonBuilder().setPrettyPrinting().create().toJson(root));
            Files.writeString(directory.resolve("trace.csv"), trace);
            Files.writeString(directory.resolve("snapshots.csv"), snapshots);
            Files.writeString(directory.resolve("terrain.csv"), terrain);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private void sampleGroups() {
        var byGroup = new LinkedHashMap<Stats, List<Track>>();
        for (Track track : tracks) {
            if (!track.mob.isRemoved()) {
                byGroup.computeIfAbsent(track.stats, key -> new ArrayList<>()).add(track);
            }
        }
        byGroup.forEach(this::sampleGroup);
    }

    private void sampleGroup(Stats group, List<Track> members) {
        int count = members.size();
        if (count < 2) {
            return;
        }

        var positions = new Vec3[count];
        for (int i = 0; i < count; i++) {
            positions[i] = members.get(i).mob.getBoundingBox().getCenter();
        }

        var parent = new int[count];
        for (int i = 0; i < count; i++) {
            parent[i] = i;
        }

        for (int i = 0; i < count; i++) {
            var nearest = Double.MAX_VALUE;
            for (int j = 0; j < count; j++) {
                if (i == j) {
                    continue;
                }
                var distance = positions[i].distanceTo(positions[j]);
                nearest = Math.min(nearest, distance);
                if (j > i && distance < OVERLAP_DISTANCE) {
                    group.overlapPairs++;
                }
                if (distance < SCHOOL_LINK) {
                    union(parent, i, j);
                }
            }
            group.nearestNeighborSum += nearest;
            group.nearestNeighborCount++;
        }

        var sizes = new int[count];
        for (int i = 0; i < count; i++) {
            sizes[find(parent, i)]++;
        }

        int schools = 0;
        int largestRoot = 0;
        for (int i = 0; i < count; i++) {
            if (sizes[i] > 0) {
                schools++;
            }
            if (sizes[i] > sizes[largestRoot]) {
                largestRoot = i;
            }
        }

        var heading = Vec3.ZERO;
        int moving = 0;
        for (int i = 0; i < count; i++) {
            var displacement = members.get(i).lastDisplacement;
            if (find(parent, i) == largestRoot && displacement.length() > MOVING) {
                heading = heading.add(displacement.normalize());
                moving++;
            }
        }

        var threat = threats.get(group.scenario);
        if (threat != null) {
            var nearest = Double.MAX_VALUE;
            var threatPosition = threat.position();
            for (int i = 0; i < count; i++) {
                var distance = positions[i].distanceTo(threatPosition);
                nearest = Math.min(nearest, distance);
                if (distance < 2.5) {
                    group.threatClose++;
                }
            }
            group.threatSamples++;
            group.threatMembers += count;
            group.threatNearestSum += nearest;
        }

        group.groupSamples++;
        group.schoolSum += schools;
        group.largestSchoolFractionSum += sizes[largestRoot] / (double) count;
        group.polarizationSum += moving == 0 ? 0 : heading.length() / moving;
    }

    private void snapshot(int tick) {
        for (Track track : tracks) {
            if (track.mob.isRemoved()) {
                continue;
            }
            var position = track.mob.position();
            var velocity = track.lastDisplacement;
            snapshots.append(track.scenario.name()).append(',').append(tick).append(',').append(track.id).append(',').append(track.type).append(',')
                .append(format(position.x)).append(',').append(format(position.y)).append(',').append(format(position.z)).append(',')
                .append(format(velocity.x)).append(',').append(format(velocity.y)).append(',').append(format(velocity.z)).append('\n');
        }
    }

    private double ray(Vec3 origin, Vec3 direction, boolean aquatic) {
        return ray(origin, direction, aquatic, RAY_MAX);
    }

    private double ray(Vec3 origin, Vec3 direction, boolean aquatic, double max) {
        if (direction.lengthSqr() < 1.0E-8) {
            return -1;
        }
        var step = direction.normalize();
        for (double distance = RAY_STEP; distance <= max; distance += RAY_STEP) {
            var point = origin.add(step.scale(distance));
            cursor.set(Mth.floor(point.x), Mth.floor(point.y), Mth.floor(point.z));
            var blocked = aquatic
                ? !level.getFluidState(cursor).is(FluidTags.WATER)
                : !level.getBlockState(cursor).getCollisionShape(level, cursor).isEmpty();
            if (blocked) {
                return distance;
            }
        }
        return max;
    }

    private Stats statsFor(PilotScenario scenario, String type) {
        return stats.computeIfAbsent(scenario.name() + "/" + type, key -> new Stats(scenario.name(), type));
    }

    private static int find(int[] parent, int i) {
        while (parent[i] != i) {
            parent[i] = parent[parent[i]];
            i = parent[i];
        }
        return i;
    }

    private static void union(int[] parent, int a, int b) {
        parent[find(parent, a)] = find(parent, b);
    }

    private static String value(int y) {
        return y == Integer.MIN_VALUE ? "" : Integer.toString(y);
    }

    private static String format(double value) {
        return String.format(Locale.ROOT, "%.3f", value);
    }

    private static String short2(double value) {
        return String.format(Locale.ROOT, "%.2f", value);
    }

    private static String short1(double value) {
        return String.format(Locale.ROOT, "%.1f", value);
    }

    private static double angleDegrees(Vec3 a, Vec3 b) {
        var cos = a.dot(b) / (a.length() * b.length());
        return Math.toDegrees(Math.acos(Mth.clamp(cos, -1.0, 1.0)));
    }

    private final class Track {
        final PilotScenario scenario;
        final Mob mob;
        final boolean traced;
        final int id;
        final String type;
        final boolean aquatic;
        final Stats stats;
        final Vec3[] history = new Vec3[HISTORY];
        Vec3 previousPosition;
        Vec3 lastDisplacement = Vec3.ZERO;
        float previousYaw;
        boolean lost;

        Track(PilotScenario scenario, Mob mob, boolean traced, int id) {
            this.scenario = scenario;
            this.mob = mob;
            this.traced = traced;
            this.id = id;
            this.type = BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType()).getPath();
            this.aquatic = Boids.isAquatic(mob);
            this.stats = statsFor(scenario, type);
            this.previousPosition = mob.position();
            this.previousYaw = mob.getYRot();
        }

        void tick(int tick, boolean measuring) {
            if (mob.isRemoved()) {
                if (!lost) {
                    lost = true;
                    stats.lost++;
                }
                return;
            }

            var position = mob.position();
            var displacement = position.subtract(previousPosition);
            if (displacement.lengthSqr() > 4.0) {
                previousPosition = position;
                Arrays.fill(history, null);
                return;
            }
            var speed = displacement.length();

            if (measuring) {
                stats.ticks++;
                stats.speed.add(speed);
                if (speed > MOVING && lastDisplacement.length() > MOVING) {
                    stats.turn.add(angleDegrees(displacement, lastDisplacement));
                }
                stats.yawDelta.add(Math.abs(Mth.wrapDegrees(mob.getYRot() - previousYaw)));
                if (mob.horizontalCollision) {
                    stats.collisions++;
                }
                if (Math.abs(displacement.y) > 0.01 && Math.abs(lastDisplacement.y) > 0.01 && Math.signum(displacement.y) != Math.signum(lastDisplacement.y)) {
                    stats.verticalFlips++;
                }
                if (aquatic && !mob.isInWater()) {
                    stats.outOfWater++;
                }
                var old = history[tick % HISTORY];
                if (old != null && old.distanceTo(position) < 1.0) {
                    stats.stuck++;
                }
                var threat = threats.get(scenario.name());
                if (threat != null && threat != mob && threat.distanceTo(mob) < 6.0) {
                    stats.speedNearThreat.add(speed);
                }
                if (aquatic && tick % SAMPLE_INTERVAL == id % SAMPLE_INTERVAL) {
                    sampleClearance(stats);
                }
                if (!aquatic && tick % SAMPLE_INTERVAL == id % SAMPLE_INTERVAL) {
                    var altitude = position.y - level.getHeight(Heightmap.Types.MOTION_BLOCKING, mob.getBlockX(), mob.getBlockZ());
                    stats.altitude.add(altitude);
                    if (altitude < 4.0) {
                        stats.lowAltitude++;
                    }
                }
            }

            history[tick % HISTORY] = position;

            if (traced && tick % TRACE_INTERVAL == 0) {
                trace.append(scenario.name()).append(',').append(id).append(',').append(type).append(',').append(tick).append(',')
                    .append(format(position.x)).append(',').append(format(position.y)).append(',').append(format(position.z)).append(',')
                    .append(short1(mob.getYRot())).append(',').append(short1(mob.getXRot())).append(',')
                    .append(mob.isInWater() ? 1 : 0).append(',').append(mob.horizontalCollision ? 1 : 0).append(',')
                    .append(short2(ray(mob.getBoundingBox().getCenter(), displacement, aquatic))).append(',')
                    .append(short2(position.y - level.getHeight(Heightmap.Types.MOTION_BLOCKING, mob.getBlockX(), mob.getBlockZ())));
                appendProbe(BoidBrain.probed(mob), displacement);
                trace.append('\n');
            }

            lastDisplacement = displacement;
            previousPosition = position;
            previousYaw = mob.getYRot();
        }

        void appendProbe(BoidBrain brain, Vec3 displacement) {
            var probe = brain == null ? null : brain.probe();
            if (probe == null) {
                trace.append(",,,,,,,,,");
                for (int i = 0; i < TERMS.length; i++) {
                    trace.append(",,");
                }
                return;
            }
            var heading = displacement.horizontalDistanceSqr() > 1.0E-6
                ? new Vec3(displacement.x, 0, displacement.z).normalize()
                : Vec3.directionFromRotation(0, mob.getYRot());
            var left = new Vec3(heading.z, 0, -heading.x);
            trace.append(',').append(brain.leader() ? 1 : 0).append(',').append(probe.neighbors()).append(',').append(probe.panic()).append(',')
                .append(short2(probe.roominess())).append(',').append(format(probe.targetSpeed())).append(',')
                .append(short1(probe.turnLimit())).append(',').append(short1(probe.wantedTurn())).append(',')
                .append(short2(probe.activity())).append(',').append(probe.burst());
            for (Vec3 term : new Vec3[]{probe.alignment(), probe.cohesion(), probe.separation(), probe.wander(), probe.flee(), probe.avoidance(), probe.terrain(), probe.bias()}) {
                trace.append(',').append(short2(term.dot(left))).append(',').append(short2(term.y));
            }
        }

        void sampleClearance(Stats stats) {
            var center = mob.getBoundingBox().getCenter();
            var wall = Math.min(
                Math.min(ray(center, new Vec3(1, 0, 0), true), ray(center, new Vec3(-1, 0, 0), true)),
                Math.min(ray(center, new Vec3(0, 0, 1), true), ray(center, new Vec3(0, 0, -1), true))
            );
            var surface = ray(center, new Vec3(0, 1, 0), true);
            var floor = ray(center, new Vec3(0, -1, 0), true);
            var fullUp = ray(center, new Vec3(0, 1, 0), true, 24);
            var fullDown = ray(center, new Vec3(0, -1, 0), true, 24);
            if (fullUp + fullDown > 0) {
                stats.depthFraction.add(fullDown / (fullUp + fullDown));
            }

            stats.clearanceSamples++;
            stats.wallClearanceSum += wall;
            stats.surfaceClearanceSum += surface;
            stats.floorClearanceSum += floor;
            if (wall < 0.75) {
                stats.wallHugging++;
            }
            if (surface < 0.75) {
                stats.surfaceHugging++;
            }
            if (floor < 0.75) {
                stats.floorHugging++;
            }
        }
    }

    private static final class Stats {
        final String scenario;
        final String type;
        final Series speed = new Series();
        final Series turn = new Series();
        final Series yawDelta = new Series();
        final Series depthFraction = new Series();
        final Series speedNearThreat = new Series();
        final Series altitude = new Series();
        long lowAltitude;
        long threatSamples;
        long threatMembers;
        long threatClose;
        double threatNearestSum;
        int spawned;
        int lost;
        long ticks;
        long collisions;
        long verticalFlips;
        long outOfWater;
        long stuck;
        long clearanceSamples;
        double wallClearanceSum;
        double surfaceClearanceSum;
        double floorClearanceSum;
        long wallHugging;
        long surfaceHugging;
        long floorHugging;
        long groupSamples;
        double nearestNeighborSum;
        long nearestNeighborCount;
        long overlapPairs;
        double schoolSum;
        double largestSchoolFractionSum;
        double polarizationSum;

        Stats(String scenario, String type) {
            this.scenario = scenario;
            this.type = type;
        }

        JsonObject toJson() {
            var json = new JsonObject();
            json.addProperty("scenario", scenario);
            json.addProperty("type", type);
            json.addProperty("spawned", spawned);
            json.addProperty("lost", lost);
            json.addProperty("speedMean", speed.mean());
            json.addProperty("speedP10", speed.percentile(0.1));
            json.addProperty("speedP90", speed.percentile(0.9));
            json.addProperty("turnMeanDeg", turn.mean());
            json.addProperty("turnP95Deg", turn.percentile(0.95));
            json.addProperty("yawDeltaMeanDeg", yawDelta.mean());
            json.addProperty("yawDeltaP95Deg", yawDelta.percentile(0.95));
            json.addProperty("collisionRate", rate(collisions, ticks));
            json.addProperty("verticalFlipRate", rate(verticalFlips, ticks));
            json.addProperty("outOfWaterRate", rate(outOfWater, ticks));
            json.addProperty("stuckRate", rate(stuck, ticks));
            json.addProperty("wallClearance", clearanceSamples == 0 ? 0 : wallClearanceSum / clearanceSamples);
            json.addProperty("surfaceClearance", clearanceSamples == 0 ? 0 : surfaceClearanceSum / clearanceSamples);
            json.addProperty("floorClearance", clearanceSamples == 0 ? 0 : floorClearanceSum / clearanceSamples);
            json.addProperty("wallHuggingRate", rate(wallHugging, clearanceSamples));
            json.addProperty("surfaceHuggingRate", rate(surfaceHugging, clearanceSamples));
            json.addProperty("floorHuggingRate", rate(floorHugging, clearanceSamples));
            json.addProperty("depthFractionMean", depthFraction.mean());
            json.addProperty("depthFractionP10", depthFraction.percentile(0.1));
            json.addProperty("depthFractionP90", depthFraction.percentile(0.9));
            json.addProperty("nearestNeighbor", nearestNeighborCount == 0 ? 0 : nearestNeighborSum / nearestNeighborCount);
            json.addProperty("overlapPairsPerSample", rate(overlapPairs, groupSamples));
            json.addProperty("schools", groupSamples == 0 ? 0 : schoolSum / groupSamples);
            json.addProperty("largestSchoolFraction", groupSamples == 0 ? 0 : largestSchoolFractionSum / groupSamples);
            json.addProperty("polarization", groupSamples == 0 ? 0 : polarizationSum / groupSamples);
            json.addProperty("threatNearest", threatSamples == 0 ? 0 : threatNearestSum / threatSamples);
            json.addProperty("threatCloseRate", rate(threatClose, threatMembers));
            json.addProperty("speedNearThreat", speedNearThreat.mean());
            json.addProperty("altitudeMean", altitude.mean());
            json.addProperty("altitudeP10", altitude.percentile(0.1));
            json.addProperty("altitudeP90", altitude.percentile(0.9));
            json.addProperty("lowAltitudeRate", rate(lowAltitude, altitude.size));
            return json;
        }

        private static double rate(long count, long total) {
            return total == 0 ? 0 : count / (double) total;
        }
    }

    private static final class Series {
        private double[] values = new double[1024];
        private int size;

        void add(double value) {
            if (size == values.length) {
                values = Arrays.copyOf(values, size * 2);
            }
            values[size++] = value;
        }

        double mean() {
            double sum = 0;
            for (int i = 0; i < size; i++) {
                sum += values[i];
            }
            return size == 0 ? 0 : sum / size;
        }

        double percentile(double fraction) {
            if (size == 0) {
                return 0;
            }
            var sorted = Arrays.copyOf(values, size);
            Arrays.sort(sorted);
            return sorted[Math.min(size - 1, (int) (fraction * size))];
        }
    }
}
