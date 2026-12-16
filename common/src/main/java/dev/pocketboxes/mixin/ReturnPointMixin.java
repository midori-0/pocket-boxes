package dev.pocketboxes.mixin;

import dev.pocketboxes.PocketBoxes;
import dev.pocketboxes.world.ReturnPoint;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerPlayer.class)
abstract class ReturnPointMixin implements ReturnPoint.Access {
    @Unique private static final String POCKETBOXES_RETURN = "pocketboxes:return";
    @Unique private ReturnPoint pocketboxes$point;

    @Override
    public ReturnPoint pocketboxes$returnPoint() {
        return pocketboxes$point;
    }

    @Override
    public void pocketboxes$setReturnPoint(ReturnPoint point) {
        pocketboxes$point = point;
    }

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void pocketboxes$save(CompoundTag data, CallbackInfo ci) {
        if (pocketboxes$point != null) {
            data.put(POCKETBOXES_RETURN, ReturnPoint.CODEC.encodeStart(NbtOps.INSTANCE, pocketboxes$point).getOrThrow());
        }
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void pocketboxes$load(CompoundTag data, CallbackInfo ci) {
        pocketboxes$point = data.contains(POCKETBOXES_RETURN)
                ? ReturnPoint.CODEC.parse(NbtOps.INSTANCE, data.get(POCKETBOXES_RETURN)).result().orElse(null)
                : null;
    }

    // All rooms share one dimension. A same-dimension teleport can leave the
    // room without calling setServerLevel.
    @Inject(method = "onChangedBlock", at = @At("HEAD"))
    private void pocketboxes$checkRoom(ServerLevel level, BlockPos pos, CallbackInfo ci) {
        if (pocketboxes$point != null && !pocketboxes$point.room().isInside(pos)) pocketboxes$point = null;
    }

    // A respawn creates a fresh ServerPlayer and does not copy this visit.
    @Inject(method = "setServerLevel", at = @At("TAIL"))
    private void pocketboxes$clearOnDeparture(ServerLevel destination, CallbackInfo ci) {
        if (destination.dimension() != PocketBoxes.POCKETS) pocketboxes$point = null;
    }
}
