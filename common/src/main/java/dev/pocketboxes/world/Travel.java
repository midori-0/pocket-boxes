package dev.pocketboxes.world;

import dev.pocketboxes.PocketBoxes;
import dev.pocketboxes.block.BoxEntity;
import dev.pocketboxes.sim.PocketWorker;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.levelgen.Heightmap;

public final class Travel {
    private Travel() {}

    public static void enter(ServerPlayer player, BoxEntity box) {
        ServerLevel outside = player.serverLevel();
        PocketWorker worker = PocketWorker.get(outside.getServer());
        if (worker == null || outside.dimension() == PocketBoxes.POCKETS) {
            player.displayClientMessage(Component.translatable("message.pocketboxes.unavailable"), true);
            return;
        }
        Room room = new Room(box.bind(), box.tier());
        ReturnPoint entry = ReturnPoint.capture(player, room);
        worker.execute(() -> {
            room.prepare(worker.level());
            BlockPos target = room.entrance(worker.level());
            worker.transfer(() -> {
                if (player.serverLevel() != outside || box.isRemoved() || !player.isAlive()
                        || !player.blockPosition().closerThan(box.getBlockPos(), 12)) return;
                if (target == null || !Room.safe(worker.level(), target)) {
                    player.displayClientMessage(Component.translatable("message.pocketboxes.blocked"), true);
                } else {
                    teleport(player, worker.level(), target);
                    if (player.serverLevel() == worker.level()) {
                        ((ReturnPoint.Access) player).pocketboxes$setReturnPoint(entry);
                    }
                }
            });
        });
    }

    public static void exit(ServerPlayer player) {
        PocketWorker worker = PocketWorker.get(player.serverLevel().getServer());
        if (worker == null || player.serverLevel() != worker.level()) return;
        worker.transfer(() -> {
            if (player.serverLevel() != worker.level() || !player.isAlive()) return;
            ReturnPoint entry = ((ReturnPoint.Access) player).pocketboxes$returnPoint();
            if (entry != null && entry.restore(player)) return;

            var server = worker.level().getServer();
            GlobalPos address = RoomDirectory.get(server).exterior(Room.at(player.blockPosition()));
            if (address != null) {
                ServerLevel outside = server.getLevel(address.dimension());
                if (outside != null) {
                    BlockPos top = address.pos().above();
                    for (BlockPos pos : BlockPos.withinManhattan(top, 3, 2, 3)) {
                        if (Room.safe(outside, pos)) {
                            teleport(player, outside, pos.immutable());
                            return;
                        }
                    }
                }
            }
            ServerLevel overworld = server.overworld();
            overworld.getChunkAt(overworld.getSharedSpawnPos());
            teleport(player, overworld, overworld.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    overworld.getSharedSpawnPos()));
        });
    }

    private static void teleport(ServerPlayer player, ServerLevel level, BlockPos pos) {
        player.stopRiding();
        player.teleportTo(level, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, player.getYRot(), 0);
        player.fallDistance = 0;
    }
}
