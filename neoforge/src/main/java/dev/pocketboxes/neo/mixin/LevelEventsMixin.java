package dev.pocketboxes.neo.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import dev.pocketboxes.PocketBoxes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.function.BooleanSupplier;

@Mixin(MinecraftServer.class)
abstract class LevelEventsMixin {
    @WrapWithCondition(method = "tickChildren", at = {
            @At(value = "INVOKE", target = "Lnet/neoforged/neoforge/event/EventHooks;fireLevelTickPre(Lnet/minecraft/world/level/Level;Ljava/util/function/BooleanSupplier;)V"),
            @At(value = "INVOKE", target = "Lnet/neoforged/neoforge/event/EventHooks;fireLevelTickPost(Lnet/minecraft/world/level/Level;Ljava/util/function/BooleanSupplier;)V")
    })
    private boolean pocketboxes$events(Level level, BooleanSupplier time) {
        return level.dimension() != PocketBoxes.POCKETS;
    }
}
