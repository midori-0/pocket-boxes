package dev.pocketboxes.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.pocketboxes.PocketBoxes;
import dev.pocketboxes.sim.PocketWorker;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.PlayerChunkSender;
import net.minecraft.util.profiling.InactiveProfiler;
import net.minecraft.util.profiling.ProfilerFiller;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.BooleanSupplier;

@Mixin(MinecraftServer.class)
abstract class ServerMixin implements PocketWorker.Access {
    @Unique private volatile PocketWorker pocketboxes$worker;

    @Override
    public PocketWorker pocketboxes$worker() {
        return pocketboxes$worker;
    }

    @Inject(method = "tickChildren", at = @At("HEAD"))
    private void pocketboxes$poll(BooleanSupplier time, CallbackInfo ci) {
        if (pocketboxes$worker == null) {
            ServerLevel level = ((MinecraftServer) (Object) this).getLevel(PocketBoxes.POCKETS);
            if (level != null) {
                pocketboxes$worker = new PocketWorker(level);
                pocketboxes$worker.start();
            }
        } else {
            pocketboxes$worker.poll();
        }
    }

    @WrapOperation(method = "tickChildren", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/level/ServerLevel;tick(Ljava/util/function/BooleanSupplier;)V"))
    private void pocketboxes$tick(ServerLevel level, BooleanSupplier time, Operation<Void> original) {
        if (level.dimension() != PocketBoxes.POCKETS) original.call(level, time);
    }

    @WrapOperation(method = "pollTaskInternal", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/level/ServerChunkCache;pollTask()Z"))
    private boolean pocketboxes$pollChunk(ServerChunkCache chunks, Operation<Boolean> original) {
        if (pocketboxes$worker != null && chunks == pocketboxes$worker.level().getChunkSource()
                && !pocketboxes$worker.isExclusive()) return false;
        return original.call(chunks);
    }

    @ModifyReturnValue(method = "getProfiler", at = @At("RETURN"))
    private ProfilerFiller pocketboxes$profiler(ProfilerFiller vanilla) {
        PocketWorker worker = pocketboxes$worker;
        return worker != null && worker.isWorker() ? InactiveProfiler.INSTANCE : vanilla;
    }

    @WrapOperation(method = "tickChildren", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/network/PlayerChunkSender;sendNextChunks(Lnet/minecraft/server/level/ServerPlayer;)V"))
    private void pocketboxes$send(PlayerChunkSender sender, ServerPlayer player, Operation<Void> original) {
        if (player.level().dimension() != PocketBoxes.POCKETS) original.call(sender, player);
    }

    @WrapMethod(method = "saveEverything")
    private boolean pocketboxes$save(boolean silent, boolean flush, boolean force, Operation<Boolean> original) {
        return PocketWorker.exclusive((MinecraftServer) (Object) this, () -> original.call(silent, flush, force));
    }

    @Inject(method = "stopServer", at = @At("HEAD"))
    private void pocketboxes$stop(CallbackInfo ci) {
        if (pocketboxes$worker != null) {
            pocketboxes$worker.close();
            pocketboxes$worker = null;
        }
    }
}
