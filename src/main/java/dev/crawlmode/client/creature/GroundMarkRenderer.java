package dev.crawlmode.client.creature;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.crawlmode.CrawlMode;
import dev.crawlmode.creature.GroundMark;
import dev.crawlmode.engine.garden.DeadEnd;
import dev.crawlmode.engine.rail.LuggageTag;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;

public final class GroundMarkRenderer extends EntityRenderer<GroundMark, GroundMarkRenderer.State> {
    private static final int BRIGHT = 15;
    private static final float ABOVE_GROUND = 0.04F;
    private static final float ABOVE_MARK = 0.055F;
    private static final Identifier LANE = texture("lane");
    private static final Identifier CIRCLE = texture("circle");
    private static final Identifier CIRCLE_FILL = texture("circle_fill");
    private static final Identifier GLASS = texture("hothouse_glass");
    private static final Identifier KNOB = texture("hothouse_knob");
    private static final float FALLS_FROM = 9;
    private static final float JAR_HEIGHT = GroundMark.JAR_PROPORTION;
    private static final int PANES = 12;
    private static final Identifier CREST = texture("crest");
    private static final Identifier LIMELIGHT = texture("backlot_limelight");
    private static final Identifier BEAM = texture("backlot_beam");
    private static final Identifier FRONT = texture("backlot_front");
    private static final Identifier FRONT_BACK = texture("backlot_front_back");
    private static final float BEAM_HEIGHT = 4;
    private static final float STANDS_FOR = 0.4F;
    private static final float FRONT_THICKNESS = 0.18F;
    private static final Identifier REFUGE = texture("refuge");
    private static final Identifier ROD = texture("backlot_rod");
    private static final float ROD_HALF = 0.14F;
    private static final float RISES_WITHIN = 5;
    private static final Identifier REFUGE_FILL = texture("refuge_fill");

    private static final Identifier SPOT = texture("finale_spot");
    private static final Identifier RING = texture("finale_ring");
    private static final Identifier HOP = texture("finale_hop");
    private static final Identifier FUSE = texture("finale_fuse");
    private static final float FOCUSES = 0.75F;
    private static final Identifier STUBBLE = texture("village_stubble");
    private static final Identifier FLOOD = texture("village_flood");
    private static final Identifier SHALLOWS = texture("village_shallows");
    private static final float LAIR_REACH = 7;
    private static final int SLICES = 48;
    private static final int FRAMES = 4;
    private static final float WIDEST_FRAME = 1.4F;
    private static final float HUNG_AT = 1;
    private static final float OFF_THE_WALL = 0.08F;
    private static final float LIFTED_FOR_ITS_OWNER = 0.03F;

    private static final Identifier TILTH = texture("hothouse_tilth");
    private static final Identifier GATEWAY = texture("hothouse_gateway");
    private static final Identifier HEDGE = texture("hothouse_thorns");
    private static final float HEDGE_HEIGHT = 1.3F;
    private static final float SPROUTS_FOR = 0.25F;
    private static final float ABOVE_PATH = 0.07F;
    private static final Identifier BRINK = texture("cold_brink");
    private static final Identifier SLOPE = texture("cold_slope");
    private static final Identifier SLIDE = texture("cold_slide");
    private static final Identifier STAMP_HEAD = texture("works_stamp");
    private static final Identifier RED_HALF = texture("works_red");
    private static final Identifier BLUE_HALF = texture("works_blue");
    private static final Identifier RED_CHARGE = texture("works_charge_red");
    private static final Identifier BLUE_CHARGE = texture("works_charge_blue");
    private static final float STAMP_WAITS_AT = 4;
    private static final float STAMP_DROPS_FOR = 0.25F;
    private static final float STAMP_THICK = 0.8F;

    public static final class State extends EntityRenderState {
        private GroundMark.Form form = GroundMark.Form.CIRCLE;
        private float halfWidth;
        private float length;
        private float turn;
        private float landsAt;
        private float progress;
    }

