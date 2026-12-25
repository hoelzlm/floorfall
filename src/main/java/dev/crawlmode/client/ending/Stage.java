package dev.crawlmode.client.ending;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.crawlmode.engine.ending.Show;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.CameraRenderState;

interface Stage {
    void tick(Show show);

    void submit(PoseStack poses, SubmitNodeCollector collector, CameraRenderState camera, float partialTick);

    double calmness();

    boolean isGone(double x, double z);

    void close();
}
