package dev.pocketboxes.world;

import dev.pocketboxes.PocketBoxes;
import dev.pocketboxes.block.Tier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import java.util.Comparator;

/** Each cell starts at a chunk boundary. Even the largest shell fits in four chunks. */
public final class Room {
    private static final int STEP = 256;
    private static final int FLOOR = 64;
    private static final TicketType<ChunkPos> ACTIVE = TicketType.create("pocketboxes",
            Comparator.comparingLong(ChunkPos::toLong), 120);

    private final int id;
    private final Tier tier;
    private final BlockPos origin;
    private final ChunkPos[] chunks;

    public Room(int id, Tier tier) {
        this.id = id;
        this.tier = tier;
        origin = new BlockPos((id & 65535) * STEP, FLOOR, (id >>> 16) * STEP);
        int width = ((tier.size + 1) >> 4) + 1;
        chunks = new ChunkPos[width * width];
        for (int x = 0; x < width; x++) {
            for (int z = 0; z < width; z++) {
                chunks[x * width + z] = new ChunkPos((origin.getX() >> 4) + x, (origin.getZ() >> 4) + z);
            }
        }
    }

    public int id() { return id; }
    public Tier tier() { return tier; }
    public BlockPos origin() { return origin; }

    public BoundingBox bounds() {
        int end = tier.size + 1;
        return BoundingBox.fromCorners(origin, origin.offset(end, end, end));
    }

    public static int at(BlockPos pos) {
        int x = Math.floorDiv(pos.getX(), STEP);
        int z = Math.floorDiv(pos.getZ(), STEP);
        if (x < 0 || x >= 65536 || z < 0 || z >= 32768) return 0;
        return (z << 16) | x;
    }

    public void renew(ServerLevel level) {
        for (ChunkPos chunk : chunks) {
            level.getChunkSource().addRegionTicket(ACTIVE, chunk, 2, chunk);
        }
    }

    public void prepare(ServerLevel level) {
        renew(level);
        BlockPos base = origin();
        if (level.getBlockState(base).is(PocketBoxes.hardWall)) return;
        BlockState wall = PocketBoxes.hardWall.defaultBlockState();
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        int end = tier.size + 1;
        // Walk the six faces exactly once, leaving every interior block untouched.
        for (int y = 0; y <= end; y++) {
            for (int x = 0; x <= end; x++) {
                int stride = y == 0 || y == end || x == 0 || x == end ? 1 : end;
                for (int z = 0; z <= end; z += stride) {
                    cursor.setWithOffset(base, x, y, z);
                    level.setBlock(cursor, wall, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                }
            }
        }
    }

    public BlockPos entrance(ServerLevel level) {
        BlockPos base = origin();
        int mid = (tier.size + 1) / 2;
        BlockPos center = base.offset(mid, 1, mid);
        if (safe(level, center)) return center;
        for (BlockPos pos : BlockPos.betweenClosed(base.offset(1, 1, 1), base.offset(tier.size, tier.size - 1, tier.size))) {
            if (safe(level, pos)) return pos.immutable();
        }
        return null;
    }

    public static boolean safe(ServerLevel level, BlockPos pos) {
        BlockPos floor = pos.below();
        return level.getBlockState(pos).isAir() && level.getBlockState(pos.above()).isAir()
                && level.getBlockState(floor).isFaceSturdy(level, floor, Direction.UP)
                && level.getWorldBorder().isWithinBounds(pos);
    }
}
