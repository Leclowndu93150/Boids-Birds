package com.leclowndu93150.boids.pilot;

import com.leclowndu93150.boids.Boids;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;

public final class BoidsPilot {
    public static final boolean ENABLED = Boolean.getBoolean("boids.pilot");

    private static final int DURATION = Integer.getInteger("boids.pilot.ticks", 2400);
    private static final boolean WATCH = Boolean.getBoolean("boids.pilot.watch");
    private static final int VISIT_TICKS = 300;
    private static final int SPACING = 128;
    private static final int BASE_Y = 0;
    private static final double PREDATOR_RADIUS = 12.0;
    private static final double PREDATOR_ANGULAR_SPEED = 0.0125;

    private static BoidsPilot instance;

    private final MinecraftServer server;
    private final ServerLevel level;
    private final PilotRecorder recorder;
    private final PilotDirector director;
    private final RandomSource random = RandomSource.create(Long.getLong("boids.pilot.seed", 1234L));
    private Mob predator;
    private Vec3 predatorCenter;
    private int tick;

    private BoidsPilot(MinecraftServer server) {
        this.server = server;
        this.level = server.overworld();
        this.recorder = new PilotRecorder(level);
        this.director = new PilotDirector(level);
    }

    public static void start(MinecraftServer server) {
        instance = new BoidsPilot(server);
        instance.setup();
    }

    public static void tick(MinecraftServer server) {
        if (instance != null) {
            instance.step();
        }
    }

    private void setup() {
        var terrain = new PilotTerrain(level);
        for (PilotScenario scenario : selectedScenarios()) {
            forceChunks(scenario);
            terrain.clear(scenario.x0(), scenario.z0(), scenario.sizeX(), scenario.sizeZ(), scenario.baseY(), scenario.topY() + 4);
            scenario.terrain().accept(terrain);
            recorder.terrain(scenario, terrain);
            spawn(scenario, terrain);
            if (scenario.name().equals("predator")) {
                spawnPredator(scenario);
            }
            director.visit(scenario, 6, VISIT_TICKS);
        }
        if (!WATCH) {
            server.tickRateManager().requestGameToSprint(DURATION + 20);
        }
        Boids.LOGGER.info("[boids pilot] running {} ticks", DURATION);
    }

    private void step() {
        if (predator != null) {
            var angle = tick * PREDATOR_ANGULAR_SPEED;
            var x = predatorCenter.x + Math.cos(angle) * PREDATOR_RADIUS;
            var z = predatorCenter.z + Math.sin(angle) * PREDATOR_RADIUS;
            var yaw = (float) Math.toDegrees(angle);
            predator.snapTo(x, predatorCenter.y, z, yaw, 0f);
        }
        recorder.tick(tick, server);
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
        var output = Path.of(System.getProperty("boids.pilot.out", "boids-pilot"));
        recorder.write(output);
        Boids.LOGGER.info("[boids pilot] wrote results to {}", output.toAbsolutePath());
        instance = null;
        server.halt(false);
    }

    private List<PilotScenario> selectedScenarios() {
        var filter = System.getProperty("boids.pilot.scenarios", "");
        var wanted = filter.isBlank() ? Set.<String>of() : Set.copyOf(Arrays.asList(filter.split(",")));
        var selected = new ArrayList<PilotScenario>();
        for (PilotScenario scenario : scenarios()) {
            if (wanted.isEmpty() || wanted.contains(scenario.name())) {
                selected.add(scenario);
            }
        }
        return selected;
    }

    private List<PilotScenario> scenarios() {
        int y = BASE_Y;
        return List.of(
            new PilotScenario("open_tank", 0, 0, 40, 40, y, y + 13,
                terrain -> terrain.tank(0, 0, 40, 40, y, 12),
                List.of(new PilotScenario.Spawn(EntityType.COD, 25), new PilotScenario.Spawn(EntityType.SALMON, 20), new PilotScenario.Spawn(EntityType.TROPICAL_FISH, 20))),
            new PilotScenario("shallow_pond", SPACING, 0, 24, 24, y, y + 3,
                terrain -> terrain.tank(SPACING, 0, 24, 24, y, 2),
                List.of(new PilotScenario.Spawn(EntityType.COD, 15), new PilotScenario.Spawn(EntityType.TROPICAL_FISH, 10))),
            new PilotScenario("channel", SPACING * 2, 0, 6, 80, y, y + 5,
                terrain -> terrain.tank(SPACING * 2, 0, 6, 80, y, 4),
                List.of(new PilotScenario.Spawn(EntityType.SALMON, 20))),
            new PilotScenario("reef", SPACING * 3, 0, 32, 32, y, y + 11,
                terrain -> reef(terrain, SPACING * 3, 0, y),
                List.of(new PilotScenario.Spawn(EntityType.TROPICAL_FISH, 25), new PilotScenario.Spawn(EntityType.COD, 15))),
            new PilotScenario("aquarium", SPACING * 4, 0, 6, 6, y, y + 5,
                terrain -> terrain.tank(SPACING * 4, 0, 6, 6, y, 4),
                List.of(new PilotScenario.Spawn(EntityType.TROPICAL_FISH, 6))),
            new PilotScenario("lake", SPACING * 5, 0, 64, 64, y, y + 18,
                terrain -> lake(terrain, SPACING * 5, 0, y),
                List.of(new PilotScenario.Spawn(EntityType.COD, 25), new PilotScenario.Spawn(EntityType.SALMON, 20))),
            new PilotScenario("predator", SPACING * 6, 0, 40, 40, y, y + 11,
                terrain -> terrain.tank(SPACING * 6, 0, 40, 40, y, 10),
                List.of(new PilotScenario.Spawn(EntityType.COD, 30)))
        );
    }

