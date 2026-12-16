package dev.pocketboxes.test;

import net.fabricmc.fabric.api.renderer.v1.RendererAccess;
import net.fabricmc.fabric.api.renderer.v1.mesh.MeshBuilder;
import net.fabricmc.fabric.api.renderer.v1.mesh.QuadEmitter;
import net.fabricmc.fabric.api.renderer.v1.render.RenderContext;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;

final class TestModel implements RenderContext {
    private final MeshBuilder mesh = RendererAccess.INSTANCE.getRenderer().meshBuilder();

    static BakedQuad topFace(BakedModel model, WallModelTest world, TextureAtlasSprite sprite) {
        var context = new TestModel();
        model.emitBlockQuads(world, world.wall(), BlockPos.ZERO, RandomSource::create, context);
        BakedQuad[] result = new BakedQuad[1];
        context.mesh.build().forEach(quad -> {
            if (quad.cullFace() == Direction.UP) result[0] = quad.toBakedQuad(sprite);
        });
        return result[0];
    }

    @Override public QuadEmitter getEmitter() { return mesh.getEmitter(); }
    @Override public void pushTransform(QuadTransform transform) { throw new UnsupportedOperationException(); }
    @Override public void popTransform() { throw new UnsupportedOperationException(); }
    @SuppressWarnings("removal")
    @Override public BakedModelConsumer bakedModelConsumer() { throw new AssertionError("missing wall renderer"); }
}
