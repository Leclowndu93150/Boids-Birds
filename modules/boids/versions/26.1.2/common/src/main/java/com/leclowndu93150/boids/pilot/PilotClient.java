package com.leclowndu93150.boids.pilot;

import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.util.Locale;

public final class PilotClient {
    public static final boolean ENABLED = Boolean.getBoolean("pilot.client");

    private static final double RANGE = 128.0;

    private static final StringBuilder trace = new StringBuilder("tick,scenario,id,type,x,y,z,yaw,pitch,bodyYaw,headYaw\n");
    private static String scenario;
    private static int tick;
    private static boolean joined;

    private PilotClient() {
    }

    public static void onMessage(Component message) {
        var text = message.getString();
        if (text.startsWith(PilotDirector.VISIT_PREFIX)) {
            scenario = text.substring(PilotDirector.VISIT_PREFIX.length());
        }
    }

    public static void tick(Minecraft minecraft) {
        var level = minecraft.level;
        var player = minecraft.player;
        if (level == null || player == null) {
            return;
        }
        joined = true;
        tick++;
        if (scenario == null) {
            return;
        }
        for (Entity entity : level.entitiesForRendering()) {
            if (entity instanceof LivingEntity living && !(entity instanceof Player) && entity.distanceTo(player) < RANGE) {
                trace.append(tick).append(',').append(scenario).append(',').append(entity.getId()).append(',')
                    .append(BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).getPath()).append(',')
                    .append(format(entity.getX())).append(',').append(format(entity.getY())).append(',').append(format(entity.getZ())).append(',')
                    .append(format(entity.getYRot())).append(',').append(format(entity.getXRot())).append(',')
                    .append(format(living.yBodyRot)).append(',').append(format(living.getYHeadRot())).append('\n');
            }
        }
    }

    public static void disconnected(Minecraft minecraft) {
        if (!joined) {
            return;
        }
        joined = false;
        try {
            var directory = minecraft.gameDirectory.toPath().resolve("pilot-client");
            Files.createDirectories(directory);
            Files.writeString(directory.resolve("client-trace.csv"), trace);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        minecraft.stop();
    }

    private static String format(double value) {
        return String.format(Locale.ROOT, "%.3f", value);
    }
}
