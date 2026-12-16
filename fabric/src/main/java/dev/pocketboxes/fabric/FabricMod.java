package dev.pocketboxes.fabric;

import dev.pocketboxes.PocketBoxes;
import dev.pocketboxes.world.ExitCommand;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.CreativeModeTabs;
import team.reborn.energy.api.EnergyStorage;

public final class FabricMod implements ModInitializer {
    @Override
    public void onInitialize() {
        PocketBoxes.createPort = FabricPorts::create;
        PocketBoxes.createBlocks();
        PocketBoxes.BLOCKS.forEach((id, block) -> Registry.register(BuiltInRegistries.BLOCK, PocketBoxes.id(id), block));
        PocketBoxes.createItems();
        PocketBoxes.ITEMS.forEach((id, item) -> Registry.register(BuiltInRegistries.ITEM, PocketBoxes.id(id), item));
        PocketBoxes.createTypes();
        Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, PocketBoxes.id("box"), PocketBoxes.boxType);
        Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, PocketBoxes.id("outlet"), PocketBoxes.outletType);
        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, PocketBoxes.id("main"),
                PocketBoxes.creativeTab(FabricItemGroup.builder()));
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.FUNCTIONAL_BLOCKS).register(
                entries -> PocketBoxes.ITEMS.values().forEach(entries::accept));
        CommandRegistrationCallback.EVENT.register((dispatcher, registries, environment) -> ExitCommand.register(dispatcher));

        ItemStorage.SIDED.registerForBlockEntity((outlet, side) ->
                outlet.port() instanceof FabricPorts.Items items ? items : null, PocketBoxes.outletType);
        FluidStorage.SIDED.registerForBlockEntity((outlet, side) ->
                outlet.port() instanceof FabricPorts.Fluids fluids ? fluids : null, PocketBoxes.outletType);
        EnergyStorage.SIDED.registerForBlockEntity((outlet, side) ->
                outlet.port() instanceof FabricPorts.Energy energy ? energy : null, PocketBoxes.outletType);
    }
}
