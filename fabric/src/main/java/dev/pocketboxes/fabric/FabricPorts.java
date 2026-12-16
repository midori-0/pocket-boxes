package dev.pocketboxes.fabric;

import com.mojang.serialization.Codec;
import dev.pocketboxes.transfer.Port;
import net.fabricmc.fabric.api.lookup.v1.block.BlockApiLookup;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.TransferVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleVariantStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import team.reborn.energy.api.EnergyStorage;
import team.reborn.energy.api.base.SimpleEnergyStorage;

final class FabricPorts {
    static Port create(Port.Kind kind, Runnable dirty) {
        return switch (kind) {
            case ITEM -> new Items(dirty);
            case FLUID -> new Fluids(dirty);
            case ENERGY -> new Energy(dirty);
        };
    }

    private abstract static class Buffer<T extends TransferVariant<?>> extends SingleVariantStorage<T> implements Port {
        private final Runnable dirty;
        private final BlockApiLookup<Storage<T>, Direction> lookup;
        private final Codec<T> codec;

        Buffer(Runnable dirty, BlockApiLookup<Storage<T>, Direction> lookup, Codec<T> codec) {
            this.dirty = dirty;
            this.lookup = lookup;
            this.codec = codec;
        }

        @Override protected void onFinalCommit() { dirty.run(); }
        @Override protected boolean canExtract(T resource) { return false; }
        @Override public boolean supportsExtraction() { return false; }

        @Override
        public Offer snapshot() {
            if (amount == 0) return null;
            T resource = variant;
            long count = amount;
            var api = lookup;
            return (world, pos, side) -> {
                Storage<T> target = api.find(world, pos, side);
                if (target == null) return 0;
                try (Transaction tx = Transaction.openOuter()) {
                    long accepted = target.insert(resource, count, tx);
                    tx.commit();
                    return accepted;
                }
            };
        }

        @Override
        public void consume(long accepted) {
            amount -= accepted;
            if (amount == 0) variant = getBlankVariant();
        }

        @Override
        public void save(CompoundTag tag, HolderLookup.Provider provider) {
            if (amount > 0) writeNbt(this, codec, tag, provider);
        }

        @Override
        public void load(CompoundTag tag, HolderLookup.Provider provider) {
            if (tag.contains("variant")) readNbt(this, codec, this::getBlankVariant, tag, provider);
        }
    }

    static final class Items extends Buffer<ItemVariant> {
        Items(Runnable dirty) { super(dirty, ItemStorage.SIDED, ItemVariant.CODEC); }
        @Override protected ItemVariant getBlankVariant() { return ItemVariant.blank(); }
        @Override protected long getCapacity(ItemVariant item) {
            return item.getComponentMap().getOrDefault(DataComponents.MAX_STACK_SIZE, 64);
        }
    }

    static final class Fluids extends Buffer<FluidVariant> {
        Fluids(Runnable dirty) { super(dirty, FluidStorage.SIDED, FluidVariant.CODEC); }
        @Override protected FluidVariant getBlankVariant() { return FluidVariant.blank(); }
        @Override protected long getCapacity(FluidVariant fluid) { return BUCKETS * FluidConstants.BUCKET; }
    }

    static final class Energy extends SimpleEnergyStorage implements Port {
        private final Runnable dirty;

        Energy(Runnable dirty) {
            super(ENERGY_CAPACITY, ENERGY_CAPACITY, 0);
            this.dirty = dirty;
        }

        @Override protected void onFinalCommit() { dirty.run(); }
        @Override public void consume(long accepted) { amount -= accepted; }
        @Override public void save(CompoundTag tag, HolderLookup.Provider provider) { tag.putLong("Energy", amount); }
        @Override public void load(CompoundTag tag, HolderLookup.Provider provider) { amount = tag.getLong("Energy"); }

        @Override
        public Offer snapshot() {
            long count = amount;
            if (count == 0) return null;
            return (world, pos, side) -> {
                EnergyStorage target = EnergyStorage.SIDED.find(world, pos, side);
                if (target == null) return 0;
                try (Transaction tx = Transaction.openOuter()) {
                    long accepted = target.insert(count, tx);
                    tx.commit();
                    return accepted;
                }
            };
        }
    }
}
