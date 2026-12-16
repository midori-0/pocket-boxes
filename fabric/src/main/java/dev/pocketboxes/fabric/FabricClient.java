package dev.pocketboxes.fabric;

import dev.pocketboxes.client.WallConnections;
import dev.pocketboxes.client.WallFaces;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.renderer.v1.RendererAccess;
import net.fabricmc.fabric.api.renderer.v1.material.RenderMaterial;
import net.fabricmc.fabric.api.renderer.v1.mesh.QuadEmitter;
import net.fabricmc.fabric.api.renderer.v1.model.ForwardingBakedModel;
import net.fabricmc.fabric.api.renderer.v1.render.RenderContext;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;

import java.util.function.Supplier;

public final class FabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ModelLoadingPlugin.register(plugin -> plugin.modifyModelAfterBake().register((model, context) -> {
            var id = context.topLevelId();
            if (model == null || !WallFaces.matches(id)) return model;
            var renderer = RendererAccess.INSTANCE.getRenderer();
            if (renderer == null) return model;
            return new Walls(model, new WallFaces(id, context.textureGetter()), renderer.materialFinder().find());
        }));
    }

    private static final class Walls extends ForwardingBakedModel {
        private static final Direction[] FACES = Direction.values();
        private final WallFaces walls;
        private final RenderMaterial material;

        Walls(BakedModel base, WallFaces walls, RenderMaterial material) {
            wrapped = base;
            this.walls = walls;
            this.material = material;
        }

        @Override public boolean isVanillaAdapter() { return false; }

        @Override
        public void emitBlockQuads(BlockAndTintGetter world, BlockState state, BlockPos pos,
                                   Supplier<RandomSource> random, RenderContext context) {
            int connections = WallConnections.scan(world, pos, state.getBlock());
            QuadEmitter emitter = context.getEmitter();
            for (Direction face : FACES) {
                if (!context.isFaceCulled(face)) {
                    emitter.fromVanilla(walls.quads(face, connections).getFirst(), material, face).emit();
                }
            }
        }
    }
}
