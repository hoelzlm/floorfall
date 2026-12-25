package dev.crawlmode.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.crawlmode.CrawlMode;
import dev.crawlmode.engine.LootTier;
import dev.crawlmode.lootbox.LootBoxShow;
import java.util.EnumMap;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

final class LootBoxShowRenderer extends EntityRenderer<LootBoxShow, LootBoxShowRenderer.State> {
    static final float LID_FLIES_FOR = 14;
    private static final int BRIGHT = 15;
    private static final int WHITE = 0xFFFFFFFF;
    private static final int LOST = 0xFF6E6A72;
    private static final int LIGHT = 0xFFFFFF;
    private static final float MODEL_HEIGHT = 1.501F;
    private static final float DROP_TICKS = 5;
    private static final float DROP_HEIGHT = 0.9F;
    private static final float LID_TICKS = 6;
    private static final float RISE_TICKS = 7;
    private static final float LEAVE_TICKS = 7;
    private static final double PRIZE_HEIGHT = 0.38;
    private static final double NAME_BELOW = 0.22;
    private static final double NAME_AHEAD = 0.75;
    private static final float NAME_SIZE = 0.6F;
    private static final Vec3 NAME_AT = new Vec3(0, -0.5, 0);
    private static final double PRIZE_AHEAD = 0.4;
    private static final float BOX_SIZE = 0.85F;
    private static final float PRIZE_SIZE = 1.5F;
    private static final double CONE_HEIGHT = 1.6;
    private static final double MOUTH = 0.36;
    private static final double SPREAD = 0.95;
    private static final double SOFT = 0.7;
    private static final int RAYS = 8;
    private static final float SWAY = 38;
    private static final float FLAT = 0.22F;

    static final class State extends EntityRenderState {
        float lid;
        float sinceBurst;
        private LootTier tier;
        private boolean lost;
        private float yaw;
        private float age;
        private float sinceOpen;
        private float sincePrize;
        private float gone;
        private Component name;
        private final ItemStackRenderState prize = new ItemStackRenderState();
        private final ItemStackRenderState before = new ItemStackRenderState();
    }

    private final Map<LootTier, LootBoxModel> models = new EnumMap<>(LootTier.class);
    private final ItemModelResolver items;

    LootBoxShowRenderer(EntityRendererProvider.Context context) {
        super(context);
        layers().forEach((tier, layer) -> models.put(tier, new LootBoxModel(context.bakeLayer(layer))));
        items = context.getItemModelResolver();
        shadowRadius = 0.5F;
    }

    static Map<LootTier, ModelLayerLocation> layers() {
        return Stream.of(LootTier.values()).collect(Collectors.toMap(tier -> tier,
                tier -> new ModelLayerLocation(Identifier.fromNamespaceAndPath(CrawlMode.MOD_ID, shape(tier)), "main")));
    }

    static String shape(LootTier tier) {
        return tier.key() + "_loot_box";
    }

