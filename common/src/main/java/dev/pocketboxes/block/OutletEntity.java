package dev.pocketboxes.block;

import dev.pocketboxes.PocketBoxes;
import dev.pocketboxes.sim.PocketWorker;
import dev.pocketboxes.transfer.Delivery;
import dev.pocketboxes.transfer.Port;
import dev.pocketboxes.world.Room;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public final class OutletEntity extends BlockEntity {
    private static final Direction[] FACES = {Direction.NORTH, Direction.EAST, Direction.SOUTH,
            Direction.WEST, Direction.UP, Direction.DOWN};
    private final Port port;
    private final int room;
    private Delivery pending;
    private int selection;
    private int cooldown;

    public OutletEntity(BlockPos pos, BlockState state) {
        super(PocketBoxes.outletType, pos, state);
        room = Room.at(pos);
        port = PocketBoxes.createPort.apply(((OutletBlock) state.getBlock()).kind, this::setChanged);
    }

    public Port port() {
        return port;
    }

    public Direction face() {
        return FACES[selection];
    }

    public Direction cycle() {
        finishPending();
        selection = (selection + 1) % FACES.length;
        cooldown = 0;
        setChanged();
        return face();
    }

    public void tick() {
        if (pending != null) {
            long accepted = pending.receipt();
            if (accepted < 0) return;
            pending = null;
            if (accepted > 0) consume(accepted);
            else cooldown = 10;
        }
        if (cooldown > 0) {
            cooldown--;
            return;
        }
        Port.Offer offer = port.snapshot();
        if (offer == null) return;
        PocketWorker worker = PocketWorker.get(level.getServer());
        if (worker != null) {
            pending = new Delivery(room, face(), offer);
            worker.submit(pending);
        }
    }

    private void consume(long accepted) {
        port.consume(accepted);
        setChanged();
    }

    private void finishPending() {
        if (pending == null) return;
        long accepted = pending.settle();
        pending = null;
        if (accepted > 0) consume(accepted);
    }

    @Override
    public void setRemoved() {
        finishPending();
        super.setRemoved();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        finishPending();
        tag.putInt("Face", selection);
        port.save(tag, registries);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        selection = Math.floorMod(tag.getInt("Face"), FACES.length);
        port.load(tag, registries);
    }
}
