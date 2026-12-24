package dev.crawlmode.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.crawlmode.CrawlMode;
import dev.crawlmode.magic.Sign;
import dev.crawlmode.magic.SpellZone;
import dev.crawlmode.magic.ZoneKind;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.chicken.Chicken;
import net.minecraft.world.phys.Vec3;

final class SpellZoneRenderer extends EntityRenderer<SpellZone, SpellZoneRenderer.State> {
    private static final Identifier SEAL = texture("seal");
    private static final Identifier CURTAIN = texture("curtain");
    private static final Identifier BUBBLE = texture("bubble");
    private static final Identifier VORTEX = texture("vortex");
    private static final Identifier SPIKE = texture("spike");
    private static final Identifier ROCK = texture("rock");
    private static final Identifier SIGNS = texture("signs");
    private static final Identifier CRITIC = texture("critic");
    private static final Identifier GUM = texture("gum");
    private static final Identifier PRINT = texture("print");
    private static final Identifier PAPER = texture("paper");
    private static final Identifier LOOKING_GLASS = texture("looking_glass");
    private static final int GLOBE_RINGS = 10;
    private static final int GLOBE_SLICES = 20;
    private static final double SIGN_SIZE = 0.32;
    private static final Vec3 BEAM_FROM = new Vec3(-0.28, -0.3, 0.35);
    private static final int WHITE = 0xFFFFFF;
    private static final double GROUND_GAP = 0.03;
    private static final int CURTAIN_FRAMES = 4;
    private static final double CURTAIN_TILE = 1.5;
    private static final int DOME_RINGS = 8;
    private static final int DOME_SLICES = 20;
    private static final int BEAM_SIDES = 14;
    private static final double BEAM_HEIGHT = 5;
    private static final int SPIKE_RINGS = 3;
    private static final float ROCK_FALLS_FOR = 9;
    private static final double ARC_STEP = 0.7;

    static final class State extends EntityRenderState {
        private ZoneKind kind;
        private int colour;
        private float age;
        private float life;
        private float radius;
        private int id;
        private int count;
        private float height;
        private Vec3 aside = Vec3.ZERO;
        private Vec3 look = Vec3.ZERO;
        private EntityRenderState disguise;
        private Vec3 reach;
        private final List<Vec3> rocks = new ArrayList<>();

        private double fade(float in, float out) {
            return Math.clamp(Math.min(age / in, (life - age) / out), 0, 1);
        }
    }

    private final EntityRenderDispatcher others;
    private Chicken chicken;

    SpellZoneRenderer(EntityRendererProvider.Context context) {
        super(context);
        others = context.getEntityRenderDispatcher();
    }

