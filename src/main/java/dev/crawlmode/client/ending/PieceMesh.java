package dev.crawlmode.client.ending;

import com.mojang.blaze3d.vertex.QuadInstance;
import com.mojang.blaze3d.vertex.VertexConsumer;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.EnumMap;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.block.BlockQuadOutput;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.BlockPos;
import net.minecraft.util.ARGB;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector3fc;

final class PieceMesh {
    private static final int CORNERS = 4;
    private static final int DIMMEST = 7;

    private static final class Quads {
        private final FloatArrayList places = new FloatArrayList();
        private final IntArrayList looks = new IntArrayList();

        private void add(float x, float y, float z, float u, float v, int colour, int light) {
            places.add(x);
            places.add(y);
            places.add(z);
            places.add(u);
            places.add(v);
            looks.add(colour);
            looks.add(light);
        }

        private int corners() {
            return looks.size() / 2;
        }
    }

    private final Map<ChunkSectionLayer, Quads> layers = new EnumMap<>(ChunkSectionLayer.class);
    private double radius;

    private static BlockState asRubble(BlockState state) {
        return state.is(Blocks.CONCRETE.black()) ? Blocks.DEEPSLATE.defaultBlockState() : state;
    }

    static PieceMesh of(ClientLevel level, LongSet blocks, Vec3 pivot, int top, BlockPos litAt) {
        Long2ObjectOpenHashMap<BlockState> states = new Long2ObjectOpenHashMap<>(blocks.size());
        blocks.forEach(block -> states.put(block, level.getBlockState(BlockPos.of(block))));
        return of(level, states, pivot, top, litAt);
    }

    static PieceMesh of(ClientLevel level, Long2ObjectMap<BlockState> blocks, Vec3 pivot, int top, BlockPos litAt) {
        PieceView view = new PieceView(level, blocks, top, level.getBrightness(LightLayer.SKY, litAt), Math.max(DIMMEST, level.getBrightness(LightLayer.BLOCK, litAt)));
        PieceMesh mesh = new PieceMesh();
        Minecraft minecraft = Minecraft.getInstance();
        ModelBlockRenderer renderer = new ModelBlockRenderer(minecraft.options.ambientOcclusion().get(), true, minecraft.getBlockColors());
        boolean cutoutLeaves = minecraft.options.cutoutLeaves().get();
        for (Long2ObjectMap.Entry<BlockState> block : blocks.long2ObjectEntrySet()) {
            BlockPos at = BlockPos.of(block.getLongKey());
            BlockState state = asRubble(block.getValue());
            if (state.getRenderShape() != RenderShape.MODEL) {
                continue;
            }
            boolean opaque = ModelBlockRenderer.forceOpaque(cutoutLeaves, state);
            BlockQuadOutput output = (x, y, z, quad, look) -> mesh.add(x, y, z, quad, look, opaque);
            renderer.tesselateBlock(output, (float) (at.getX() - pivot.x), (float) (at.getY() - pivot.y), (float) (at.getZ() - pivot.z), view, at, state,
                    minecraft.getModelManager().getBlockStateModelSet().get(state), state.getSeed(at));
        }
        return mesh;
    }

    private void add(float x, float y, float z, BakedQuad quad, QuadInstance look, boolean opaque) {
        Quads quads = layers.computeIfAbsent(opaque ? ChunkSectionLayer.SOLID : quad.materialInfo().layer(), layer -> new Quads());
        for (int corner = 0; corner < CORNERS; corner++) {
            Vector3fc place = quad.position(corner);
            long uv = quad.packedUV(corner);
            quads.add(place.x() + x, place.y() + y, place.z() + z, UVPair.unpackU(uv), UVPair.unpackV(uv),
                    ARGB.multiply(look.getColor(corner), quad.bakedColors().color(corner)),
                    look.getLightCoordsWithEmission(corner, quad.materialInfo().lightEmission()));
            radius = Math.max(radius, Math.sqrt(place.distanceSquared(-x, -y, -z)));
        }
    }

    double radius() {
        return radius;
    }

    int corners() {
        return layers.values().stream().mapToInt(Quads::corners).sum();
    }

    Set<ChunkSectionLayer> layers() {
        return layers.keySet();
    }

    void draw(ChunkSectionLayer layer, Matrix4f pose, VertexConsumer buffer) {
        Quads quads = layers.get(layer);
        if (quads == null) {
            return;
        }
        Vector3f at = new Vector3f();
        float[] places = quads.places.elements();
        int[] looks = quads.looks.elements();
        for (int corner = 0; corner < quads.corners(); corner++) {
            int place = corner * 5;
            pose.transformPosition(places[place], places[place + 1], places[place + 2], at);
            buffer.addVertex(at.x, at.y, at.z, looks[corner * 2], places[place + 3], places[place + 4], OverlayTexture.NO_OVERLAY, looks[corner * 2 + 1], 0, 1, 0);
        }
    }
}
