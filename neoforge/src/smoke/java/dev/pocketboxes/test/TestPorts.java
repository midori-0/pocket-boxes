package dev.pocketboxes.test;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;

final class TestPorts {
    static void insert(ServerLevel level, BlockPos fluid, BlockPos energy) {
        var tank = level.getCapability(Capabilities.FluidHandler.BLOCK, fluid, Direction.UP);
        var power = level.getCapability(Capabilities.EnergyStorage.BLOCK, energy, Direction.UP);
        SmokeTest.require(tank.fill(new FluidStack(Fluids.WATER, 1234), FluidAction.EXECUTE) == 1234, "fluid rejected");
        SmokeTest.require(power.receiveEnergy(12345, false) == 12345, "energy rejected");
    }

    static boolean received(ServerLevel level, BlockPos box) {
        var tank = level.getCapability(Capabilities.FluidHandler.BLOCK, box.east(), Direction.WEST);
        var power = level.getCapability(Capabilities.EnergyStorage.BLOCK, box.south(), Direction.NORTH);
        return tank.getFluidInTank(0).getAmount() == 1234 && power.getEnergyStored() == 12345;
    }
}
