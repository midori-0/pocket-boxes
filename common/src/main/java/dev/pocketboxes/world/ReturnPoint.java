package dev.pocketboxes.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.pocketboxes.PocketBoxes;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** A single visit, stored with the player so visitors to the same box get independent exits. */
public record ReturnPoint(BoundingBox room, ResourceKey<Level> dimension, Vec3 position, float yaw, float pitch) {
    public static final Codec<ReturnPoint> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            BoundingBox.CODEC.fieldOf("room").forGetter(ReturnPoint::room),
            Level.RESOURCE_KEY_CODEC.fieldOf("dimension").forGetter(ReturnPoint::dimension),
            Vec3.CODEC.fieldOf("position").forGetter(ReturnPoint::position),
            Codec.FLOAT.fieldOf("yaw").forGetter(ReturnPoint::yaw),
            Codec.FLOAT.fieldOf("pitch").forGetter(ReturnPoint::pitch)
    ).apply(instance, ReturnPoint::new));

    public interface Access {
        ReturnPoint pocketboxes$returnPoint();
        void pocketboxes$setReturnPoint(ReturnPoint point);
    }

    static ReturnPoint capture(ServerPlayer player, Room room) {
        return new ReturnPoint(room.bounds(), player.level().dimension(), player.position(), player.getYRot(), player.getXRot());
    }

    boolean restore(ServerPlayer player) {
        if (!room.isInside(player.blockPosition()) || dimension == PocketBoxes.POCKETS) return false;
        ServerLevel outside = player.serverLevel().getServer().getLevel(dimension);
        if (outside == null || !outside.getWorldBorder().isWithinBounds(position)) return false;

        // The outside chunk may have unloaded, or someone may have built over the entry spot.
        BlockPos feet = BlockPos.containing(position);
        outside.getChunkAt(feet);
        AABB bounds = player.getBoundingBox().move(position.subtract(player.position()));
        if (!outside.noCollision(player, bounds)) return false;

        player.stopRiding();
        player.teleportTo(outside, position.x, position.y, position.z, yaw, pitch);
        player.fallDistance = 0;
        return true;
    }
}
