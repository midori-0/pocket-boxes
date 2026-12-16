package dev.pocketboxes;

import dev.pocketboxes.block.BoxBlock;
import dev.pocketboxes.block.BoxEntity;
import dev.pocketboxes.block.HardWall;
import dev.pocketboxes.block.OutletBlock;
import dev.pocketboxes.block.OutletEntity;
import dev.pocketboxes.block.PortableBlock;
import dev.pocketboxes.block.Tier;
import dev.pocketboxes.transfer.Port;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.material.PushReaction;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.BiFunction;

public final class PocketBoxes {
    public static final String ID = "pocketboxes";
    public static final ResourceKey<Level> POCKETS = ResourceKey.create(Registries.DIMENSION, id("pockets"));
    public static final Map<String, Block> BLOCKS = new LinkedHashMap<>();
    public static final Map<String, BlockItem> ITEMS = new LinkedHashMap<>();
    public static Block hardWall;
    public static BlockEntityType<BoxEntity> boxType;
    public static BlockEntityType<OutletEntity> outletType;
    public static BiFunction<Port.Kind, Runnable, Port> createPort;

    private PocketBoxes() {}

    public static ResourceLocation id(String name) {
        return ResourceLocation.fromNamespaceAndPath(ID, name);
    }

    // Called during the appropriate registry phase on each loader.
    public static void createBlocks() {
        BLOCKS.put("pocket_box_wall", new Block(Block.Properties.of().strength(2, 6).sound(SoundType.DEEPSLATE)));
        hardWall = new HardWall(Block.Properties.of().strength(-1, 3600000).noLootTable()
                .pushReaction(PushReaction.BLOCK).lightLevel(state -> 15).sound(SoundType.METAL));
        BLOCKS.put("hard_pocket_box_wall", hardWall);
        for (Tier tier : Tier.values()) {
            BLOCKS.put(tier.id() + "_pocket_box", new BoxBlock(tier, machine()));
        }
        for (Port.Kind kind : Port.Kind.values()) {
            BLOCKS.put(kind.id() + "_outlet", new OutletBlock(kind, machine()));
        }
    }

    private static Block.Properties machine() {
        return Block.Properties.of().strength(3, 1200).pushReaction(PushReaction.BLOCK).sound(SoundType.METAL);
    }

    public static void createItems() {
        BLOCKS.forEach((name, block) -> ITEMS.put(name, new BlockItem(block,
                new Item.Properties().stacksTo(block instanceof PortableBlock ? 1 : 64))));
    }

    public static CreativeModeTab creativeTab(CreativeModeTab.Builder builder) {
        return builder.title(Component.translatable("itemGroup.pocketboxes"))
                .icon(() -> ITEMS.get("diamond_pocket_box").getDefaultInstance())
                .displayItems((parameters, output) -> ITEMS.values().forEach(output::accept))
                .build();
    }

    public static void createTypes() {
        boxType = BlockEntityType.Builder.of(BoxEntity::new, blocksOf(BoxBlock.class)).build(null);
        outletType = BlockEntityType.Builder.of(OutletEntity::new, blocksOf(OutletBlock.class)).build(null);
    }

    private static Block[] blocksOf(Class<? extends Block> type) {
        return BLOCKS.values().stream().filter(type::isInstance).toArray(Block[]::new);
    }
}
