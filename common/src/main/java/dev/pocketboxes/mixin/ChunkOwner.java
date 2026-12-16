package dev.pocketboxes.mixin;

import net.minecraft.server.level.ServerChunkCache;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ServerChunkCache.class)
public interface ChunkOwner {
    @Mutable @Accessor("mainThread")
    void pocketboxes$thread(Thread owner);
}
