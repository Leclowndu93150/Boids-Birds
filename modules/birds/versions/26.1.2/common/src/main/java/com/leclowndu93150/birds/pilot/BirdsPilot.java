package com.leclowndu93150.birds.pilot;

import com.leclowndu93150.birds.Birds;
import com.leclowndu93150.birds.entities.bird.Bird;
import com.leclowndu93150.boids.pilot.PilotDirector;
import com.leclowndu93150.boids.pilot.PilotRecorder;
import com.leclowndu93150.boids.pilot.PilotScenario;
import com.leclowndu93150.boids.pilot.PilotTerrain;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Locale;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntBinaryOperator;

public final class BirdsPilot {
    public static final boolean ENABLED = Boolean.getBoolean("birds.pilot");

    private static final boolean WATCH = Boolean.getBoolean("birds.pilot.watch");
    private static final int VISIT_TICKS = 1200;

    private static final int DURATION = Integer.getInteger("birds.pilot.ticks", 6000);
    private static final int INTRUDER_START = 900;
    private static final int INTRUDER_INTERVAL = 600;
    private static final int INTRUDER_STAY = 100;
    private static final int SIZE = 192;
    private static final int EDGE = 24;
    private static final int SPACING = 400;
    private static final int GROUND = -61;
    private static final int FLOCK_SIZE = 10;
    private static final double WRAP_GROUP_RADIUS = 40.0;

    private static BirdsPilot instance;

    private final MinecraftServer server;
    private final ServerLevel level;
    private final PilotRecorder recorder;
    private final RandomSource random = RandomSource.create(4321L);
    private final List<PilotScenario> scenarios = new ArrayList<>();
    private final Map<Mob, PilotScenario> flocks = new LinkedHashMap<>();
    private final PilotDirector director;
    private final Map<Mob, Boolean> perchedBefore = new HashMap<>();
    private final StringBuilder perchLog = new StringBuilder("tick,scenario,id,event,x,y,z,block\n");
    private Mob intruder;
    private int tick;

    private BirdsPilot(MinecraftServer server) {
        this.server = server;
        this.level = server.overworld();
        this.recorder = new PilotRecorder(level);
        this.director = new PilotDirector(level);
    }

    public static void start(MinecraftServer server) {
        instance = new BirdsPilot(server);
        instance.setup();
    }

    public static void tick(MinecraftServer server) {
        if (instance != null) {
            instance.step();
        }
    }

    private void setup() {
        var terrain = new PilotTerrain(level);
        scenarios.add(new PilotScenario("hills", 0, 0, SIZE, SIZE, GROUND, GROUND + 80, world -> {}, List.of()));
        scenarios.add(new PilotScenario("forest", SPACING, 0, SIZE, SIZE, GROUND, GROUND + 20, world -> {}, List.of()));

        for (PilotScenario scenario : scenarios) {
            forceChunks(scenario);
        }
        shape(terrain, scenarios.get(0), BirdsPilot::hillHeight);
        forest(terrain, scenarios.get(1));

        for (PilotScenario scenario : scenarios) {
            recorder.terrain(scenario, terrain);
            spawnFlock(scenario, FLOCK_SIZE);
            director.visit(scenario, 40, VISIT_TICKS);
        }
        spawnIntruder(scenarios.get(1));
        if (!WATCH) {
            server.tickRateManager().requestGameToSprint(DURATION + 20);
        }
    }

    private void step() {
        scenarios.forEach(this::wrap);
        recorder.tick(tick, server);
        logPerching();
        moveIntruder(scenarios.get(1));
        tick++;
        if (WATCH) {
            director.tick(server);
            if (director.finished()) {
                finish();
            }
        } else if (tick >= DURATION) {
            finish();
        }
    }