    static Identifier texture(String name) {
        return Identifier.fromNamespaceAndPath(CrawlMode.MOD_ID, "textures/entity/spell/" + name + ".png");
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public boolean shouldRender(SpellZone zone, Frustum frustum, double x, double y, double z, float partialTick) {
        return zone.shouldRender(x, y, z);
    }

    @Override
    public void extractRenderState(SpellZone zone, State state, float partialTick) {
        super.extractRenderState(zone, state, partialTick);
        state.kind = zone.kind();
        state.colour = zone.colour();
        state.age = zone.tickCount + partialTick;
        state.life = zone.life();
        state.radius = zone.radius();
        state.id = zone.getId();
        state.reach = zone.reach();
        state.count = zone.count();
        state.aside = Vec3.ZERO;
        state.disguise = null;
        zone.followed().ifPresent(leader -> {
            state.aside = leader.getPosition(partialTick).subtract(zone.getPosition(partialTick));
            state.height = leader.getBbHeight();
            state.look = leader.getViewVector(partialTick);
            if (state.kind == ZoneKind.RAY) {
                Vec3 hand = BEAM_FROM.xRot(-leader.getXRot(partialTick) * Mth.DEG_TO_RAD).yRot(-leader.getYRot(partialTick) * Mth.DEG_TO_RAD);
                Vec3 end = state.look.scale(state.reach.length());
                state.aside = state.aside.add(0, leader.getEyeHeight(), 0).add(hand);
                state.reach = end.subtract(hand);
            } else if (state.kind == ZoneKind.CHICKEN && leader instanceof LivingEntity monster) {
                state.disguise = disguise(monster, state, partialTick);
            }
        });
        state.rocks.clear();
        for (int rock = 0; state.kind == ZoneKind.ROCKS && rock < zone.count(); rock++) {
            state.rocks.add(zone.rockOffset(rock));
        }
    }

    private EntityRenderState disguise(LivingEntity monster, State state, float partialTick) {
        if (chicken == null || chicken.level() != monster.level()) {
            chicken = new Chicken(EntityTypes.CHICKEN, monster.level());
        }
        chicken.setId(monster.getId());
        chicken.tickCount = monster.tickCount;
        chicken.setPos(monster.position());
        EntityRenderState drawn = others.extractEntity(chicken, partialTick);
        drawn.lightCoords = state.lightCoords;
        if (drawn instanceof LivingEntityRenderState bird) {
            bird.bodyRot = monster.getPreciseBodyRotation(partialTick);
            bird.yRot = 0;
            bird.walkAnimationPos = monster.walkAnimation.position(partialTick);
            bird.walkAnimationSpeed = monster.walkAnimation.speed(partialTick);
        }
        return drawn;
    }

    @Override
    public void submit(State state, PoseStack poses, SubmitNodeCollector collector, CameraRenderState camera) {
        poses.pushPose();
        poses.translate(state.aside.x, state.aside.y, state.aside.z);
        switch (state.kind) {
            case ARC -> glowing(poses, collector, mesh -> arc(mesh, state));
            case SEAL -> seal(state, poses, collector, state.radius * Mth.clamp(state.age / 5, 0.2F, 1), state.fade(3, 10));
            case BEAM -> {
                seal(state, poses, collector, state.radius * 1.5, state.fade(3, 10));
                glowing(poses, collector, mesh -> beam(mesh, state));
            }
            case SPIKES -> {
                seal(state, poses, collector, state.radius * Mth.clamp(state.age / 6, 0.1F, 1), 0.8 * state.fade(2, 14));
                textured(poses, collector, SPIKE, mesh -> spikes(mesh, state));
            }
            case CURTAIN -> textured(poses, collector, CURTAIN, mesh -> curtain(mesh, state));
            case ROCKS -> {
                double pulse = 0.65 + 0.35 * Math.sin(state.age * 0.7);
                seal(state, poses, collector, state.radius + 0.6, pulse * state.fade(4, 10));
                textured(poses, collector, ROCK, mesh -> rocks(mesh, state));
            }
            case DOME -> {
                seal(state, poses, collector, state.radius, 0.7 * state.fade(5, 10));
                textured(poses, collector, BUBBLE, mesh -> dome(mesh, state));
            }
            case VORTEX -> vortex(state, poses, collector, camera);
            case UNSEEN -> {}
            case RAY -> glowing(poses, collector, mesh -> ray(mesh, state));
            case SIGN -> sign(state, poses, collector, camera);
            case CRITIC -> critic(state, poses, collector);
            case PRINT -> flat(state, poses, collector, PRINT, 0.75, (state.age < 15 ? 0.35 : 0.85 + 0.15 * Math.sin(state.age * 0.2)));
            case GUM -> flat(state, poses, collector, GUM, state.radius * 1.25 * Math.clamp(state.age / 5, 0.2, 1), 1);
            case PAPERS -> panels(state, poses, collector, PAPER, state.radius, 11, 0.24, 0.24, 1);
            case MIRRORS -> panels(state, poses, collector, LOOKING_GLASS, state.radius, 4, 0.26, 0.4, 0.9);
            case CHICKEN -> {
                if (state.disguise != null) {
                    others.submit(state.disguise, camera, 0, 0, 0, poses, collector);
                }
            }
        }
        poses.popPose();
        super.submit(state, poses, collector, camera);
    }

    private static void textured(PoseStack poses, SubmitNodeCollector collector, Identifier texture, Consumer<Mesh> drawing) {
        submit(poses, collector, RenderTypes.entityTranslucentEmissive(texture), drawing);
    }

    private static void glowing(PoseStack poses, SubmitNodeCollector collector, Consumer<Mesh> drawing) {
        submit(poses, collector, RenderTypes.lightning(), drawing);
    }

    private static void submit(PoseStack poses, SubmitNodeCollector collector, RenderType type, Consumer<Mesh> drawing) {
        collector.submitCustomGeometry(poses, type, (pose, buffer) -> drawing.accept(new Mesh(pose, buffer)));
    }

    private static void seal(State state, PoseStack poses, SubmitNodeCollector collector, double radius, double alpha) {
        int colour = Mesh.tint(state.colour, alpha);
        poses.pushPose();
        poses.translate(0, GROUND_GAP, 0);
        poses.rotate(Axis.YP.rotationDegrees(state.age * 2.5F));
        textured(poses, collector, SEAL, mesh -> mesh.flat(colour, radius));
        poses.popPose();
    }

    private static void flat(State state, PoseStack poses, SubmitNodeCollector collector, Identifier texture, double half, double alpha) {
        int colour = Mesh.tint(WHITE, alpha * state.fade(2, 10));
        poses.pushPose();
        poses.translate(0, GROUND_GAP, 0);
        poses.rotate(Axis.YP.rotationDegrees(state.id * 53 % 360));
        textured(poses, collector, texture, mesh -> mesh.flat(colour, half));
        poses.popPose();
    }

    private static void sign(State state, PoseStack poses, SubmitNodeCollector collector, CameraRenderState camera) {
        int signs = Sign.values().length;
        double size = SIGN_SIZE * Math.clamp(state.age / 4, 0.1, 1);
        int colour = Mesh.tint(WHITE, state.fade(1, 5));
        poses.pushPose();
        poses.translate(0, state.height + 0.55 + 0.05 * Math.sin(state.age * 0.15), 0);
        poses.rotate(camera.orientation);
        textured(poses, collector, SIGNS, mesh -> mesh.upright(colour, size, -size, size,
                0, (float) state.count / signs, 1, (float) (state.count + 1) / signs));
        poses.popPose();
    }

    private static void critic(State state, PoseStack poses, SubmitNodeCollector collector) {
        double size = 0.42 * state.fade(6, 6);
        poses.pushPose();
        poses.translate(0, 0.08 * Math.sin(state.age * 0.12), 0);
        poses.rotate(Axis.YP.rotation((float) Mth.atan2(state.reach.x, state.reach.z)));
        poses.rotate(Axis.XP.rotation((float) -Mth.atan2(state.reach.y, state.reach.horizontalDistance())));
        textured(poses, collector, CRITIC, mesh -> {
            for (int ring = 0; ring < GLOBE_RINGS; ring++) {
                for (int slice = 0; slice < GLOBE_SLICES; slice++) {
                    mesh.textured(-1, globe(size, ring, slice), globe(size, ring, slice + 1), globe(size, ring + 1, slice + 1),
                            globe(size, ring + 1, slice));
                }
            }
        });
        poses.popPose();
    }

    private static Mesh.Corner globe(double radius, int ring, int slice) {
        double up = Math.PI * ring / GLOBE_RINGS - Math.PI / 2;
        double turn = 2 * Math.PI * slice / GLOBE_SLICES;
        Vec3 out = new Vec3(Math.sin(turn + Math.PI) * Math.cos(up), Math.sin(up), Math.cos(turn + Math.PI) * Math.cos(up));
        return new Mesh.Corner(out.scale(radius), (float) slice / GLOBE_SLICES, 1 - (float) ring / GLOBE_RINGS);
    }

    private static void panels(State state, PoseStack poses, SubmitNodeCollector collector, Identifier texture, double radius, float speed,
            double halfWidth, double halfHeight, double alpha) {
        int colour = Mesh.tint(WHITE, alpha * state.fade(4, 6));
        for (int panel = 0; panel < state.count; panel++) {
            poses.pushPose();
            poses.rotate(Axis.YP.rotationDegrees(state.age * speed + 360F * panel / state.count));
            poses.translate(0, 0.95 + 0.18 * Math.sin(state.age * 0.2 + 2 * panel), radius);
            textured(poses, collector, texture, mesh -> mesh.upright(colour, halfWidth, -halfHeight, halfHeight, 0, 0, 1, 1));
            poses.popPose();
        }
    }

    private static void ray(Mesh mesh, State state) {
        double alpha = state.fade(2, 5);
        double pulse = 1 + 0.2 * Math.sin(state.age * 1.3);
        bar(mesh, Vec3.ZERO, state.reach, state.radius * 0.3 * pulse, Mesh.tint(state.colour, 0.4 * alpha));
        bar(mesh, Vec3.ZERO, state.reach, state.radius * 0.15 * pulse, Mesh.tint(Mesh.mix(state.colour, WHITE, 0.4F), 0.6 * alpha));
        bar(mesh, Vec3.ZERO, state.reach, state.radius * 0.06, Mesh.tint(WHITE, alpha));
    }

    private static void arc(Mesh mesh, State state) {
        RandomSource random = RandomSource.create(state.id * 31L + (long) (state.age / 2));
        int steps = Math.max(3, (int) (state.reach.length() / ARC_STEP));
        double alpha = 1 - state.age / state.life;
        for (int strand = 0; strand < 2; strand++) {
            Vec3 from = Vec3.ZERO;
            for (int step = 1; step <= steps; step++) {
                double jitter = step == steps ? 0 : Math.min(0.28, 0.12 * step);
                Vec3 to = state.reach.scale((double) step / steps).add(
                        jitter * random.nextGaussian(), jitter * random.nextGaussian(), jitter * random.nextGaussian());
                double thick = state.radius * Math.min(1, 0.25 + from.length() / 3);
                bar(mesh, from, to, thick, Mesh.tint(state.colour, 0.45 * alpha));
                bar(mesh, from, to, thick * 0.35, Mesh.tint(WHITE, alpha));
                from = to;
            }
        }
    }

    private static void bar(Mesh mesh, Vec3 from, Vec3 to, double half, int colour) {
        Vec3 along = to.subtract(from).normalize();
        Vec3 side = along.cross(Math.abs(along.y) > 0.9 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0)).normalize().scale(half);
        for (Vec3 across : List.of(side, along.cross(side))) {
            mesh.glow(from.subtract(across), colour, from.add(across), colour, to.add(across), colour, to.subtract(across), colour);
        }
    }

