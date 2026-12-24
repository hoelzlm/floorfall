package dev.crawlmode.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.crawlmode.CrawlMode;
import dev.crawlmode.engine.stairwell.Motion;
import dev.crawlmode.stairwell.StairwellGate;
import java.util.Locale;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

final class StairwellGateRenderer extends EntityRenderer<StairwellGate, StairwellGateRenderer.State> {
    private static final String DAYLIGHT = "daylight";
    private static final int SECONDS_PER_MINUTE = 60;
    private static final int LAST_MINUTE = 60;
    private static final double PICTURE_WIDTH = 8;
    private static final double PICTURE_HEIGHT = 10;
    private static final double HALF_THICK = 0.18;
    private static final double BEYOND = 1.45;
    private static final double BOARD_FACE = 0.52;
    private static final double RAY_LENGTH = 7;
    private static final int RAYS = 5;
    private static final int WHITE = 0xFFFFFF;
    private static final int RED = 0xFF5A3C;
    private static final int GREEN = 0x5CFF90;
    private static final float TIME_SCALE = 0.105F;
    private static final float LABEL_SCALE = 0.055F;

    static final class State extends EntityRenderState {
        private String picture = "";
        private String beyond = "";
        private Motion motion = Motion.RISES;
        private int glow;
        private double width;
        private double height;
        private double board;
        private double open;
        private boolean isOpen;
        private int seconds;
        private float yaw;
    }

    StairwellGateRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(StairwellGate gate, State state, float partialTicks) {
        super.extractRenderState(gate, state, partialTicks);
        state.picture = gate.picture();
        state.beyond = gate.beyond();
        state.motion = gate.motion();
        state.glow = gate.glow();
        state.width = gate.width();
        state.height = gate.height();
        state.board = gate.boardRise();
        state.isOpen = gate.isOpen();
        state.open = Motion.openShare(gate.openFor(partialTicks));
        state.seconds = gate.seconds();
        state.yaw = gate.getYRot();
    }

    @Override
    protected AABB getBoundingBoxForCulling(StairwellGate gate, float partialTicks) {
        return gate.getBoundingBox().inflate(gate.width(), gate.boardRise() + 2, gate.width());
    }

    @Override
    public void submit(State state, PoseStack poses, SubmitNodeCollector collector, CameraRenderState camera) {
        poses.pushPose();
        poses.rotateDegrees(Axis.YP, -state.yaw);
        if (state.open < 1) {
            collector.submitCustomGeometry(poses, RenderTypes.entityCutout(texture(state.picture)), (pose, buffer) -> gate(new Mesh(pose, buffer), state));
        }
        if (state.open > 0) {
            collector.submitCustomGeometry(poses, RenderTypes.entityCutout(texture(state.beyond)), (pose, buffer) -> beyond(new Mesh(pose, buffer), state));
            collector.submitCustomGeometry(poses, RenderTypes.lightning(), (pose, buffer) -> light(new Mesh(pose, buffer), state));
        }
        for (int side = 0; side < 2; side++) {
            poses.pushPose();
            poses.rotateDegrees(Axis.YP, side * 180F);
            poses.translate(0, state.board, BOARD_FACE);
            board(state, poses, collector);
            poses.popPose();
        }
        poses.popPose();
        super.submit(state, poses, collector, camera);
    }

    private static Identifier texture(String picture) {
        return Identifier.fromNamespaceAndPath(CrawlMode.MOD_ID, "textures/entity/stairwell/" + picture + ".png");
    }

    private static void beyond(Mesh mesh, State state) {
        double half = state.width / 2;
        mesh.textured(Mesh.mix(state.glow, WHITE, 0.25F), new Mesh.Corner(new Vec3(-half, 0, -BEYOND), 0, 1), new Mesh.Corner(new Vec3(half, 0, -BEYOND), 1, 1),
                new Mesh.Corner(new Vec3(half, state.height, -BEYOND), 1, 0), new Mesh.Corner(new Vec3(-half, state.height, -BEYOND), 0, 0));
    }

    private static void gate(Mesh mesh, State state) {
        double half = state.width / 2;
        if (state.motion == Motion.RISES) {
            double bottom = state.open * state.height;
            slab(mesh, state, -half, half, bottom, 0, -bottom);
        } else {
            double gap = state.open * half;
            slab(mesh, state, -half, -gap, 0, gap, 0);
            slab(mesh, state, gap, half, 0, -gap, 0);
        }
    }