    private void finish() {
        var output = Path.of(System.getProperty("birds.pilot.out", "birds-pilot"));
        recorder.write(output);
        try {
            Files.writeString(output.resolve("perch.csv"), perchLog);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        instance = null;
        server.halt(false);
    }

    private void logPerching() {
        flocks.forEach((mob, scenario) -> {
            if (!(mob instanceof Bird bird) || bird.isRemoved()) {
                return;
            }
            var now = bird.isPerched();
            if (now != perchedBefore.getOrDefault(bird, false)) {
                log(scenario, bird.getId(), now ? "land" : "takeoff", bird.blockPosition().below());
            }
            perchedBefore.put(bird, now);
        });
    }

    private void log(PilotScenario scenario, int id, String event, BlockPos pos) {
        var block = BuiltInRegistries.BLOCK.getKey(level.getBlockState(pos).getBlock()).getPath();
        perchLog.append(String.format(Locale.ROOT, "%d,%s,%d,%s,%d,%d,%d,%s%n", tick, scenario.name(), id, event, pos.getX(), pos.getY(), pos.getZ(), block));
    }

    private void spawnIntruder(PilotScenario scenario) {
        var fox = EntityType.FOX.create(level, EntitySpawnReason.COMMAND);
        if (fox == null) {
            return;
        }
        fox.setNoAi(true);
        fox.setInvulnerable(true);
        fox.setSilent(true);
        fox.setPersistenceRequired();
        fox.snapTo(scenario.x0() + 2.5, GROUND + 1, scenario.z0() + 2.5, 0f, 0f);
        level.addFreshEntity(fox);
        intruder = fox;
    }

    private void moveIntruder(PilotScenario scenario) {
        if (intruder == null || tick < INTRUDER_START) {
            return;
        }
        var phase = (tick - INTRUDER_START) % INTRUDER_INTERVAL;
        if (phase == 0) {
            var perched = flocks.keySet().stream().filter(mob -> flocks.get(mob) == scenario && mob instanceof Bird bird && bird.isPerched()).toList();
            if (perched.isEmpty()) {
                return;
            }
            var target = perched.get(random.nextInt(perched.size()));
            int x = target.getBlockX() + 2;
            int z = target.getBlockZ() + 2;
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            intruder.snapTo(x + 0.5, y, z + 0.5, 0f, 0f);
            log(scenario, intruder.getId(), "fox_arrives", intruder.blockPosition());
        } else if (phase == INTRUDER_STAY) {
            intruder.snapTo(scenario.x0() + 2.5, GROUND + 1, scenario.z0() + 2.5, 0f, 0f);
            log(scenario, intruder.getId(), "fox_leaves", intruder.blockPosition());
        }
    }

    private static int hillHeight(int x, int z) {
        var fade = Math.min(1.0, Math.min(Math.min(x, z), Math.min(SIZE - 1 - x, SIZE - 1 - z)) / (double) EDGE);
        var rolling = 8 + 8 * Math.sin(x / 15.0) * Math.cos(z / 19.0);
        var ridge = 30 * Math.exp(-Math.pow((x - 96) / 6.0, 2)) * (z > 30 && z < 160 ? 1 : 0);
        var peak = Math.max(0, 55 - Math.hypot(x - 140, z - 50) * 2.8);
        return (int) Math.round(fade * Math.max(rolling, Math.max(ridge, peak)));
    }

    private void shape(PilotTerrain terrain, PilotScenario scenario, IntBinaryOperator height) {
        var stone = Blocks.STONE.defaultBlockState();
        var grass = Blocks.GRASS_BLOCK.defaultBlockState();
        for (int x = 0; x < scenario.sizeX(); x++) {
            for (int z = 0; z < scenario.sizeZ(); z++) {
                int top = GROUND + height.applyAsInt(x, z);
                for (int y = Math.max(GROUND, top - 3); y < top; y++) {
                    terrain.set(scenario.x0() + x, y, scenario.z0() + z, stone);
                }
                terrain.set(scenario.x0() + x, top, scenario.z0() + z, grass);
            }
        }
    }

    private void forest(PilotTerrain terrain, PilotScenario scenario) {
        var layout = RandomSource.create(77L);
        var log = Blocks.OAK_LOG.defaultBlockState();
        var leaves = Blocks.OAK_LEAVES.defaultBlockState();
        for (int i = 0; i < 140; i++) {
            int x = scenario.x0() + EDGE + layout.nextInt(SIZE - EDGE * 2);
            int z = scenario.z0() + EDGE + layout.nextInt(SIZE - EDGE * 2);
            int height = 6 + layout.nextInt(10);
            for (int y = GROUND + 1; y <= GROUND + height; y++) {
                terrain.set(x, y, z, log);
            }
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    for (int dy = height - 1; dy <= height + 2; dy++) {
                        if (Math.abs(dx) + Math.abs(dz) + Math.max(0, dy - height) <= 3) {
                            terrain.set(x + dx, GROUND + dy, z + dz, leaves);
                        }
                    }
                }
            }
        }
    }

    private void spawnFlock(PilotScenario scenario, int count) {
        int cx = scenario.x0() + SIZE / 4;
        int cz = scenario.z0() + SIZE / 4;
        for (int i = 0; i < count; i++) {
            var entity = Birds.BIRD.create(level, EntitySpawnReason.COMMAND);
            if (!(entity instanceof Mob bird)) {
                continue;
            }
            int x = cx + random.nextInt(9) - 4;
            int z = cz + random.nextInt(9) - 4;
            int ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
            bird.snapTo(x + 0.5, ground + 20 + random.nextInt(6), z + 0.5, random.nextFloat() * 360f, 0f);
            bird.setPersistenceRequired();
            level.addFreshEntity(bird);
            flocks.put(bird, scenario);
            recorder.track(scenario, bird, true);
        }
    }

    private void wrap(PilotScenario scenario) {
        var members = new ArrayList<Mob>();
        flocks.forEach((bird, owner) -> {
            if (owner == scenario && !bird.isRemoved()) {
                members.add(bird);
            }
        });
        for (Mob bird : members) {
            if (scenario.contains(bird.getX(), bird.getZ())) {
                continue;
            }
            var dx = shift(bird.getX(), scenario.x0());
            var dz = shift(bird.getZ(), scenario.z0());
            for (Mob other : members) {
                if (other.distanceTo(bird) < WRAP_GROUP_RADIUS) {
                    other.snapTo(other.getX() + dx, other.getY(), other.getZ() + dz, other.getYRot(), other.getXRot());
                }
            }
        }
    }

    private static int shift(double coordinate, int origin) {
        if (coordinate < origin) {
            return SIZE;
        }
        return coordinate >= origin + SIZE ? -SIZE : 0;
    }

    private void forceChunks(PilotScenario scenario) {
        for (int cx = (scenario.x0() - 32) >> 4; cx <= (scenario.x0() + SIZE + 32) >> 4; cx++) {
            for (int cz = (scenario.z0() - 32) >> 4; cz <= (scenario.z0() + SIZE + 32) >> 4; cz++) {
                level.setChunkForced(cx, cz, true);
            }
        }
    }
}
