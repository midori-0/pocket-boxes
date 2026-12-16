package dev.pocketboxes.transfer;

import dev.pocketboxes.block.BoxEntity;
import dev.pocketboxes.world.RoomDirectory;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;

import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.locks.LockSupport;

/** One in-flight offer per outlet. A negative receipt means that ownership is unresolved. */
public final class Delivery {
    private static final long QUEUED = -1;
    private static final long INSERTING = -2;
    private final AtomicLong receipt = new AtomicLong(QUEUED);
    private final int room;
    private final Direction face;
    private final Port.Offer offer;

    public Delivery(int room, Direction face, Port.Offer offer) {
        this.room = room;
        this.face = face;
        this.offer = offer;
    }

    public void deliver(MinecraftServer server) {
        if (!receipt.compareAndSet(QUEUED, INSERTING)) return;
        long accepted = 0;
        try {
            GlobalPos address = RoomDirectory.get(server).exterior(room);
            if (address == null) return;
            ServerLevel world = server.getLevel(address.dimension());
            if (world == null || !world.isLoaded(address.pos())) return;
            if (!(world.getBlockEntity(address.pos()) instanceof BoxEntity box) || box.room() != room) return;
            BlockPos target = address.pos().relative(face);
            if (world.isLoaded(target)) accepted = offer.insert(world, target, face.getOpposite());
        } finally {
            receipt.set(Math.max(0, accepted));
        }
    }

    public long receipt() {
        return receipt.get();
    }

    // On removal or serialization an unclaimed offer can be cancelled immediately.
    // A claimed offer must finish its one external insertion before storing the remainder.
    public long settle() {
        if (receipt.compareAndSet(QUEUED, 0)) return 0;
        while (receipt.get() == INSERTING) LockSupport.parkNanos(50_000);
        return receipt.get();
    }
}