    public GroundMarkRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    private static Identifier texture(String name) {
        return Identifier.fromNamespaceAndPath(CrawlMode.MOD_ID, "textures/entity/mark/" + name + ".png");
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(GroundMark mark, State state, float partialTicks) {
        super.extractRenderState(mark, state, partialTicks);
        state.form = mark.form();
        state.halfWidth = mark.halfWidth();
        state.length = mark.length();
        state.turn = mark.turn();
        state.landsAt = mark.landsAt();
        state.progress = mark.progress(partialTicks);
    }

    @Override
    protected AABB getBoundingBoxForCulling(GroundMark mark, float partialTicks) {
        float reach = Math.max(Math.max(mark.length(), mark.halfWidth()), LAIR_REACH);
        return mark.getBoundingBox().inflate(reach, 0, reach)
                .expandTowards(0, mark.length(), 0);
    }

    @Override
    protected int getBlockLightLevel(GroundMark mark, BlockPos pos) {
        return BRIGHT;
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.form == GroundMark.Form.CREST) {
            poseStack.pushPose();
            poseStack.rotateDegrees(Axis.YP, -state.turn);
            for (float lean : new float[] {0.9F, 0.45F, 0}) {
                crest(state, poseStack, collector, lean);
            }
            poseStack.popPose();
        } else if (state.form == GroundMark.Form.FUSE) {
            poseStack.pushPose();
            poseStack.rotateDegrees(Axis.YP, -state.turn);
            flat(state, poseStack, collector, FUSE, new Sheet(state.halfWidth, state.length * state.progress, state.length,
                    state.length * (1 - state.progress) / (2 * state.halfWidth), ABOVE_GROUND));
            poseStack.popPose();
        } else if (state.form == GroundMark.Form.RING || state.form == GroundMark.Form.HOP) {
            Identifier texture = state.form == GroundMark.Form.RING ? RING : HOP;
            ring(state, poseStack, collector, texture, state.halfWidth, ABOVE_GROUND);
            ring(state, poseStack, collector, texture, state.turn + (state.halfWidth - state.turn) * state.progress, ABOVE_MARK);
        } else if (state.form == GroundMark.Form.SPOT) {
            float focus = state.halfWidth * (1 - FOCUSES * Math.min(1, state.turn));
            flat(state, poseStack, collector, SPOT, new Sheet(state.halfWidth, -state.halfWidth, state.halfWidth, 1, ABOVE_GROUND));
            flat(state, poseStack, collector, CIRCLE_FILL, new Sheet(focus, -focus, focus, 1, ABOVE_MARK));
        } else if (state.form == GroundMark.Form.LANE) {
            poseStack.pushPose();
            poseStack.rotateDegrees(Axis.YP, -state.turn);
            float repeats = state.length / (2 * state.halfWidth);
            flat(state, poseStack, collector, LANE, new Sheet(state.halfWidth, 0, state.length, repeats, ABOVE_GROUND));
            flat(state, poseStack, collector, LANE,
                    new Sheet(state.halfWidth, 0, state.length * state.progress, repeats * state.progress, ABOVE_MARK));
            poseStack.popPose();
        } else if (state.form == GroundMark.Form.TILTH || state.form == GroundMark.Form.GATEWAY) {
            boolean path = state.form == GroundMark.Form.GATEWAY;
            poseStack.pushPose();
            poseStack.rotateDegrees(Axis.YP, -state.turn);
            flat(state, poseStack, collector, path ? GATEWAY : TILTH, new Sheet(state.halfWidth, 0, state.length,
                    path ? state.length / (2 * state.halfWidth) : 1, path ? ABOVE_PATH : ABOVE_GROUND));
            poseStack.popPose();
        } else if (state.form == GroundMark.Form.THORNS) {
            hedge(state, poseStack, collector);
        } else if (state.form == GroundMark.Form.STUBBLE) {
            poseStack.pushPose();
            poseStack.rotateDegrees(Axis.YP, -state.turn);
            flat(state, poseStack, collector, STUBBLE,
                    new Sheet(state.halfWidth, 0, state.length, state.length / (2 * state.halfWidth), ABOVE_GROUND));
            poseStack.popPose();
        } else if (state.form == GroundMark.Form.FLOOD || state.form == GroundMark.Form.SHALLOWS) {
            beyond(state, poseStack, collector, state.form == GroundMark.Form.FLOOD ? FLOOD : SHALLOWS);
        } else if (state.form == GroundMark.Form.SAFE_LANE || state.form == GroundMark.Form.QUILL_GAP
                || state.form == GroundMark.Form.WAKE) {
            safeLane(state, poseStack, collector);
        } else if (state.form == GroundMark.Form.ROD) {
            rod(state, poseStack, collector);
        } else if (state.form == GroundMark.Form.JAR) {
            jar(state, poseStack, collector);
        } else if (state.form == GroundMark.Form.LIMELIGHT) {
            flat(state, poseStack, collector, LIMELIGHT, new Sheet(state.halfWidth, -state.halfWidth, state.halfWidth, 1, ABOVE_MARK));
            dome(state, poseStack, collector, BEAM, state.halfWidth, new float[][] {{0.98F, 0}, {0.2F, BEAM_HEIGHT / state.halfWidth}});
        } else if (state.form == GroundMark.Form.FACADE) {
            poseStack.pushPose();
            poseStack.rotateDegrees(Axis.YP, -state.turn);
            float falling = Math.max(0, (state.progress - STANDS_FOR) / (1 - STANDS_FOR));
            float angle = Mth.HALF_PI * (1 - falling * falling * falling);
            front(state, poseStack, collector, FRONT, angle, 0);
            front(state, poseStack, collector, FRONT_BACK, angle, FRONT_THICKNESS);
            poseStack.popPose();
        } else if (state.form == GroundMark.Form.LUGGAGE || state.form == GroundMark.Form.LUGGAGE_MINE) {
            luggage(state, poseStack, collector);
        } else if (state.form == GroundMark.Form.BRINK) {
            poseStack.pushPose();
            poseStack.rotateDegrees(Axis.YP, -state.turn);
            float repeats = state.length / (2 * state.halfWidth);
            flat(state, poseStack, collector, BRINK, new Sheet(state.halfWidth, 0, state.length, repeats, ABOVE_MARK));
            poseStack.popPose();
        } else if (state.form == GroundMark.Form.SLOPE || state.form == GroundMark.Form.SLIDE) {
            poseStack.pushPose();
            poseStack.rotateDegrees(Axis.YP, -state.turn);
            flat(state, poseStack, collector, state.form == GroundMark.Form.SLOPE ? SLOPE : SLIDE,
                    new Sheet(state.halfWidth, -state.halfWidth, state.halfWidth, 1, ABOVE_GROUND));
            poseStack.popPose();
        } else if (state.form == GroundMark.Form.PORTRAIT) {
            portrait(state, poseStack, collector);
        } else if (state.form == GroundMark.Form.STAMP) {
            stamp(state, poseStack, collector);
        } else if (state.form == GroundMark.Form.RED_HALF || state.form == GroundMark.Form.BLUE_HALF) {
            half(state, poseStack, collector);
        } else if (state.form == GroundMark.Form.RED_CHARGE || state.form == GroundMark.Form.BLUE_CHARGE) {
            Identifier texture = state.form == GroundMark.Form.RED_CHARGE ? RED_CHARGE : BLUE_CHARGE;
            flat(state, poseStack, collector, texture, new Sheet(state.halfWidth, -state.halfWidth, state.halfWidth, 1, ABOVE_MARK + 0.02F));
        } else {
            boolean refuge = state.form == GroundMark.Form.REFUGE;
            float reach = state.halfWidth;
            float filled = reach * (refuge ? 1 - state.progress : state.progress);
            flat(state, poseStack, collector, refuge ? REFUGE : CIRCLE, new Sheet(reach, -reach, reach, 1, ABOVE_GROUND));
            flat(state, poseStack, collector, refuge ? REFUGE_FILL : CIRCLE_FILL, new Sheet(filled, -filled, filled, 1, ABOVE_MARK));
        }
        super.submit(state, poseStack, collector, camera);
    }

