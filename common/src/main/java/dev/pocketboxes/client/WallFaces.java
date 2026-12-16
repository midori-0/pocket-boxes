package dev.pocketboxes.client;

import dev.pocketboxes.PocketBoxes;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.BlockElementFace;
import net.minecraft.client.renderer.block.model.BlockFaceUV;
import net.minecraft.client.renderer.block.model.FaceBakery;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BlockModelRotation;
import net.minecraft.client.resources.model.Material;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.Direction;
import net.minecraft.world.inventory.InventoryMenu;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/** Bake the 16 border combinations once per face, per resource reload. */
public final class WallFaces {
    private final List<List<BakedQuad>> faces = new ArrayList<>(96);

    public static boolean matches(ModelResourceLocation model) {
        if (model == null || !model.variant().isEmpty() || !model.id().getNamespace().equals(PocketBoxes.ID)) return false;
        String name = model.id().getPath();
        return name.equals("pocket_box_wall") || name.equals("hard_pocket_box_wall");
    }

    public WallFaces(ModelResourceLocation model, Function<Material, TextureAtlasSprite> textures) {
        Material sheet = new Material(InventoryMenu.BLOCK_ATLAS, model.id().withPath(
                name -> "block/" + name + "_connected"));
        TextureAtlasSprite sprite = textures.apply(sheet);
        FaceBakery bakery = new FaceBakery();
        Vector3f min = new Vector3f();
        Vector3f max = new Vector3f(16);
        for (Direction face : Direction.values()) {
            for (int mask = 0; mask < 16; mask++) {
                int u = (mask % 4) * 4;
                int v = (mask / 4) * 4;
                BlockFaceUV uv = new BlockFaceUV(new float[]{u, v, u + 4, v + 4}, 0);
                BlockElementFace element = new BlockElementFace(face, -1, "#all", uv);
                faces.add(List.of(bakery.bakeQuad(min, max, element, sprite, face, BlockModelRotation.X0_Y0, null, true)));
            }
        }
    }

    public List<BakedQuad> quads(Direction face, int connections) {
        int mask = WallConnections.mask(connections, face);
        return faces.get(face.ordinal() * 16 + mask);
    }
}
