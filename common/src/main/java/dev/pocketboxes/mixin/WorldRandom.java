package dev.pocketboxes.mixin;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.RandomSequences;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ServerLevel.class)
public interface WorldRandom {
    @Mutable @Accessor("randomSequences")
    void pocketboxes$random(RandomSequences sequences);
}