    private static void reef(PilotTerrain terrain, int x0, int z0, int baseY) {
        var layout = RandomSource.create(42L);
        int depth = 10;
        terrain.tank(x0, z0, 32, 32, baseY, depth);

        for (int i = 0; i < 24; i++) {
            int x = x0 + 2 + layout.nextInt(28);
            int z = z0 + 2 + layout.nextInt(28);
            terrain.pillar(x, z, baseY + 1, baseY + 2 + layout.nextInt(depth + 2));
        }
        for (int i = 0; i < 30; i++) {
            int x = x0 + 1 + layout.nextInt(30);
            int z = z0 + 1 + layout.nextInt(30);
            if (terrain.isWater(x, baseY + 1, z)) {
                terrain.kelp(x, z, baseY + 1, baseY + 2 + layout.nextInt(depth - 2));
            }
        }
        for (int i = 0; i < 80; i++) {
            int x = x0 + layout.nextInt(32);
            int z = z0 + layout.nextInt(32);
            if (terrain.isWater(x, baseY + 1, z)) {
                terrain.seagrass(x, baseY + 1, z);
            }
        }
    }

    private static void lake(PilotTerrain terrain, int x0, int z0, int baseY) {
        int size = 64;
        int waterTop = baseY + 16;
        terrain.basin(x0, z0, size, size, baseY, waterTop, (x, z) -> {
            if (Math.hypot(x - 20, z - 42) < 4.5 || Math.hypot(x - 46, z - 18) < 3.5) {
                return waterTop + 2;
            }
            var dx = (x - size / 2.0) / (size / 2.0);
            var dz = (z - size / 2.0) / (size / 2.0);
            var bowl = Math.max(0, 1 - (dx * dx + dz * dz));
            var depth = 1 + 14 * bowl + 2 * Math.sin(x / 5.0) * Math.cos(z / 7.0);
            return waterTop - (int) Math.round(Math.max(1, depth));
        });
    }

    private void spawnPredator(PilotScenario scenario) {
        var drowned = EntityType.DROWNED.create(level, EntitySpawnReason.COMMAND);
        if (drowned == null) {
            return;
        }
        predatorCenter = new Vec3(scenario.x0() + scenario.sizeX() / 2.0, scenario.baseY() + 5, scenario.z0() + scenario.sizeZ() / 2.0);
        drowned.snapTo(predatorCenter.x + PREDATOR_RADIUS, predatorCenter.y, predatorCenter.z, 0f, 0f);
        drowned.setNoAi(true);
        drowned.setNoGravity(true);
        drowned.setInvulnerable(true);
        drowned.setSilent(true);
        drowned.setPersistenceRequired();
        level.addFreshEntity(drowned);
        predator = drowned;
        recorder.trackThreat(scenario, drowned);
    }

    private void forceChunks(PilotScenario scenario) {
        for (int cx = (scenario.x0() - 4) >> 4; cx <= (scenario.x0() + scenario.sizeX() + 4) >> 4; cx++) {
            for (int cz = (scenario.z0() - 4) >> 4; cz <= (scenario.z0() + scenario.sizeZ() + 4) >> 4; cz++) {
                level.setChunkForced(cx, cz, true);
            }
        }
    }

    private void spawn(PilotScenario scenario, PilotTerrain terrain) {
        for (PilotScenario.Spawn spawn : scenario.spawns()) {
            for (int i = 0; i < spawn.count(); i++) {
                var pos = randomWaterPosition(scenario, terrain);
                if (pos == null) {
                    continue;
                }

                var mob = spawn.type().create(level, EntitySpawnReason.COMMAND);
                if (mob == null) {
                    continue;
                }

                mob.snapTo(pos.getX() + 0.5, pos.getY() + 0.2, pos.getZ() + 0.5, random.nextFloat() * 360f, 0f);
                mob.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), EntitySpawnReason.COMMAND, null);
                mob.setPersistenceRequired();
                level.addFreshEntity(mob);
                recorder.track(scenario, mob, true);
            }
        }
    }

    private BlockPos randomWaterPosition(PilotScenario scenario, PilotTerrain terrain) {
        for (int attempt = 0; attempt < 64; attempt++) {
            int x = scenario.x0() + random.nextInt(scenario.sizeX());
            int z = scenario.z0() + random.nextInt(scenario.sizeZ());
            var candidates = new ArrayList<Integer>();
            for (int y = scenario.baseY(); y <= scenario.topY(); y++) {
                if (terrain.isWater(x, y, z) && !terrain.isSolid(x, y, z) && level.getBlockState(new BlockPos(x, y, z)).is(Blocks.WATER)) {
                    candidates.add(y);
                }
            }
            if (!candidates.isEmpty()) {
                return new BlockPos(x, candidates.get(random.nextInt(candidates.size())), z);
            }
        }
        return null;
    }
}