    private static void rod(State state, PoseStack poseStack, SubmitNodeCollector collector) {
        float height = state.length * Math.min(1, state.progress * RISES_WITHIN);
        for (int side = 0; side < 4; side++) {
            poseStack.pushPose();
            poseStack.rotateDegrees(Axis.YP, side * 90);
            collector.submitCustomGeometry(poseStack, RenderTypes.entityTranslucent(ROD), (pose, buffer) -> {
                foam(buffer, pose, state, -ROD_HALF, 0, ROD_HALF, 0, 1);
                foam(buffer, pose, state, ROD_HALF, 0, ROD_HALF, 1, 1);
                foam(buffer, pose, state, ROD_HALF, height, ROD_HALF, 1, 0);
                foam(buffer, pose, state, -ROD_HALF, height, ROD_HALF, 0, 0);
            });
            poseStack.popPose();
        }
    }

    private static void half(State state, PoseStack poseStack, SubmitNodeCollector collector) {
        Identifier texture = state.form == GroundMark.Form.RED_HALF ? RED_HALF : BLUE_HALF;
        poseStack.pushPose();
        poseStack.rotateDegrees(Axis.YP, -state.turn);
        float repeats = state.length / (2 * state.halfWidth);
        flat(state, poseStack, collector, texture, new Sheet(state.halfWidth, 0, state.length, repeats, ABOVE_GROUND));
        flat(state, poseStack, collector, texture,
                new Sheet(state.halfWidth, 0, state.length * state.progress, repeats * state.progress, ABOVE_MARK));
        poseStack.popPose();
    }

