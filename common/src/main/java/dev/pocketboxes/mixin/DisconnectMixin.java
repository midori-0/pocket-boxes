package dev.pocketboxes.mixin;

import dev.pocketboxes.sim.PocketWorker;
import net.minecraft.network.DisconnectionDetails;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerCommonPacketListenerImpl;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerCommonPacketListenerImpl.class)
abstract class DisconnectMixin {
    @Shadow @Final protected MinecraftServer server;
    @Shadow public abstract void disconnect(DisconnectionDetails details);

    // Vanilla disconnect uses executeBlocking. Return control to the simulation
    // before player removal requests exclusive access to the level.
    @Inject(method = "disconnect(Lnet/minecraft/network/DisconnectionDetails;)V", at = @At("HEAD"), cancellable = true)
    private void pocketboxes$disconnect(DisconnectionDetails details, CallbackInfo ci) {
        PocketWorker worker = PocketWorker.get(server);
        if (worker != null && worker.isWorker()) {
            server.execute(() -> disconnect(details));
            ci.cancel();
        }
    }
}
