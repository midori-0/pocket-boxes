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
public record WallModelTest(BlockState wall, int connections) implements BlockAndTintGetter {
    public static void run(Minecraft client) {
        for (String name : new String[]{"pocket_box_wall", "hard_pocket_box_wall"}) {
            var state = PocketBoxes.BLOCKS.get(name).defaultBlockState();
            var model = client.getBlockRenderer().getBlockModel(state);
            for (int mask = 0; mask < 16; mask++) {
                var id = PocketBoxes.id("block/" + name + (mask == 0 ? "" : "_connected"));
                var sprite = client.getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(id);
                require(sprite.contents().name().equals(id), "missing wall texture " + id);
                var quad = TestModel.topFace(model, new WallModelTest(state, mask), sprite);
                require(quad.getDirection() == Direction.UP, "incorrect wall face");
                int[] data = quad.getVertices();
                float span = mask == 0 ? 1 : 0.25f;
                for (int vertex = 0; vertex < 4; vertex++) {
                    int i = vertex * data.length / 4;
                    float u = sprite.getUOffset(Float.intBitsToFloat(data[i + 4]));
                    float v = sprite.getVOffset(Float.intBitsToFloat(data[i + 5]));
                    float expectedU = (mask % 4 + (vertex >= 2 ? 1 : 0)) * span;
                    float expectedV = (mask / 4 + (vertex == 1 || vertex == 2 ? 1 : 0)) * span;
                    // FaceBakery insets texture coordinates slightly to avoid atlas bleeding.
                    require(Math.abs(u - expectedU) < 0.005f && Math.abs(v - expectedV) < 0.005f,
                            "incorrect texture on " + name + " for mask " + mask);
                }
            }
        }
        System.out.println("POCKET BOXES CLIENT PASS: both original wall textures and all 30 connected variants");
    }

    @Override public BlockState getBlockState(BlockPos pos) {
        if (pos.getY() != 0) return Blocks.AIR.defaultBlockState();
        if (pos.equals(BlockPos.ZERO)) return wall;
        int side = pos.getZ() < 0 ? 1 : pos.getX() > 0 ? 2 : pos.getZ() > 0 ? 4 : 8;
        return (connections & side) != 0 ? wall : Blocks.AIR.defaultBlockState();
    }

    @Override public int getHeight() { return 256; }
    @Override public int getMinBuildHeight() { return 0; }
    @Override public BlockEntity getBlockEntity(BlockPos pos) { return null; }
    @Override public FluidState getFluidState(BlockPos pos) { return Fluids.EMPTY.defaultFluidState(); }
    @Override public float getShade(Direction face, boolean shade) { return 1; }
    @Override public LevelLightEngine getLightEngine() { throw new UnsupportedOperationException(); }
    @Override public int getBlockTint(BlockPos pos, ColorResolver resolver) { return -1; }
}
