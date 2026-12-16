package dev.pocketboxes.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.pocketboxes.PocketBoxes;
import dev.pocketboxes.sim.PocketWorker;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerGamePacketListenerImpl.class)
abstract class PlayerTickMixin {
    @Shadow public ServerPlayer player;

    @WrapMethod(method = "removePlayerFromWorld")
    private void pocketboxes$leave(Operation<Void> original) {
        PocketWorker.exclusive(player.serverLevel().getServer(), original::call);
    }

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void pocketboxes$playerTick(CallbackInfo ci) {
        if (player.level().dimension() == PocketBoxes.POCKETS) {
            PocketWorker worker = PocketWorker.get(player.serverLevel().getServer());
            if (worker != null && !worker.isWorker()) ci.cancel();
        }
    }
}
