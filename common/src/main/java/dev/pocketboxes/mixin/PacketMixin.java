package dev.pocketboxes.mixin;

import dev.pocketboxes.PocketBoxes;
import dev.pocketboxes.sim.PocketWorker;
import net.minecraft.network.PacketListener;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketUtils;
import net.minecraft.network.protocol.game.ServerboundClientCommandPacket;
import net.minecraft.network.protocol.game.ServerboundTeleportToEntityPacket;
import net.minecraft.server.RunningOnDifferentThreadException;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PacketUtils.class)
abstract class PacketMixin {
    @Inject(method = "ensureRunningOnSameThread(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;Lnet/minecraft/server/level/ServerLevel;)V",
            at = @At("HEAD"), cancellable = true)
    private static <T extends PacketListener> void pocketboxes$route(Packet<T> packet, T listener,
                                                                     ServerLevel level, CallbackInfo ci) {
        if (level.dimension() != PocketBoxes.POCKETS || !(listener instanceof ServerGamePacketListenerImpl game)) return;
        PocketWorker worker = PocketWorker.get(level.getServer());
        if (worker == null || worker.isExclusive()) return;
        if (worker.isWorker()) {
            ci.cancel();
            return;
        }
        Runnable handle = () -> {
            if (!listener.shouldHandleMessage(packet)) return;
            if (game.player.serverLevel() != level) {
                level.getServer().execute(() -> packet.handle(listener));
                return;
            }
            try {
                packet.handle(listener);
            } catch (Exception error) {
                listener.onPacketError(packet, error);
            }
        };
        if (packet instanceof ServerboundClientCommandPacket || packet instanceof ServerboundTeleportToEntityPacket) {
            worker.transfer(handle);
        } else {
            worker.execute(handle);
        }
        throw RunningOnDifferentThreadException.RUNNING_ON_DIFFERENT_THREAD;
    }
}
