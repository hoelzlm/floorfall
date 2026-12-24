package dev.crawlmode.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.crawlmode.CrawlMode;
import dev.crawlmode.engine.train.Service;
import dev.crawlmode.train.NightTrain;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class NightTrainRenderer extends EntityRenderer<NightTrain, NightTrainRenderer.State> {
    private static final Identifier TRAIN = texture("textures/entity/night_train.png");
    private static final Identifier BEAM = texture("textures/entity/night_train_light.png");
    private static final Identifier LANE = texture("textures/entity/mark/lane.png");
    private static final float HEIGHT = 3.3F;
    private static final float ABOVE_GROUND = 0.05F;
    private static final float CLEAR_OF_THE_WALL = 0.3F;
    private static final float SHEET_LENGTH = 14;
    private static final float ROW = 1F / 3;
    private static final float FACE = 0.25F;
    private static final float LAMPS = 1.1F;
    private static final int WHITE = 0xFFFFFFFF;
    private static final int GHOSTLY = Mesh.tint(WHITE, 0.91);
    private static final float BLINKS = 0.35F;

    public static final class State extends EntityRenderState {
        private boolean announced;
        private float notice;
        private float heading;
        private float way;
        private float halfWidth;
        private float front;
        private float rear;
        private float blink;
    }

    public NightTrainRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    private static Identifier texture(String path) {
        return Identifier.fromNamespaceAndPath(CrawlMode.MOD_ID, path);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(NightTrain train, State state, float partialTicks) {
        super.extractRenderState(train, state, partialTicks);
        Service service = train.service();
        float age = train.age(partialTicks);
        state.announced = service.isAnnounced(age);
        state.notice = (float) service.notice(age);
        state.heading = train.heading();
        state.way = train.way();
        state.halfWidth = train.halfWidth();
        state.front = (float) service.front(age);
        state.rear = state.front - (float) service.length();
        state.blink = (float) Math.sin(age * BLINKS * (1 + state.notice));
    }

    @Override
    protected AABB getBoundingBoxForCulling(NightTrain train, float partialTicks) {
        return train.getBoundingBox().inflate(train.way(), HEIGHT, train.way());
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        poseStack.pushPose();
        poseStack.rotateDegrees(Axis.YP, -state.heading);
        if (state.announced) {
            announce(state, poseStack, collector);
        } else {
            pass(state, poseStack, collector);
        }
        poseStack.popPose();
        super.submit(state, poseStack, collector, camera);
    }

    private static Mesh.Corner corner(double x, double y, double z, float u, float v) {
        return new Mesh.Corner(new Vec3(x, y, z), u, v);
    }

    private static void announce(State state, PoseStack poseStack, SubmitNodeCollector collector) {
        lane(state, poseStack, collector, 0, 0.65 + 0.35 * state.blink);
        headlight(poseStack, collector, 0, 0.4F + 2.2F * state.notice * state.notice);
    }

    private static void lane(State state, PoseStack poseStack, SubmitNodeCollector collector, float from, double shine) {
        float half = state.halfWidth;
        float repeats = (state.way - from) / (2 * half);
        collector.submitCustomGeometry(poseStack, RenderTypes.entityTranslucentEmissive(LANE), (pose, buffer) ->
                new Mesh(pose, buffer).textured(Mesh.tint(WHITE, shine), corner(-half, ABOVE_GROUND, from, 0, repeats),
                        corner(-half, ABOVE_GROUND, state.way, 0, 0), corner(half, ABOVE_GROUND, state.way, 1, 0),
                        corner(half, ABOVE_GROUND, from, 1, repeats)));
    }

    private static void headlight(PoseStack poseStack, SubmitNodeCollector collector, float at, float glow) {
        poseStack.pushPose();
        poseStack.translate(0, LAMPS, at + 0.1F);
        collector.submitCustomGeometry(poseStack, RenderTypes.entityTranslucentEmissive(BEAM),
                (pose, buffer) -> new Mesh(pose, buffer).upright(WHITE, glow, -glow, glow, 0, 0, 1, 1));
        poseStack.popPose();
    }

    private static void pass(State state, PoseStack poseStack, SubmitNodeCollector collector) {
        float from = Math.max(0, state.rear);
        float to = Math.min(state.way, state.front);
        if (from >= to) {
            return;
        }
        float half = state.halfWidth - CLEAR_OF_THE_WALL;
        float tail = (state.front - from) / SHEET_LENGTH;
        float nose = (state.front - to) / SHEET_LENGTH;
        collector.submitCustomGeometry(poseStack, RenderTypes.entityTranslucentEmissive(TRAIN), (pose, buffer) -> {
            Mesh mesh = new Mesh(pose, buffer);
            for (int side = -1; side <= 1; side += 2) {
                mesh.textured(GHOSTLY, corner(side * half, ABOVE_GROUND, from, tail, ROW), corner(side * half, ABOVE_GROUND, to, nose, ROW),
                        corner(side * half, HEIGHT, to, nose, 0), corner(side * half, HEIGHT, from, tail, 0));
            }
            mesh.textured(GHOSTLY, corner(-half, HEIGHT, from, tail, 2 * ROW), corner(half, HEIGHT, from, tail, ROW),
                    corner(half, HEIGHT, to, nose, ROW), corner(-half, HEIGHT, to, nose, 2 * ROW));
            if (state.front <= state.way) {
                end(mesh, half, state.front, 0);
            }
            if (state.rear >= 0) {
                end(mesh, half, state.rear, FACE);
            }
        });
        if (state.front < state.way) {
            lane(state, poseStack, collector, to, 1);
            headlight(poseStack, collector, to, 2.4F);
        }
    }

    private static void end(Mesh mesh, float half, float at, float u) {
        mesh.textured(GHOSTLY, corner(-half, ABOVE_GROUND, at, u, 1), corner(half, ABOVE_GROUND, at, u + FACE, 1),
                corner(half, HEIGHT, at, u + FACE, 2 * ROW), corner(-half, HEIGHT, at, u, 2 * ROW));
    }
}