    private static Identifier texture(LootTier tier) {
        return Identifier.fromNamespaceAndPath(CrawlMode.MOD_ID, "textures/item/" + shape(tier) + "_box.png");
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(LootBoxShow show, State state, float partialTicks) {
        super.extractRenderState(show, state, partialTicks);
        state.tier = show.tier();
        state.lost = show.isLost();
        state.yaw = show.getYRot();
        state.age = show.tickCount + partialTicks;
        state.sinceBurst = state.lost ? Math.max(0, state.age - LootBoxShow.BURST_AT) : 0;
        state.sinceOpen = show.isOpen() ? state.age - show.openSince() : 0;
        state.lid = overshoot(Mth.clamp(state.sinceOpen / LID_TICKS, 0, 1));
        state.gone = show.isVanishing() ? Mth.clamp((state.age - show.vanishingSince()) / LootBoxShow.VANISHING_TICKS, 0, 1) : 0;
        state.sincePrize = state.age - show.prizeSince();
        ItemStack prize = show.prize();
        items.updateForNonLiving(state.prize, prize, ItemDisplayContext.GROUND, show);
        items.updateForNonLiving(state.before, show.prizeBefore(), ItemDisplayContext.GROUND, show);
        state.name = prize.isEmpty() ? null : prize.getCount() > 1
                ? Component.literal(prize.getCount() + "x ").append(prize.getStyledHoverName()) : prize.getStyledHoverName();
    }

    private static float overshoot(float share) {
        float back = share - 1;
        return 1 + 2.7F * back * back * back + 1.7F * back * back;
    }

    @Override
    protected int getBlockLightLevel(LootBoxShow show, BlockPos pos) {
        return BRIGHT;
    }

    @Override
    protected boolean affectedByCulling(LootBoxShow show) {
        return false;
    }

    @Override
    public void submit(State state, PoseStack poses, SubmitNodeCollector collector, CameraRenderState camera) {
        LootBoxModel model = models.get(state.tier);
        double mouth = model.mouthHeight() * BOX_SIZE;
        poses.pushPose();
        poses.rotate(Axis.YP.rotationDegrees(180 - state.yaw));
        float size = BOX_SIZE * (1 - state.gone);
        poses.scale(size, size, size);
        poses.pushPose();
        move(state, poses);
        poses.scale(-1, -1, 1);
        poses.translate(0, -MODEL_HEIGHT, 0);
        collector.submitModel(model, state, poses, RenderTypes.entityCutout(texture(state.tier)), state.lightCoords,
                OverlayTexture.NO_OVERLAY, state.sinceBurst > 0 ? LOST : WHITE, null, state.outlineColor);
        poses.popPose();
        if (state.sinceOpen > 0) {
            poses.pushPose();
            poses.translate(0, model.mouthHeight(), 0);
            collector.submitCustomGeometry(poses, RenderTypes.lightning(), (pose, buffer) -> light(new Mesh(pose, buffer), state));
            poses.popPose();
        }
        poses.popPose();
        if (!state.prize.isEmpty()) {
            float rise = overshoot(Mth.clamp(state.sincePrize / RISE_TICKS, 0, 1));
            prize(state.prize, state, poses, collector, mouth + PRIZE_HEIGHT * rise, PRIZE_AHEAD * rise, rise * (1 - state.gone));
            float leave = Mth.clamp(state.sincePrize / LEAVE_TICKS, 0, 1);
            if (!state.before.isEmpty() && leave < 1) {
                prize(state.before, state, poses, collector, mouth + PRIZE_HEIGHT - 0.2 * leave, PRIZE_AHEAD + 1.4 * leave, 1 - leave);
            }
            if (state.gone == 0) {
                Vec3 ahead = Vec3.directionFromRotation(0, state.yaw).scale(NAME_AHEAD);
                poses.pushPose();
                poses.translate(ahead.x, mouth - NAME_BELOW, ahead.z);
                poses.scale(NAME_SIZE, NAME_SIZE, NAME_SIZE);
                collector.submitNameTag(poses, NAME_AT, 0, state.name, true, LightCoordsUtil.FULL_BRIGHT, camera);
                poses.popPose();
            }
        }
        super.submit(state, poses, collector, camera);
    }

    private static void move(State state, PoseStack poses) {
        if (state.age < DROP_TICKS) {
            float left = 1 - state.age / DROP_TICKS;
            poses.translate(0, DROP_HEIGHT * left * left, 0);
            return;
        }
        if (state.lost) {
            float swell = Mth.clamp((state.age - DROP_TICKS) / (LootBoxShow.BURST_AT - DROP_TICKS), 0, 1);
            if (state.sinceBurst > 0) {
                float fall = Mth.clamp(state.sinceBurst / 4, 0, 1);
                poses.scale(Mth.lerp(fall, 1.4F, 1.15F), Mth.lerp(fall, 1.4F, FLAT), Mth.lerp(fall, 1.4F, 1.15F));
            } else {
                poses.rotate(Axis.ZP.rotationDegrees(6 * swell * Mth.sin(state.age * 2.6F)));
                poses.scale(1 + 0.4F * swell, 1 + 0.4F * swell, 1 + 0.4F * swell);
            }
        } else if (state.sinceOpen > 0) {
            float jolt = Math.max(0, 1 - state.sinceOpen / LID_TICKS);
            poses.scale(1 + 0.18F * jolt, 1 - 0.22F * jolt, 1 + 0.18F * jolt);
        } else {
            float landed = state.age - DROP_TICKS;
            float squash = Math.max(0, 1 - landed / 4) * 0.25F;
            float nerves = Math.min(1, landed / 14);
            poses.rotate(Axis.ZP.rotationDegrees(7 * nerves * nerves * Mth.sin(state.age * 2.2F)));
            poses.scale(1 + squash, 1 - squash, 1 + squash);
        }
    }

    private static int colourOf(State state, float turn) {
        return state.tier == LootTier.JACKPOT ? Mth.hsvToRgb(Mth.frac(state.age * 0.02F + turn), 0.55F, 1) & LIGHT : state.tier.colour();
    }

    private static void light(Mesh mesh, State state) {
        float grow = Mth.clamp(state.sinceOpen / LID_TICKS, 0, 1);
        double flicker = 0.9 + 0.1 * Math.sin(state.age * 0.9);
        double top = CONE_HEIGHT * grow;
        int glow = Mesh.tint(Mesh.mix(colourOf(state, 0), LIGHT, 0.35F), 0.75 * grow);
        mesh.glow(new Vec3(-MOUTH, 0.01, -MOUTH), glow, new Vec3(-MOUTH, 0.01, MOUTH), glow, new Vec3(MOUTH, 0.01, MOUTH), glow,
                new Vec3(MOUTH, 0.01, -MOUTH), glow);
        for (int side = 0; side < 4; side++) {
            double turn = Math.PI / 2 * side;
            wall(mesh, corner(turn, MOUTH), corner(turn + Math.PI / 2, MOUTH), SPREAD / MOUTH, top,
                    colourOf(state, side / 4F), 0.34 * grow * flicker);
        }
        int rays = RAYS + state.tier.ordinal() * 2;
        for (int ray = 0; ray < rays; ray++) {
            double turn = 2 * Math.PI * ray / rays + state.age * 0.035;
            wall(mesh, corner(turn, 0.16), corner(turn + 0.35, 0.16), 5.5, top * (0.75 + 0.35 * (ray % 2)),
                    Mesh.mix(colourOf(state, (float) ray / rays), LIGHT, 0.3F), 0.3 * grow);
        }
    }

    private static Vec3 corner(double turn, double reach) {
        return new Vec3(Math.cos(turn + Math.PI / 4) * reach * Mth.SQRT_OF_TWO, 0.02, Math.sin(turn + Math.PI / 4) * reach * Mth.SQRT_OF_TWO);
    }

    private static void wall(Mesh mesh, Vec3 one, Vec3 other, double widening, double top, int colour, double alpha) {
        int strong = Mesh.tint(colour, alpha * SOFT);
        int none = Mesh.tint(colour, 0);
        mesh.glow(one, strong, other, strong, other.multiply(widening, 0, widening).add(0, top, 0), none,
                one.multiply(widening, 0, widening).add(0, top, 0), none);
    }

    private static void prize(ItemStackRenderState item, State state, PoseStack poses, SubmitNodeCollector collector, double height,
            double towardsCrawler, float size) {
        if (size <= 0) {
            return;
        }
        poses.pushPose();
        poses.rotate(Axis.YP.rotationDegrees(180 - state.yaw));
        poses.translate(0, height, -towardsCrawler);
        poses.rotate(Axis.YP.rotationDegrees(180 + SWAY * Mth.sin(state.age * 0.16F)));
        poses.scale(PRIZE_SIZE * size, PRIZE_SIZE * size, PRIZE_SIZE * size);
        item.submit(poses, collector, LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, state.outlineColor);
        poses.popPose();
    }
}
