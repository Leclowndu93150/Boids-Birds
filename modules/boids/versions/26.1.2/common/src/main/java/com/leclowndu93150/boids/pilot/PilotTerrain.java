package com.leclowndu93150.boids.pilot;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.function.IntBinaryOperator;

public final class PilotTerrain {
    private final ServerLevel level;
    private final BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

    public PilotTerrain(ServerLevel level) {
        this.level = level;
    }

    public void set(int x, int y, int z, BlockState state) {
        level.setBlock(cursor.set(x, y, z), state, Block.UPDATE_CLIENTS);
    }

    public boolean isWater(int x, int y, int z) {
        return level.getFluidState(cursor.set(x, y, z)).is(FluidTags.WATER);
    }

    public boolean isSolid(int x, int y, int z) {
        cursor.set(x, y, z);
        return !level.getBlockState(cursor).getCollisionShape(level, cursor).isEmpty();
    }

    public void clear(int x0, int z0, int sizeX, int sizeZ, int fromY, int toY) {
        for (int x = x0 - 2; x < x0 + sizeX + 2; x++) {
            for (int z = z0 - 2; z < z0 + sizeZ + 2; z++) {
                for (int y = fromY; y <= toY; y++) {
                    set(x, y, z, Blocks.AIR.defaultBlockState());
                }
            }
        }
    }

    public void basin(int x0, int z0, int sizeX, int sizeZ, int baseY, int waterTop, IntBinaryOperator floorHeight) {
        var stone = Blocks.STONE.defaultBlockState();
        var water = Blocks.WATER.defaultBlockState();

        for (int x = x0 - 1; x <= x0 + sizeX; x++) {
            for (int z = z0 - 1; z <= z0 + sizeZ; z++) {
                var border = x < x0 || z < z0 || x >= x0 + sizeX || z >= z0 + sizeZ;
                var floor = border ? waterTop + 1 : Math.max(baseY, floorHeight.applyAsInt(x - x0, z - z0));

                for (int y = baseY; y <= floor; y++) {
                    set(x, y, z, stone);
                }
                for (int y = floor + 1; y <= waterTop; y++) {
                    set(x, y, z, water);
                }
            }
        }
    }

    public void tank(int x0, int z0, int sizeX, int sizeZ, int baseY, int depth) {
        basin(x0, z0, sizeX, sizeZ, baseY, baseY + depth, (x, z) -> baseY);
    }

    public void pillar(int x, int z, int fromY, int toY) {
        for (int y = fromY; y <= toY; y++) {
            set(x, y, z, Blocks.STONE.defaultBlockState());
        }
    }

    public void kelp(int x, int z, int fromY, int toY) {
        for (int y = fromY; y < toY; y++) {
            set(x, y, z, Blocks.KELP_PLANT.defaultBlockState());
        }
        set(x, toY, z, Blocks.KELP.defaultBlockState());
    }

    public void seagrass(int x, int y, int z) {
        set(x, y, z, Blocks.SEAGRASS.defaultBlockState());
    }
}
