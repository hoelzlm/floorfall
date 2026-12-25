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
    private static final float SKY_LEFT = 0.38F;
    private static final float LAMPS_LEFT = 0.5F;
    private static final float SKY_GOES_FIRST = 3.5F;
    private static final int CLOUDS = 0xFF2A1512;

    private EndingLight() {}

    static void darken(LevelRenderState state, Show show, double calm) {
        float dark = (float) Quake.dark(show);
        float gone = skyGone(show, dark);
        state.skyRenderState.skyColor = new Vector3f(state.skyRenderState.skyColor).lerp(DOOM, gone);
        state.skyRenderState.skyColor = new Vector3f(state.skyRenderState.skyColor).lerp(FLASH, (float) (0.5 * flash(show)));
        state.skyRenderState.rainBrightness *= 1 - dark;
        state.skyRenderState.sunriseAndSunsetColor = new Vector4f(state.skyRenderState.sunriseAndSunsetColor).mul(1, 1, 1, 1 - dark);
        int cloudsLeft = show.scene() == Scene.UPHEAVAL ? ARGB.alpha(state.cloudColor) : (int) (ARGB.alpha(state.cloudColor) * (1 - gone));
        state.cloudColor = ARGB.linearLerp(gone, state.cloudColor, ARGB.color(cloudsLeft, CLOUDS));
        LightmapRenderState lamps = Minecraft.getInstance().gameRenderer.gameRenderState().lightmapRenderState;
        if (lamps.needsUpdate) {
            lamps.skyFactor = lamps.skyFactor * (1 - dark * (1 - SKY_LEFT)) + (float) flash(show);
            lamps.skyLightColor = new Vector3f(lamps.skyLightColor).lerp(EMBER, dark);
            if (show.scene() != Scene.UPHEAVAL) {
                lamps.blockFactor *= (float) (1 - (1 - calm) * dark * (1 - LAMPS_LEFT) * flicker(show));
            }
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

    private static double flash(Show show) {
        return Minecraft.getInstance().options.hideLightningFlash().get() ? 0 : Quake.flash(show);
    }

    private static double flicker(Show show) {
        if (Minecraft.getInstance().options.hideLightningFlash().get()) {
            return 0.5;
        }
        double wave = Math.sin(show.ticksLeft() * 0.9) + Math.sin(show.ticksLeft() * 0.37 + 1) + Math.sin(show.ticksLeft() * 1.7 + 2);
        return wave > 1.1 ? 1.3 : wave > 0.2 ? 0.5 : 0.1;
    }
}
