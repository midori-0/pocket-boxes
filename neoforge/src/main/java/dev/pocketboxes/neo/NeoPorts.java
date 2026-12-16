package dev.pocketboxes.neo;

import dev.pocketboxes.transfer.Port;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.EnergyStorage;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.items.ItemStackHandler;

final class NeoPorts {
    static Port create(Port.Kind kind, Runnable dirty) {
        return switch (kind) {
            case ITEM -> new Items(dirty);
            case FLUID -> new Fluids(dirty);
            case ENERGY -> new Energy(dirty);
        };
    }

    static final class Items extends ItemStackHandler implements Port {
        private final Runnable dirty;

        Items(Runnable dirty) { this.dirty = dirty; }

        @Override protected void onContentsChanged(int slot) { dirty.run(); }
        @Override public ItemStack extractItem(int slot, int amount, boolean simulate) { return ItemStack.EMPTY; }
        @Override public void consume(long accepted) { super.extractItem(0, (int) accepted, false); }

        @Override
        public Offer snapshot() {
            if (getStackInSlot(0).isEmpty()) return null;
            ItemStack stack = getStackInSlot(0).copy();
            return (world, pos, side) -> {
                var target = world.getCapability(Capabilities.ItemHandler.BLOCK, pos, side);
                if (target == null) return 0;
                return stack.getCount() - ItemHandlerHelper.insertItemStacked(target, stack, false).getCount();
            };
        }

        @Override
        public void save(CompoundTag tag, HolderLookup.Provider provider) {
            if (!getStackInSlot(0).isEmpty()) tag.put("Stack", getStackInSlot(0).save(provider));
        }

        @Override
        public void load(CompoundTag tag, HolderLookup.Provider provider) {
            stacks.set(0, ItemStack.parseOptional(provider, tag.getCompound("Stack")));
        }
    }

    static final class Fluids extends FluidTank implements Port {
        private final Runnable dirty;

        Fluids(Runnable dirty) {
            super(BUCKETS * FluidType.BUCKET_VOLUME);
            this.dirty = dirty;
        }

        @Override protected void onContentsChanged() { dirty.run(); }
        @Override public FluidStack drain(int amount, FluidAction action) { return FluidStack.EMPTY; }
        @Override public FluidStack drain(FluidStack stack, FluidAction action) { return FluidStack.EMPTY; }
        @Override public void consume(long accepted) { super.drain((int) accepted, FluidAction.EXECUTE); }
        @Override public void save(CompoundTag tag, HolderLookup.Provider provider) { writeToNBT(provider, tag); }
        @Override public void load(CompoundTag tag, HolderLookup.Provider provider) { readFromNBT(provider, tag); }

        @Override
        public Offer snapshot() {
            if (fluid.isEmpty()) return null;
            FluidStack stack = fluid.copy();
            return (world, pos, side) -> {
                var target = world.getCapability(Capabilities.FluidHandler.BLOCK, pos, side);
                return target == null ? 0 : target.fill(stack, FluidAction.EXECUTE);
            };
        }
    }

    static final class Energy extends EnergyStorage implements Port {
        private final Runnable dirty;

        Energy(Runnable dirty) {
            super(ENERGY_CAPACITY, ENERGY_CAPACITY, 0);
            this.dirty = dirty;
        }

        @Override
        public int receiveEnergy(int amount, boolean simulate) {
            int received = super.receiveEnergy(amount, simulate);
            if (!simulate && received > 0) dirty.run();
            return received;
        }

        @Override public void consume(long accepted) { energy -= (int) accepted; }
        @Override public void save(CompoundTag tag, HolderLookup.Provider provider) { tag.putInt("Energy", energy); }
        @Override public void load(CompoundTag tag, HolderLookup.Provider provider) { energy = tag.getInt("Energy"); }

        @Override
        public Offer snapshot() {
            int count = energy;
            if (count == 0) return null;
            return (world, pos, side) -> {
                var target = world.getCapability(Capabilities.EnergyStorage.BLOCK, pos, side);
                return target == null ? 0 : target.receiveEnergy(count, false);
            };
        }
    }
}
