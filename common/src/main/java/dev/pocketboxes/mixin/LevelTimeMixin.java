package dev.pocketboxes.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.pocketboxes.sim.PocketClock;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Level.class)
abstract class LevelTimeMixin implements PocketClock.Access {
    @Unique private PocketClock pocketboxes$time;

    @Override
    public void pocketboxes$clock(PocketClock clock) {
        pocketboxes$time = clock;
    }

    @ModifyReturnValue(method = "getGameTime", at = @At("RETURN"))
    private long pocketboxes$gameTime(long vanilla) {
        return pocketboxes$time == null ? vanilla : pocketboxes$time.time();
    }
}
