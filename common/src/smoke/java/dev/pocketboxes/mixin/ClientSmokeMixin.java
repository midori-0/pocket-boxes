package dev.pocketboxes.mixin;

import dev.pocketboxes.test.WallModelTest;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
abstract class ClientSmokeMixin {
    @Inject(method = "onResourceLoadFinished", at = @At("TAIL"))
    private void pocketboxes$checkModels(CallbackInfo ci) {
        Minecraft client = (Minecraft) (Object) this;
        WallModelTest.run(client);
        client.stop();
    }
}
