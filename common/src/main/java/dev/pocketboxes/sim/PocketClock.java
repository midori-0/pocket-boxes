package dev.pocketboxes.sim;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;

public final class PocketClock extends SavedData {
    public interface Access {
        void pocketboxes$clock(PocketClock clock);
    }

    private volatile long time;

    private PocketClock(long time) {
        this.time = time;
    }

    static PocketClock install(ServerLevel level) {
        PocketClock clock = level.getDataStorage().computeIfAbsent(new Factory<>(
                () -> new PocketClock(level.getGameTime()),
                (data, registries) -> new PocketClock(data.getLong("Time")),
                DataFixTypes.SAVED_DATA_COMMAND_STORAGE), "pocketboxes_clock");
        ((Access) level).pocketboxes$clock(clock);
        return clock;
    }

    public long time() {
        return time;
    }

    void advance() {
        time++;
        setDirty();
    }

    @Override
    public CompoundTag save(CompoundTag data, HolderLookup.Provider registries) {
        data.putLong("Time", time);
        return data;
    }
}
