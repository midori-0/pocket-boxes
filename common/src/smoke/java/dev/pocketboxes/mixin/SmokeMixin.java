package dev.pocketboxes.mixin;

import dev.pocketboxes.test.SmokeTest;
import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.BooleanSupplier;

@Mixin(MinecraftServer.class)
abstract class SmokeMixin {
    @Unique private final SmokeTest pocketboxes$test = new SmokeTest();

    @Inject(method = "tickChildren", at = @At("TAIL"))
    private void pocketboxes$check(BooleanSupplier time, CallbackInfo ci) {
        pocketboxes$test.step((MinecraftServer) (Object) this);
    }
}
