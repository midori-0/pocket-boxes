package dev.pocketboxes.test;

import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.material.Fluids;
import team.reborn.energy.api.EnergyStorage;

final class TestPorts {
    static void insert(ServerLevel level, BlockPos fluid, BlockPos energy) {
        try (Transaction tx = Transaction.openOuter()) {
            var tank = FluidStorage.SIDED.find(level, fluid, Direction.UP);
            var power = EnergyStorage.SIDED.find(level, energy, Direction.UP);
            SmokeTest.require(tank.insert(FluidVariant.of(Fluids.WATER), 96321, tx) == 96321, "fluid rejected");
            SmokeTest.require(power.insert(12345, tx) == 12345, "energy rejected");
            tx.commit();
        }
    }

    static boolean received(ServerLevel level, BlockPos box) {
        var tank = FluidStorage.SIDED.find(level, box.east(), Direction.WEST);
        var power = EnergyStorage.SIDED.find(level, box.south(), Direction.NORTH);
        return tank.iterator().next().getAmount() == 96321 && power.getAmount() == 12345;
    }
}
