package dev.pocketboxes.neo;

import dev.pocketboxes.client.WallConnections;
import dev.pocketboxes.client.WallFaces;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.data.ModelProperty;

import java.util.List;

final class NeoClient {
    static void register(IEventBus events) {
        events.addListener(NeoClient::bake);
    }

    private static void bake(ModelEvent.ModifyBakingResult event) {
        event.getModels().replaceAll((id, model) -> WallFaces.matches(id)
                ? new Walls(model, new WallFaces(id, event.getTextureGetter())) : model);
    }

    private static final class Walls extends BakedModelWrapper<BakedModel> {
        private static final ModelProperty<Integer> CONNECTIONS = new ModelProperty<>();
        private final WallFaces walls;

        Walls(BakedModel base, WallFaces walls) {
            super(base);
            this.walls = walls;
        }

        @Override
        public ModelData getModelData(BlockAndTintGetter world, BlockPos pos, BlockState state, ModelData data) {
            int connections = WallConnections.scan(world, pos, state.getBlock());
            if (connections == 0) return data;
            if (data == ModelData.EMPTY) return ModelData.of(CONNECTIONS, connections);
            return data.derive().with(CONNECTIONS, connections).build();
        }

        @Override
        public List<BakedQuad> getQuads(BlockState state, Direction side, RandomSource random, ModelData data, RenderType layer) {
            Integer connections = data.get(CONNECTIONS);
            if (connections == null) return super.getQuads(state, side, random, data, layer);
            return side == null ? List.of() : walls.quads(side, connections);
        }
    }
}