    private static void stamp(State state, PoseStack poseStack, SubmitNodeCollector collector) {
        float reach = state.halfWidth;
        float filled = reach * state.progress;
        flat(state, poseStack, collector, CIRCLE, new Sheet(reach, -reach, reach, 1, ABOVE_GROUND));
        flat(state, poseStack, collector, CIRCLE_FILL, new Sheet(filled, -filled, filled, 1, ABOVE_MARK));
        float falling = Math.max(0, (state.progress - 1 + STAMP_DROPS_FOR) / STAMP_DROPS_FOR);
        float foot = STAMP_WAITS_AT * (1 - falling * falling);
        float side = reach * 0.7F;
        collector.submitCustomGeometry(poseStack, RenderTypes.entityCutout(STAMP_HEAD), (pose, buffer) -> {
            block(buffer, pose, state, side, foot, foot + STAMP_THICK);
            block(buffer, pose, state, side / 3, foot + STAMP_THICK, foot + STAMP_THICK * 2.5F);
        });
    }

    private static void block(VertexConsumer buffer, PoseStack.Pose pose, State state, float side, float low, float high) {
        float[][] corners = {{-side, -side}, {side, -side}, {side, side}, {-side, side}};
        for (int face = 0; face < corners.length; face++) {
            float[] from = corners[face];
            float[] to = corners[(face + 1) % corners.length];
            foam(buffer, pose, state, from[0], low, from[1], 0, 1);
            foam(buffer, pose, state, from[0], high, from[1], 0, 0.5F);
            foam(buffer, pose, state, to[0], high, to[1], 1, 0.5F);
            foam(buffer, pose, state, to[0], low, to[1], 1, 1);
        }
        for (float y : new float[] {low, high}) {
            for (int corner = 0; corner < corners.length; corner++) {
                float[] at = corners[y == low ? corner : corners.length - 1 - corner];
                foam(buffer, pose, state, at[0], y, at[1], at[0] > 0 ? 1 : 0, at[1] > 0 ? 0.5F : 0);
            }
        }
    }