    private static void beam(Mesh mesh, State state) {
        int strong = Mesh.tint(state.colour, 0.35 * state.fade(4, 12));
        int gone = Mesh.tint(state.colour, 0);
        for (int side = 0; side < BEAM_SIDES; side++) {
            Vec3 one = around(side, BEAM_SIDES).scale(state.radius);
            Vec3 other = around(side + 1, BEAM_SIDES).scale(state.radius);
            Vec3 up = new Vec3(0, BEAM_HEIGHT, 0);
            mesh.glow(one, strong, other, strong, other.scale(0.6).add(up), gone, one.scale(0.6).add(up), gone);
        }
    }

    private static void spikes(Mesh mesh, State state) {
        RandomSource random = RandomSource.create(state.id);
        for (int ring = 1; ring <= SPIKE_RINGS; ring++) {
            double out = state.radius * ring / (SPIKE_RINGS + 0.3);
            double grown = Math.clamp((state.age - ring * 2) / 3, 0, 1) * state.fade(1, 8);
            int count = (int) (out * 4.5);
            for (int i = 0; i < count; i++) {
                Vec3 way = around(i + random.nextFloat() * 0.5, count);
                double height = (0.6 + 0.8 * random.nextFloat()) * grown;
                double half = 0.16 + 0.1 * random.nextFloat();
                spike(mesh, way.scale(out), way.scale(0.35 * height), half, height);
            }
        }
    }

