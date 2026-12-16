package dev.pocketboxes.client;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;

import static net.minecraft.core.Direction.*;

/** Six four-bit masks, ordered by each face's texture coordinates (top, right, bottom, left). */
public final class WallConnections {
    private static final Direction[] FACES = Direction.values();
    private static final Direction[][] EDGES = new Direction[FACES.length][];

    static {
        EDGES[UP.ordinal()] = new Direction[]{NORTH, EAST, SOUTH, WEST};
        EDGES[DOWN.ordinal()] = new Direction[]{SOUTH, EAST, NORTH, WEST};
        EDGES[NORTH.ordinal()] = new Direction[]{UP, WEST, DOWN, EAST};
        EDGES[SOUTH.ordinal()] = new Direction[]{UP, EAST, DOWN, WEST};
        EDGES[WEST.ordinal()] = new Direction[]{UP, SOUTH, DOWN, NORTH};
        EDGES[EAST.ordinal()] = new Direction[]{UP, NORTH, DOWN, SOUTH};
    }

    private WallConnections() {}

    public static int scan(BlockGetter world, BlockPos pos, Block wall) {
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        int neighbors = 0;
        for (Direction direction : FACES) {
            if (world.getBlockState(cursor.setWithOffset(pos, direction)).is(wall)) {
                neighbors |= 1 << direction.ordinal();
            }
        }
        if (neighbors == 0 || neighbors == 63) return 0;

        int connections = 0;
        for (Direction face : FACES) {
            if ((neighbors & (1 << face.ordinal())) != 0) continue;
            Direction[] edges = EDGES[face.ordinal()];
            for (int i = 0; i < edges.length; i++) {
                Direction edge = edges[i];
                if ((neighbors & (1 << edge.ordinal())) == 0) continue;
                // Keep the trim at an inside corner, where the neighboring face is hidden.
                cursor.setWithOffset(pos, edge).move(face);
                if (!world.getBlockState(cursor).is(wall)) connections |= 1 << (face.ordinal() * 4 + i);
            }
        }
        return connections;
    }

    public static int mask(int connections, Direction face) {
        return (connections >>> (face.ordinal() * 4)) & 15;
    }
}