    private static void safeLane(State state, PoseStack poseStack, SubmitNodeCollector collector) {
        poseStack.pushPose();
        poseStack.rotateDegrees(Axis.YP, -state.turn);
        flat(state, poseStack, collector, texture("arcade_safe_lane"),
                new Sheet(state.halfWidth, 0, state.length, state.length / (2 * state.halfWidth), ABOVE_GROUND / 2));
        poseStack.popPose();
    }

    private static void luggage(State state, PoseStack poseStack, SubmitNodeCollector collector) {
        int tags = LuggageTag.values().length;
        boolean mine = state.form == GroundMark.Form.LUGGAGE_MINE;
        LocalPlayer viewer = Minecraft.getInstance().player;
        if (mine && (viewer == null || viewer.getId() != (int) state.turn / tags)) {
            return;
        }
        float reach = state.halfWidth;
        float filled = mine ? reach : reach * state.progress;
        float lift = mine ? LIFTED_FOR_ITS_OWNER : 0;
        flat(state, poseStack, collector, mine ? REFUGE_FILL : CIRCLE_FILL, new Sheet(filled, -filled, filled, 1, ABOVE_GROUND + lift));
        flat(state, poseStack, collector, texture("night_tag_" + (int) state.turn % tags),
                new Sheet(reach, -reach, reach, 1, ABOVE_MARK + lift));
    }

    private static void hedge(State state, PoseStack poseStack, SubmitNodeCollector collector) {
        float height = HEDGE_HEIGHT * Math.min(1, state.progress / SPROUTS_FOR);
        float radius = state.halfWidth;
        collector.submitCustomGeometry(poseStack, RenderTypes.entityTranslucent(HEDGE), (pose, buffer) -> {
            for (int slice = 0; slice < SLICES; slice++) {
                float from = slice * 360F / SLICES;
                if (Math.abs(Mth.wrapDegrees(from + 180F / SLICES - state.turn)) <= DeadEnd.HALF_GAP_DEGREES) {
                    continue;
                }
                double start = Math.toRadians(from);
                double end = Math.toRadians(from + 360F / SLICES);
                float x0 = (float) -Math.sin(start) * radius;
                float z0 = (float) Math.cos(start) * radius;
                float x1 = (float) -Math.sin(end) * radius;
                float z1 = (float) Math.cos(end) * radius;
                float u = slice % 3 / 3F;
                foam(buffer, pose, state, x0, 0, z0, u, 1);
                foam(buffer, pose, state, x1, 0, z1, u + 1 / 3F, 1);
                foam(buffer, pose, state, x1, height, z1, u + 1 / 3F, 0);
                foam(buffer, pose, state, x0, height, z0, u, 0);
            }
        });
    }

    private static void portrait(State state, PoseStack poseStack, SubmitNodeCollector collector) {
        Identifier painting = texture("marble_frame_" + Mth.clamp((int) state.length, 1, FRAMES));
        float half = Math.min(state.halfWidth, WIDEST_FRAME);
        poseStack.pushPose();
        poseStack.rotateDegrees(Axis.YP, -state.turn);
        collector.submitCustomGeometry(poseStack, RenderTypes.entityTranslucent(painting), (pose, buffer) -> {
            foam(buffer, pose, state, -half, HUNG_AT, OFF_THE_WALL, 1, 1);
            foam(buffer, pose, state, half, HUNG_AT, OFF_THE_WALL, 0, 1);
            foam(buffer, pose, state, half, HUNG_AT + half * 2, OFF_THE_WALL, 0, 0);
            foam(buffer, pose, state, -half, HUNG_AT + half * 2, OFF_THE_WALL, 1, 0);
        });
        poseStack.popPose();
    }

