package com.leclowndu93150.boids;

import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public final class Steering {
    private static final double OBSTACLE_PROBE_DISTANCE = 1.0;
    private static final double MIN_STEERABLE_SPEED_SQR = 0.01;
    private static final float MIN_VERTICAL_CORRECTION = 0.1f;

    private Steering() {}

    public static Vec3 flee(Mob mob, double range) {
        return flee(mob, range, List.of());
    }

    public static Vec3 flee(Mob mob, double range, List<? extends Entity> threats) {
        var away = Vec3.ZERO;

        LivingEntity attacker = mob.getLastHurtByMob();
        if (attacker != null) {
            away = awayFrom(mob, attacker);
        }

        Player player = mob.level().getNearestPlayer(mob, range);
        if (player != null && player != attacker && mob.hasLineOfSight(player)) {
            away = away.add(awayFrom(mob, player).scale(1.0 - mob.distanceTo(player) / range));
        }

        for (Entity threat : threats) {
            var distance = mob.distanceTo(threat);
            if (threat != attacker && threat.isAlive() && distance < range) {
                away = away.add(awayFrom(mob, threat).scale(1.0 - distance / range));
            }
        }

        return away;
    }

    public static Vec3 avoidObstacles(Mob mob, boolean aquatic) {
        var level = mob.level();
        var center = mob.getBoundingBox().getCenter();
        var push = Vec3.ZERO;

        for (Direction direction : Direction.Plane.HORIZONTAL) {
            var probe = BlockPos.containing(
                center.x + direction.getStepX() * OBSTACLE_PROBE_DISTANCE,
                center.y,
                center.z + direction.getStepZ() * OBSTACLE_PROBE_DISTANCE
            );
            if (isObstacle(level, probe, aquatic)) {
                push = push.subtract(direction.getStepX(), 0, direction.getStepZ());
            }
        }

        return push;
    }

    public static void stayInWater(Mob mob) {
        var level = mob.level();
        var blockPos = mob.blockPosition();
        var amount = Math.max(MIN_VERTICAL_CORRECTION, Mth.abs((float) mob.getDeltaMovement().y));

        if (level.getBlockState(blockPos.below(1)).getFluidState().isEmpty()) {
            mob.addDeltaMovement(new Vec3(0, amount, 0));
        }

        if (level.getBlockState(blockPos.above(2)).getFluidState().isEmpty()) {
            mob.addDeltaMovement(new Vec3(0, -amount, 0));
        }
    }

    public static void limitSpeed(Mob mob, double minSpeed, double maxSpeed) {
        var velocity = mob.getDeltaMovement();
        var speed = velocity.length();

        if (velocity.lengthSqr() < MIN_STEERABLE_SPEED_SQR) {
            return;
        }

        if (speed < minSpeed) {
            velocity = velocity.scale(minSpeed / speed);
        } else if (speed > maxSpeed) {
            velocity = velocity.scale(maxSpeed / speed);
        }

        mob.setDeltaMovement(velocity);
        mob.lookAt(EntityAnchorArgument.Anchor.EYES, mob.getEyePosition().add(velocity.scale(3)));
    }

    private static Vec3 awayFrom(Mob mob, Entity threat) {
        return mob.position().subtract(threat.position()).normalize();
    }

    private static boolean isObstacle(Level level, BlockPos pos, boolean aquatic) {
        if (aquatic) {
            return !level.getFluidState(pos).is(FluidTags.WATER);
        }
        return !level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
    }
}