    private static void slab(Mesh mesh, State state, double left, double right, double bottom, double pictureRight, double pictureUp) {
        float u0 = u(left + pictureRight);
        float u1 = u(right + pictureRight);
        float v0 = v(state.height + pictureUp);
        float v1 = v(bottom + pictureUp);
        for (int side = -1; side <= 1; side += 2) {
            double z = side * HALF_THICK;
            double from = side > 0 ? left : right;
            double to = side > 0 ? right : left;
            float uFrom = side > 0 ? u0 : u1;
            float uTo = side > 0 ? u1 : u0;
            mesh.lit(-1, light(state), new Mesh.Corner(new Vec3(from, bottom, z), uFrom, v1), new Mesh.Corner(new Vec3(to, bottom, z), uTo, v1),
                    new Mesh.Corner(new Vec3(to, state.height, z), uTo, v0), new Mesh.Corner(new Vec3(from, state.height, z), uFrom, v0));
        }
        float thin = (float) (2 * HALF_THICK / PICTURE_HEIGHT);
        mesh.lit(0xFF909090, light(state), new Mesh.Corner(new Vec3(left, bottom, -HALF_THICK), u0, v1 - thin),
                new Mesh.Corner(new Vec3(right, bottom, -HALF_THICK), u1, v1 - thin),
                new Mesh.Corner(new Vec3(right, bottom, HALF_THICK), u1, v1), new Mesh.Corner(new Vec3(left, bottom, HALF_THICK), u0, v1));
        for (double x : new double[] {left, right}) {
            float u = u(x + pictureRight);
            mesh.lit(0xFF909090, light(state), new Mesh.Corner(new Vec3(x, bottom, -HALF_THICK), u, v1), new Mesh.Corner(new Vec3(x, bottom, HALF_THICK), u, v1),
                    new Mesh.Corner(new Vec3(x, state.height, HALF_THICK), u, v0), new Mesh.Corner(new Vec3(x, state.height, -HALF_THICK), u, v0));
        }
    }

    private static int light(State state) {
        return LightCoordsUtil.pack(Math.max(11, LightCoordsUtil.block(state.lightCoords)), LightCoordsUtil.sky(state.lightCoords));
    }

    private static float u(double x) {
        return (float) (x / PICTURE_WIDTH + 0.5);
    }

    private static float v(double y) {
        return (float) (1 - y / PICTURE_HEIGHT);
    }

    private static boolean isTheWayOut(State state) {
        return state.beyond.equals(DAYLIGHT);
    }

    private static void light(Mesh mesh, State state) {
        double half = state.width / 2;
        double top = state.motion == Motion.RISES ? state.open * state.height : state.height;
        double wide = state.motion == Motion.RISES ? half : state.open * half;
        double breath = (isTheWayOut(state) ? 0.3 : 1) * (0.85 + 0.15 * Math.sin(state.ageInTicks / 18));
        int bright = Mesh.mix(state.glow, WHITE, 0.45F);
        for (int veil = 0; veil < 3; veil++) {
            double z = -0.5 - 0.3 * veil;
            int low = Mesh.tint(bright, 0.2 * breath);
            int high = Mesh.tint(state.glow, 0.03 * breath);
            mesh.glow(new Vec3(-wide, 0, z), low, new Vec3(wide, 0, z), low, new Vec3(wide, top, z), high, new Vec3(-wide, top, z), high);
        }
        int none = Mesh.tint(state.glow, 0);
        for (int ray = 0; ray < RAYS; ray++) {
            double at = (ray + 0.5) / RAYS * 2 - 1;
            double sway = 0.25 * Math.sin(state.ageInTicks / 40 + ray * 2.1);
            double x = at * wide * 0.8 + sway;
            int strong = Mesh.tint(bright, 0.13 * state.open * (0.7 + 0.3 * Math.sin(state.ageInTicks / 25 + ray * 1.7)));
            double reach = RAY_LENGTH * state.open;
            mesh.glow(new Vec3(x - 0.3, 0.1, 0), strong, new Vec3(x + 0.3, 0.1, 0), strong, new Vec3(x * 1.5 + 0.8, reach + 1, reach), none,
                    new Vec3(x * 1.5 - 0.8, reach + 1, reach), none);
        }
    }

    private void board(State state, PoseStack poses, SubmitNodeCollector collector) {
        if (state.seconds < 0) {
            return;
        }
        String time = String.format(Locale.ROOT, "%d:%02d", state.seconds / SECONDS_PER_MINUTE, state.seconds % SECONDS_PER_MINUTE);
        boolean blinks = state.isOpen && state.seconds <= LAST_MINUTE && state.seconds % 2 == 0;
        write(Component.translatable("stairwell.crawlmode." + (state.isOpen ? isTheWayOut(state) ? "out" : "open" : "sealed")), 0.98, LABEL_SCALE, WHITE, poses, collector);
        write(Component.literal(time), 0.42, TIME_SCALE, state.isOpen && !blinks ? GREEN : RED, poses, collector);
    }

    private void write(Component line, double top, float scale, int colour, PoseStack poses, SubmitNodeCollector collector) {
        Font font = getFont();
        poses.pushPose();
        poses.translate(0, top, 0);
        poses.scale(scale, -scale, scale);
        collector.submitText(poses, -font.width(line) / 2F, 0, line.getVisualOrderText(), false, Font.DisplayMode.NORMAL,
                LightCoordsUtil.FULL_BRIGHT, Mesh.tint(colour, 1), 0, 0);
        poses.popPose();
    }
}
