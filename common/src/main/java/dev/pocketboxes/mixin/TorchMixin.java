package dev.pocketboxes.mixin;

import net.minecraft.world.level.block.RedstoneTorchBlock;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Collections;
import java.util.Map;

@Mixin(RedstoneTorchBlock.class)
abstract class TorchMixin {
    @Mutable @Shadow @Final private static Map<?, ?> RECENT_TOGGLES;

    @Inject(method = "<clinit>", at = @At("TAIL"))
    private static void pocketboxes$guardToggles(CallbackInfo ci) {
        RECENT_TOGGLES = Collections.synchronizedMap(RECENT_TOGGLES);
    }
}
