package dev.pocketboxes.transfer;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;

import java.util.Locale;

/** Input-only pocket buffer. Only a detached offer may travel to the server thread. */
public interface Port {
    int ENERGY_CAPACITY = 64_000;
    int BUCKETS = 8;

    enum Kind {
        ITEM, FLUID, ENERGY;

        public String id() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    @FunctionalInterface
    interface Offer {
        long insert(ServerLevel level, BlockPos target, Direction side);
    }

    Offer snapshot();
    void consume(long accepted);
    void save(CompoundTag tag, HolderLookup.Provider registries);
    void load(CompoundTag tag, HolderLookup.Provider registries);
}
