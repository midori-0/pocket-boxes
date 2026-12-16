package dev.pocketboxes.test;

import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.neoforged.neoforge.client.model.data.ModelData;

final class TestModel {
    static BakedQuad topFace(BakedModel model, WallModelTest world, TextureAtlasSprite sprite) {
        ModelData data = model.getModelData(world, BlockPos.ZERO, world.wall(), ModelData.EMPTY);
        return model.getQuads(world.wall(), Direction.UP, RandomSource.create(), data, RenderType.solid()).getFirst();
    }
}