    private static void beyond(State state, PoseStack poseStack, SubmitNodeCollector collector, Identifier texture) {
        collector.submitCustomGeometry(poseStack, RenderTypes.entityTranslucent(texture), (pose, buffer) -> {
            for (int slice = 0; slice < SLICES; slice++) {
                shore(buffer, pose, state, slice, false);
                shore(buffer, pose, state, slice, true);
                shore(buffer, pose, state, slice + 1, true);
                shore(buffer, pose, state, slice + 1, false);
            }
        });
    }

    private static void shore(VertexConsumer buffer, PoseStack.Pose pose, State state, int slice, boolean atTheWall) {
        double turn = slice * 2 * Math.PI / SLICES;
        float alongX = (float) Math.cos(turn);
        float alongZ = (float) Math.sin(turn);
        float away = state.halfWidth;
        if (atTheWall) {
            away = Math.max(away, Math.min(toTheWall(state.length, alongX), toTheWall(state.turn, alongZ)));
        }
        float x = state.length + alongX * away;
        float z = state.turn + alongZ * away;
        buffer.addVertex(pose, x, ABOVE_GROUND, z).setColor(-1).setUv(x / 4, z / 4).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(state.lightCoords).setNormal(0, 1, 0);
    }

    private static float toTheWall(float offset, float towards) {
        if (Mth.abs(towards) < 1.0E-4F) {
            return Float.MAX_VALUE;
        }
        return ((towards > 0 ? LAIR_REACH : -LAIR_REACH) - offset) / towards;
    }

    private static void ring(State state, PoseStack poseStack, SubmitNodeCollector collector, Identifier texture, float outer, float height) {
        float inner = state.turn;
        collector.submitCustomGeometry(poseStack, RenderTypes.entityTranslucent(texture), (pose, buffer) -> {
            for (int slice = 0; slice < SLICES; slice++) {
                rim(buffer, pose, state, slice, inner, height, 0);
                rim(buffer, pose, state, slice, outer, height, (outer - inner) / 2);
                rim(buffer, pose, state, slice + 1, outer, height, (outer - inner) / 2);
                rim(buffer, pose, state, slice + 1, inner, height, 0);
            }
        });
    }

    private static void rim(VertexConsumer buffer, PoseStack.Pose pose, State state, int slice, float away, float height, float v) {
        double turn = slice * 2 * Math.PI / SLICES;
        buffer.addVertex(pose, (float) Math.cos(turn) * away, height, (float) Math.sin(turn) * away).setColor(-1).setUv(slice / 2F, -v)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(state.lightCoords).setNormal(0, 1, 0);
    }

    private static void front(State state, PoseStack poseStack, SubmitNodeCollector collector, Identifier texture, float angle, float behind) {
        float up = Mth.sin(angle);
        float ahead = Mth.cos(angle);
        float wide = state.halfWidth;
        float footY = ABOVE_MARK + behind * ahead;
        float footZ = -behind * up;
        collector.submitCustomGeometry(poseStack, RenderTypes.entityTranslucent(texture), (pose, buffer) -> {
            foam(buffer, pose, state, -wide, footY, footZ, 0, 1);
            foam(buffer, pose, state, wide, footY, footZ, 1, 1);
            foam(buffer, pose, state, wide, footY + up * state.length, footZ + ahead * state.length, 1, 0);
            foam(buffer, pose, state, -wide, footY + up * state.length, footZ + ahead * state.length, 0, 0);
        });
    }

    private static void jar(State state, PoseStack poseStack, SubmitNodeCollector collector) {
        float fallen = Math.min(1, state.progress / state.landsAt);
        float lifted = FALLS_FROM * (1 - fallen * fallen);
        poseStack.pushPose();
        poseStack.translate(0, lifted, 0);
        poseStack.scale(1, state.length / (state.halfWidth * JAR_HEIGHT), 1);
        dome(state, poseStack, collector, GLASS, state.halfWidth, new float[][] {
                {1, 0}, {1, 0.65F}, {0.92F, 0.85F}, {0.7F, 1.02F}, {0.35F, 1.12F}, {0.08F, JAR_HEIGHT}});
        dome(state, poseStack, collector, KNOB, state.halfWidth, new float[][] {
                {0.08F, JAR_HEIGHT}, {0.16F, JAR_HEIGHT + 0.08F}, {0.16F, JAR_HEIGHT + 0.18F}, {0, JAR_HEIGHT + 0.26F}});
        poseStack.popPose();
    }

