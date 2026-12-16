package dev.pocketboxes.test;

import dev.pocketboxes.PocketBoxes;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.ColorResolver;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.lighting.LevelLightEngine;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;

import static dev.pocketboxes.test.SmokeTest.require;

/** A horizontal sheet sampled through the client's active block model after the first reload. */
public record WallModelTest(BlockState wall) implements BlockAndTintGetter {
    public static void run(Minecraft client) {
        for (String name : new String[]{"pocket_box_wall", "hard_pocket_box_wall"}) {
            var state = PocketBoxes.BLOCKS.get(name).defaultBlockState();
            var model = client.getBlockRenderer().getBlockModel(state);
            var id = PocketBoxes.id("block/" + name + "_connected");
            var sprite = client.getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(id);
            require(sprite.contents().name().equals(id), "missing wall atlas " + id);
            var quad = TestModel.topFace(model, new WallModelTest(state), sprite);
            require(quad.getDirection() == Direction.UP, "incorrect wall face");
            // Tile 15 occupies the bottom right quarter of each axis.
            int[] data = quad.getVertices();
            for (int i = 0; i < data.length; i += data.length / 4) {
                float u = sprite.getUOffset(Float.intBitsToFloat(data[i + 4]));
                float v = sprite.getVOffset(Float.intBitsToFloat(data[i + 5]));
                require(u >= 0.75f && u <= 1 && v >= 0.75f && v <= 1, "incorrect connected texture on " + name);
            }
        }
        System.out.println("POCKET BOXES CLIENT PASS: both connected wall models");
    }

    @Override public BlockState getBlockState(BlockPos pos) {
        return pos.getY() == 0 ? wall : Blocks.AIR.defaultBlockState();
    }

    @Override public int getHeight() { return 256; }
    @Override public int getMinBuildHeight() { return 0; }
    @Override public BlockEntity getBlockEntity(BlockPos pos) { return null; }
    @Override public FluidState getFluidState(BlockPos pos) { return Fluids.EMPTY.defaultFluidState(); }
    @Override public float getShade(Direction face, boolean shade) { return 1; }
    @Override public LevelLightEngine getLightEngine() { throw new UnsupportedOperationException(); }
    @Override public int getBlockTint(BlockPos pos, ColorResolver resolver) { return -1; }
}
