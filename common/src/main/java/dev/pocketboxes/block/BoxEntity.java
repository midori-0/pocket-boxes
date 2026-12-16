package dev.pocketboxes.block;

import dev.pocketboxes.PocketBoxes;
import dev.pocketboxes.sim.PocketWorker;
import dev.pocketboxes.world.Room;
import dev.pocketboxes.world.RoomDirectory;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public final class BoxEntity extends BlockEntity {
    private int room;
    private int refreshIn;
    private PocketWorker.Renewal renewal;

    public BoxEntity(BlockPos pos, BlockState state) {
        super(PocketBoxes.boxType, pos, state);
    }

    public int room() {
        return room;
    }

    public Tier tier() {
        return ((BoxBlock) getBlockState().getBlock()).tier;
    }

    public int bind() {
        ServerLevel world = (ServerLevel) level;
        int assigned = RoomDirectory.get(world.getServer()).attach(room, world.dimension(), worldPosition, tier());
        if (room != assigned) {
            room = assigned;
            renewal = null;
            setChanged();
        }
        return room;
    }

    public void detach() {
        if (room > 0 && level instanceof ServerLevel world && world.dimension() != PocketBoxes.POCKETS) {
            RoomDirectory.get(world.getServer()).detach(room, world.dimension(), worldPosition);
        }
    }

    public void keepActive() {
        if (room == 0 || --refreshIn > 0) return;
        if (renewal == null) {
            PocketWorker worker = PocketWorker.get(level.getServer());
            if (worker == null) return;
            renewal = worker.new Renewal(new Room(bind(), tier()));
        }
        renewal.request();
        refreshIn = 40;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (room > 0) tag.putInt("Room", room);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        room = Math.max(0, tag.getInt("Room"));
        renewal = null;
    }
}