    private static void spike(Mesh mesh, Vec3 foot, Vec3 lean, double half, double height) {
        if (height <= 0) {
            return;
        }
        Vec3 tip = lean.add(0, height, 0);
        for (Vec3 side : List.of(new Vec3(half, 0, half), new Vec3(half, 0, -half))) {
            mesh.textured(0xF0FFFFFF, new Mesh.Corner(foot.subtract(side), 0, 1), new Mesh.Corner(foot.add(side), 1, 1),
                    new Mesh.Corner(foot.add(side).add(tip), 1, 0), new Mesh.Corner(foot.subtract(side).add(tip), 0, 0));
        }
    }

    private static void curtain(Mesh mesh, State state) {
        double width = state.reach.horizontalDistance();
        int tiles = Math.max(1, (int) Math.round(width / CURTAIN_TILE));
        double drawn = Math.clamp(state.age / 6, 0, 1);
        double top = state.radius;
        double hem = top * (1 - drawn);
        int colour = Mesh.tint(WHITE, 0.72 * state.fade(1, 12));
        Vec3 across = state.reach.normalize();
        Vec3 depth = new Vec3(-across.z, 0, across.x);
        for (int layer = 0; layer < 2; layer++) {
            for (int tile = 0; tile < tiles; tile++) {
                int frame = Math.floorMod((int) (state.age / 2.5F) + tile + layer * 2, CURTAIN_FRAMES);
                float v0 = (float) frame / CURTAIN_FRAMES;
                float v1 = (float) (frame + drawn) / CURTAIN_FRAMES;
                Vec3 offset = depth.scale(layer * 0.35 - 0.175 + 0.08 * Math.sin(state.age * 0.15 + tile));
                Vec3 next = depth.scale(layer * 0.35 - 0.175 + 0.08 * Math.sin(state.age * 0.15 + tile + 1));
                Vec3 left = state.reach.scale((double) tile / tiles).add(offset);
                Vec3 right = state.reach.scale((double) (tile + 1) / tiles).add(next);
                mesh.textured(colour, new Mesh.Corner(left.add(0, hem, 0), 0, v1), new Mesh.Corner(right.add(0, hem, 0), 1, v1),
                        new Mesh.Corner(right.add(0, top, 0), 1, v0), new Mesh.Corner(left.add(0, top, 0), 0, v0));
            }
        }
    }

