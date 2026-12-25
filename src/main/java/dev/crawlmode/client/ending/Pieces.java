package dev.crawlmode.client.ending;

import com.mojang.blaze3d.vertex.PoseStack;
import it.unimi.dsi.fastutil.longs.Long2ObjectMaps;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

final class Pieces {
    static final int MOST_CORNERS = 220_000;
    private static final double SMALL = 2.6;
    private static final double ARM = 0.5;
    private static final int STANDS_STILL = 2;

    private record Piece(PieceMesh mesh, Vec3 pivot, Flight flight, double born, Runnable landed) {}

    private record Placed(PieceMesh mesh, Matrix4f pose) {}

    private final ClientLevel level;
    private final Excavation excavation;
    private final List<Piece> pieces = new ArrayList<>();
    private int corners;
    private int now;

    Pieces(ClientLevel level, Excavation excavation) {
        this.level = level;
        this.excavation = excavation;
    }

    boolean hasRoom() {
        return corners < MOST_CORNERS;
    }

    void release(LongSet blocks, Vec3 pivot, int top, BlockPos litAt, Flight flight, Runnable landed) {
        if (!blocks.isEmpty()) {
            add(new Piece(PieceMesh.of(level, blocks, pivot, top, litAt), pivot, flight, now + STANDS_STILL + excavation.backlogTicks(), landed));
        }
    }

    void fling(BlockState stone, Vec3 from, RandomSource random, double upwards, double sidewards, double lasts) {
        BlockPos at = BlockPos.containing(from);
        Flight flight = new Flight.Thrown(sidewards * (random.nextDouble() - 0.5), upwards * (0.5 + 0.5 * random.nextDouble()),
                sidewards * (random.nextDouble() - 0.5), 0.1 + 0.25 * random.nextDouble(), lasts);
        add(new Piece(PieceMesh.of(level, Long2ObjectMaps.singleton(at.asLong(), stone), Vec3.atCenterOf(at), at.getY(), at), from, flight, now, () -> {}));
    }

    private void add(Piece piece) {
        corners += piece.mesh().corners();
        pieces.add(piece);
    }

    void tick() {
        now++;
        for (Piece piece : List.copyOf(pieces)) {
            if (now - piece.born() >= piece.flight().lasts()) {
                pieces.remove(piece);
                corners -= piece.mesh().corners();
                piece.landed().run();
            }
        }
    }

    void clear() {
        pieces.clear();
        corners = 0;
    }

    void submit(PoseStack poses, SubmitNodeCollector collector, Vec3 camera, Frustum frustum, float partialTick) {
        List<Placed> placed = new ArrayList<>();
        for (Piece piece : pieces) {
            Matrix4f pose = new Matrix4f().translate((float) (piece.pivot().x - camera.x), (float) (piece.pivot().y - camera.y), (float) (piece.pivot().z - camera.z));
            piece.flight().move(pose, Math.max(0, now + partialTick - piece.born()));
            Vec3 middle = new Vec3(pose.m30() + camera.x, pose.m31() + camera.y, pose.m32() + camera.z);
            boolean inTheFace = piece.mesh().radius() < SMALL && middle.distanceTo(camera) < piece.mesh().radius() + ARM;
            if (!inTheFace && frustum.isVisible(AABB.ofSize(middle, 2 * piece.mesh().radius(), 2 * piece.mesh().radius(), 2 * piece.mesh().radius()))) {
                placed.add(new Placed(piece.mesh(), pose));
            }
        }
        for (ChunkSectionLayer layer : ChunkSectionLayer.values()) {
            List<Placed> drawn = placed.stream().filter(piece -> piece.mesh().layers().contains(layer)).toList();
            if (!drawn.isEmpty()) {
                collector.submitCustomGeometry(poses, typeOf(layer), (pose, buffer) ->
                        drawn.forEach(piece -> piece.mesh().draw(layer, new Matrix4f(pose.pose()).mul(piece.pose()), buffer)));
            }
        }
    }

    private static RenderType typeOf(ChunkSectionLayer layer) {
        return switch (layer) {
            case SOLID -> RenderTypes.solidMovingBlock();
            case CUTOUT -> RenderTypes.cutoutMovingBlock();
            case TRANSLUCENT -> RenderTypes.translucentMovingBlock();
        };
    }
}
