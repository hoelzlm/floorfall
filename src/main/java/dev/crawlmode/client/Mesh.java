package dev.crawlmode.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.phys.Vec3;

record Mesh(PoseStack.Pose pose, VertexConsumer buffer) {
    record Corner(Vec3 at, float u, float v) {}

    static int tint(int colour, double alpha) {
        return ARGB.color((int) Math.round(255 * Math.clamp(alpha, 0, 1)), colour);
    }

    static int mix(int colour, int other, float share) {
        return ARGB.linearLerp(share, ARGB.opaque(colour), ARGB.opaque(other));
    }

    void textured(int colour, Corner... corners) {
        lit(colour, LightCoordsUtil.FULL_BRIGHT, corners);
    }

    void lit(int colour, int light, Corner... corners) {
        for (Corner corner : corners) {
            buffer.addVertex(pose, (float) corner.at.x, (float) corner.at.y, (float) corner.at.z)
                    .setColor(colour)
                    .setUv(corner.u, corner.v)
                    .setOverlay(OverlayTexture.NO_OVERLAY)
                    .setLight(light)
                    .setNormal(pose, 0, 1, 0);
        }
    }

    void upright(int colour, double halfWidth, double bottom, double top, float u0, float v0, float u1, float v1) {
        textured(colour, new Corner(new Vec3(-halfWidth, bottom, 0), u0, v1), new Corner(new Vec3(halfWidth, bottom, 0), u1, v1),
                new Corner(new Vec3(halfWidth, top, 0), u1, v0), new Corner(new Vec3(-halfWidth, top, 0), u0, v0));
    }

    void flat(int colour, double half) {
        textured(colour, new Corner(new Vec3(-half, 0, -half), 0, 0), new Corner(new Vec3(-half, 0, half), 0, 1),
                new Corner(new Vec3(half, 0, half), 1, 1), new Corner(new Vec3(half, 0, -half), 1, 0));
    }

    void glow(Vec3 a, int colourA, Vec3 b, int colourB, Vec3 c, int colourC, Vec3 d, int colourD) {
        glowing(a, colourA);
        glowing(b, colourB);
        glowing(c, colourC);
        glowing(d, colourD);
        glowing(d, colourD);
        glowing(c, colourC);
        glowing(b, colourB);
        glowing(a, colourA);
    }

    private void glowing(Vec3 at, int colour) {
        buffer.addVertex(pose, (float) at.x, (float) at.y, (float) at.z).setColor(colour);
    }
}