    private static void rocks(Mesh mesh, State state) {
        for (int rock = 0; rock < state.rocks.size(); rock++) {
            float untilLanding = SpellZone.rockLandsAt(rock) - state.age;
            if (untilLanding > ROCK_FALLS_FOR || untilLanding < -10) {
                continue;
            }
            double fallen = Math.clamp(1 - untilLanding / ROCK_FALLS_FOR, 0, 1);
            double sunk = Math.clamp(-untilLanding / 10, 0, 1);
            double half = 0.42 + 0.12 * (rock % 3);
            double height = Math.max(0, state.reach.y - 2 * half) * (1 - fallen * fallen) - sunk * half * 2;
            cube(mesh, state.rocks.get(rock).add(0, height + half, 0), half, rock + state.age * 0.12F * (untilLanding > 0 ? 1 : 0));
        }
    }

    private static void cube(Mesh mesh, Vec3 centre, double half, float turn) {
        Vec3 x = new Vec3(half, 0, 0).yRot(turn);
        Vec3 z = new Vec3(0, 0, half).yRot(turn);
        Vec3 y = new Vec3(0, half, 0);
        face(mesh, centre.add(y), x, z, 1);
        face(mesh, centre.subtract(y), x, z, 0.45F);
        face(mesh, centre.add(x), z, y, 0.8F);
        face(mesh, centre.subtract(x), z, y, 0.8F);
        face(mesh, centre.add(z), x, y, 0.65F);
        face(mesh, centre.subtract(z), x, y, 0.65F);
    }

    private static void face(Mesh mesh, Vec3 centre, Vec3 right, Vec3 up, float light) {
        int colour = Mesh.mix(0, WHITE, light);
        mesh.textured(colour, new Mesh.Corner(centre.subtract(right).subtract(up), 0, 1),
                new Mesh.Corner(centre.add(right).subtract(up), 1, 1), new Mesh.Corner(centre.add(right).add(up), 1, 0),
                new Mesh.Corner(centre.subtract(right).add(up), 0, 0));
    }

    private static void dome(Mesh mesh, State state) {
        double grown = 1 - Math.pow(1 - Math.clamp(state.age / 8, 0, 1), 3);
        double wobble = 1 + 0.012 * Math.sin(state.age * 0.3);
        double radius = state.radius * grown * wobble;
        int colour = Mesh.tint(state.colour, 0.85 * state.fade(2, 6));
        for (int ring = 0; ring < DOME_RINGS; ring++) {
            for (int slice = 0; slice < DOME_SLICES; slice++) {
                mesh.textured(colour, domeCorner(radius, ring, slice), domeCorner(radius, ring, slice + 1),
                        domeCorner(radius, ring + 1, slice + 1), domeCorner(radius, ring + 1, slice));
            }
        }
    }

    private static Mesh.Corner domeCorner(double radius, int ring, int slice) {
        double up = Math.PI / 2 * ring / DOME_RINGS;
        Vec3 out = around(slice, DOME_SLICES).scale(Math.cos(up));
        return new Mesh.Corner(out.add(0, Math.sin(up), 0).scale(radius), (float) slice / DOME_SLICES, 1 - (float) ring / DOME_RINGS);
    }

    private static void vortex(State state, PoseStack poses, SubmitNodeCollector collector, CameraRenderState camera) {
        double alpha = state.fade(5, 8);
        int bright = Mesh.mix(state.colour, WHITE, 0.3F);
        double size = 0.4 * state.radius * Math.clamp(state.age / 8, 0.1, 1);
        poses.pushPose();
        for (int disc = 0; disc < 3; disc++) {
            double half = size * (1 - 0.28 * disc);
            int colour = Mesh.tint(disc == 1 ? Mesh.mix(state.colour, WHITE, 0.65F) : bright, alpha);
            poses.pushPose();
            poses.translate(0, 0.35 - 0.4 * disc, 0);
            poses.rotate(Axis.YP.rotationDegrees(-state.age * (14 + 9 * disc)));
            textured(poses, collector, VORTEX, mesh -> mesh.flat(colour, half));
            poses.popPose();
        }
        poses.rotate(camera.orientation);
        poses.rotate(Axis.ZP.rotationDegrees(state.age * 18));
        textured(poses, collector, VORTEX, mesh -> mesh.upright(Mesh.tint(bright, alpha), size, -size, size,
                0, 0, 1, 1));
        poses.popPose();
    }

    private static Vec3 around(double index, int of) {
        double angle = 2 * Math.PI * index / of;
        return new Vec3(Math.cos(angle), 0, Math.sin(angle));
    }
}
