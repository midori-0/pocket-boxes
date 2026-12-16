package dev.pocketboxes.mixin;

import net.minecraft.world.level.block.RedStoneWireBlock;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Vanilla temporarily suppresses wire power on a shared block singleton. */
@Mixin(RedStoneWireBlock.class)
abstract class WireMixin {
    @Unique private static final ThreadLocal<Boolean> pocketboxes$signal = ThreadLocal.withInitial(() -> true);

    @Redirect(method = "calculateTargetStrength", at = @At(value = "FIELD",
            target = "Lnet/minecraft/world/level/block/RedStoneWireBlock;shouldSignal:Z", opcode = Opcodes.PUTFIELD))
    private void pocketboxes$setPower(RedStoneWireBlock wire, boolean value) {
        pocketboxes$signal.set(value);
    }

    @Redirect(method = {"getDirectSignal", "getSignal", "isSignalSource"}, at = @At(value = "FIELD",
            target = "Lnet/minecraft/world/level/block/RedStoneWireBlock;shouldSignal:Z", opcode = Opcodes.GETFIELD))
    private boolean pocketboxes$getPower(RedStoneWireBlock wire) {
        return pocketboxes$signal.get();
    }
}
