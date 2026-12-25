package dev.crawlmode.client.ending;

import dev.crawlmode.engine.ending.Quake;
import dev.crawlmode.engine.ending.Scene;
import dev.crawlmode.engine.ending.Show;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.state.LightmapRenderState;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import net.minecraft.util.ARGB;
import net.neoforged.neoforge.client.event.ViewportEvent;
import org.joml.Vector3f;
import org.joml.Vector4f;

final class EndingLight {
    private static final Vector3f DOOM = new Vector3f(0.13F, 0.035F, 0.03F);
    private static final Vector3f EMBER = new Vector3f(1, 0.55F, 0.42F);
    private static final Vector3f FLASH = new Vector3f(1, 0.72F, 0.62F);
    private static final float SKY_GOES_FIRST = 3.5F;
    private static final int CLOUDS = 0xFF2A1512;

    private EndingLight() {}

    static void darken(LevelRenderState state, Show show, double calm) {
        float dark = (float) Quake.dark(show);
        float gone = skyGone(show, dark);
        state.skyRenderState.skyColor = new Vector3f(state.skyRenderState.skyColor).lerp(DOOM, gone);
        state.skyRenderState.skyColor = new Vector3f(state.skyRenderState.skyColor).lerp(FLASH, (float) (isSteady() ? 0 : 0.5 * Quake.flash(show)));
        state.skyRenderState.rainBrightness *= 1 - dark;
        state.skyRenderState.sunriseAndSunsetColor = new Vector4f(state.skyRenderState.sunriseAndSunsetColor).mul(1, 1, 1, 1 - dark);
        int cloudsLeft = show.scene() == Scene.UPHEAVAL ? ARGB.alpha(state.cloudColor) : (int) (ARGB.alpha(state.cloudColor) * (1 - gone));
        state.cloudColor = ARGB.linearLerp(gone, state.cloudColor, ARGB.color(cloudsLeft, CLOUDS));
        LightmapRenderState lamps = Minecraft.getInstance().gameRenderer.gameRenderState().lightmapRenderState;
        if (lamps.needsUpdate) {
            lamps.skyFactor *= (float) Quake.skyLight(show, isSteady());
            lamps.skyLightColor = new Vector3f(lamps.skyLightColor).lerp(EMBER, dark);
            lamps.blockFactor *= (float) Quake.lampLight(show, calm, isSteady());
        }
    }

    static void darken(ViewportEvent.ComputeFogColor fog, Show show) {
        float dark = (float) Quake.dark(show);
        Vector3f colour = new Vector3f(fog.getRed(), fog.getGreen(), fog.getBlue()).lerp(DOOM, skyGone(show, dark));
        fog.setRed(colour.x);
        fog.setGreen(colour.y);
        fog.setBlue(colour.z);
    }

    private static float skyGone(Show show, float dark) {
        return show.scene() == Scene.UPHEAVAL ? dark : Math.min(1, SKY_GOES_FIRST * dark);
    }

    private static boolean isSteady() {
        return Minecraft.getInstance().options.hideLightningFlash().get();
    }
}
