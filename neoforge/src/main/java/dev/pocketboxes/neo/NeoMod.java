package dev.pocketboxes.neo;

import dev.pocketboxes.PocketBoxes;
import dev.pocketboxes.sim.PocketWorker;
import dev.pocketboxes.world.ExitCommand;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

@Mod(PocketBoxes.ID)
public final class NeoMod {
    public NeoMod(IEventBus events) {
        if (FMLEnvironment.dist.isClient()) NeoClient.register(events);
        PocketBoxes.createPort = NeoPorts::create;
        PocketWorker.tickLevel = (level, time) -> {
            EventHooks.fireLevelTickPre(level, time);
            level.tick(time);
            EventHooks.fireLevelTickPost(level, time);
        };
        events.addListener(this::register);
        events.addListener(this::capabilities);
        events.addListener(this::creative);
        NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent event) -> ExitCommand.register(event.getDispatcher()));
    }

    private void register(RegisterEvent event) {
        event.register(Registries.BLOCK, registry -> {
            PocketBoxes.createBlocks();
            PocketBoxes.BLOCKS.forEach((id, block) -> registry.register(PocketBoxes.id(id), block));
        });
        event.register(Registries.ITEM, registry -> {
            PocketBoxes.createItems();
            PocketBoxes.ITEMS.forEach((id, item) -> registry.register(PocketBoxes.id(id), item));
        });
        event.register(Registries.CREATIVE_MODE_TAB, PocketBoxes.id("main"),
                () -> PocketBoxes.creativeTab(CreativeModeTab.builder()));
        event.register(Registries.BLOCK_ENTITY_TYPE, registry -> {
            PocketBoxes.createTypes();
            registry.register(PocketBoxes.id("box"), PocketBoxes.boxType);
            registry.register(PocketBoxes.id("outlet"), PocketBoxes.outletType);
        });
    }

    private void capabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, PocketBoxes.outletType,
                (outlet, side) -> outlet.port() instanceof NeoPorts.Items items ? items : null);
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, PocketBoxes.outletType,
                (outlet, side) -> outlet.port() instanceof NeoPorts.Fluids fluids ? fluids : null);
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, PocketBoxes.outletType,
                (outlet, side) -> outlet.port() instanceof NeoPorts.Energy energy ? energy : null);
    }

    private void creative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) PocketBoxes.ITEMS.values().forEach(event::accept);
    }
}