    private static void dome(State state, PoseStack poseStack, SubmitNodeCollector collector, Identifier texture, float size, float[][] rings) {
        collector.submitCustomGeometry(poseStack, RenderTypes.entityTranslucent(texture), (pose, buffer) -> {
            for (int ring = 0; ring + 1 < rings.length; ring++) {
                for (int pane = 0; pane < PANES; pane++) {
                    pane(buffer, pose, state, size, rings[ring], pane, 0, ring == 0);
                    pane(buffer, pose, state, size, rings[ring], pane + 1, 1, ring == 0);
                    pane(buffer, pose, state, size, rings[ring + 1], pane + 1, 1, false);
                    pane(buffer, pose, state, size, rings[ring + 1], pane, 0, false);
                }
            }
        });
    }

    private static void crest(State state, PoseStack poseStack, SubmitNodeCollector collector, float behind) {
        float wide = state.halfWidth;
        float high = state.length * (1 - behind * 0.35F);
        float curl = 0.7F;
        float repeats = Math.max(1, Math.round(wide * 2 / high));
        collector.submitCustomGeometry(poseStack, RenderTypes.entityTranslucentCull(CREST), (pose, buffer) -> {
            for (int side : new int[] {1, -1}) {
                foam(buffer, pose, state, side * wide, 0, -behind, repeats, 1);
                foam(buffer, pose, state, side * wide, high, curl - behind, repeats, 0);
                foam(buffer, pose, state, -side * wide, high, curl - behind, 0, 0);
                foam(buffer, pose, state, -side * wide, 0, -behind, 0, 1);
            }
        });
    }

    private static void pane(VertexConsumer buffer, PoseStack.Pose pose, State state, float size, float[] ring, int pane, int u, boolean foot) {
        double turn = pane * 2 * Math.PI / PANES;
        buffer.addVertex(pose, (float) Math.cos(turn) * ring[0] * size, ring[1] * size, (float) Math.sin(turn) * ring[0] * size)
                .setColor(-1).setUv(u, foot ? 1 : 1 - ring[1] / (JAR_HEIGHT + 0.26F))
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(state.lightCoords).setNormal(0, 1, 0);
    }

    private static void foam(VertexConsumer buffer, PoseStack.Pose pose, State state, float x, float y, float z, float u, float v) {
        buffer.addVertex(pose, x, y, z).setColor(-1).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(state.lightCoords)
                .setNormal(0, 1, 0);
    }

    private record Sheet(float halfWidth, float from, float to, float repeats, float height) {}

    private static void flat(State state, PoseStack poseStack, SubmitNodeCollector collector, Identifier texture, Sheet sheet) {
        collector.submitCustomGeometry(poseStack, RenderTypes.entityTranslucent(texture), (pose, buffer) -> {
            corner(buffer, pose, state, sheet, 0, 0);
            corner(buffer, pose, state, sheet, 0, 1);
            corner(buffer, pose, state, sheet, 1, 1);
            corner(buffer, pose, state, sheet, 1, 0);
        });
    }

    private static void corner(VertexConsumer buffer, PoseStack.Pose pose, State state, Sheet sheet, int x, int z) {
        buffer.addVertex(pose, (x * 2 - 1) * sheet.halfWidth(), sheet.height(), z == 0 ? sheet.from() : sheet.to()).setColor(-1)
                .setUv(x, (1 - z) * sheet.repeats()).setOverlay(OverlayTexture.NO_OVERLAY).setLight(state.lightCoords).setNormal(0, 1, 0);
    }
}
