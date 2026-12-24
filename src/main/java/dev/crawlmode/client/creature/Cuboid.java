package dev.crawlmode.client.creature;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import org.joml.Vector3f;

record Cuboid(float half, float height, int repeats) {
    private static final float[][] CORNERS = {{-1, -1}, {1, -1}, {1, 1}, {-1, 1}};

    void draw(PoseStack.Pose pose, VertexConsumer buffer, int light) {
        for (Direction side : Direction.values()) {
            Vector3f out = side.step();
            Vector3f right = side.getAxis() == Direction.Axis.Y ? new Vector3f(1, 0, 0) : new Vector3f(out.z, 0, -out.x);
            Vector3f up = new Vector3f(out).cross(right);
            for (float[] corner : CORNERS) {
                Vector3f at = new Vector3f(out).add(new Vector3f(right).mul(corner[0])).add(new Vector3f(up).mul(corner[1]));
                buffer.addVertex(pose, at.x * half, (at.y + 1) * height / 2, at.z * half).setColor(-1)
                        .setUv((corner[0] + 1) / 2 * repeats, (1 - corner[1]) / 2 * repeats).setOverlay(OverlayTexture.NO_OVERLAY)
                        .setLight(light).setNormal(pose, out.x, out.y, out.z);
            }
        }
    }
}
