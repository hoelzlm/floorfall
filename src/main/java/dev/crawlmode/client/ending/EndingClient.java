package dev.crawlmode.client.ending;

import dev.crawlmode.CrawlMode;
import dev.crawlmode.client.EndingSettings;
import dev.crawlmode.engine.ending.Breaking;
import dev.crawlmode.engine.ending.Curtain;
import dev.crawlmode.engine.ending.Quake;
import dev.crawlmode.engine.ending.RuinPlan;
import dev.crawlmode.engine.ending.Scene;
import dev.crawlmode.engine.ending.ShardMotion;
import dev.crawlmode.engine.ending.Show;
import dev.crawlmode.network.EndingPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Marker;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ExtractLevelRenderStateEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;

@EventBusSubscriber(modid = CrawlMode.MOD_ID, value = Dist.CLIENT)
public final class EndingClient {
    private static final double MOST_YAW = 1.5;
    private static final double MOST_PITCH = 1.9;
    private static final double MOST_ROLL = 2.6;
    private static final double AFTERSHOCK_FADES = 0.94;
    private static final int GOES_BLACK = 11;
    private static final int LIFTS = 24;
    private static final int WAITS_FOR_THE_DUNGEON = 100;
    private static final int ALMOST_OVER = 8;
    private static final double CALM_SHARE = 0.65;

    private static final EndingSounds SOUNDS = new EndingSounds();
    private static Show show = Show.QUIET;
    private static ClientLevel level;
    private static LocalPlayer crawler;
    private static RuinPlan plan = RuinPlan.NONE;
    private static Stage stage;
    private static Marker falling;
    private static Vec3 fellFrom = Vec3.ZERO;
    private static int fallenFor;
    private static int waited;
    private static double shake;
    private static double shakeBefore;
    private static double black;
    private static double blackBefore;
    private static int ticks;

    private EndingClient() {}

    @SubscribeEvent
    static void onClientPayloads(RegisterClientPayloadHandlersEvent event) {
        event.register(EndingPayload.TYPE, (payload, context) -> context.enqueueWork(() -> told(payload)));
    }

    private static void told(EndingPayload payload) {
        Minecraft minecraft = Minecraft.getInstance();
        Show next = payload.show();
        if (minecraft.level == null || minecraft.player == null || next.scene() == Scene.QUIET && isAlmostOver()) {
            return;
        }
        plan = new RuinPlan(payload.rooms());
        if (stage == null || !Curtain.goesOn(show, next, level == minecraft.level, crawler == minecraft.player)) {
            raise(next, minecraft);
        }
        show = next;
        if (next.scene() == Scene.FALL) {
            letFall(minecraft.player);
        }
    }

    private static void raise(Show next, Minecraft minecraft) {
        end();
        level = minecraft.level;
        crawler = minecraft.player;
        stage = switch (next.scene()) {
            case UPHEAVAL -> new UpheavalStage(level, crawler, SOUNDS);
            case CRUMBLING, FALL -> new CrumblingStage(level, crawler, plan, SOUNDS);
            case QUIET, FAR_RUMBLE -> null;
        };
        show = next;
    }

    private static boolean isAlmostOver() {
        return show.scene() == Scene.UPHEAVAL && show.ticksLeft() <= ALMOST_OVER;
    }

    @SubscribeEvent
    static void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.isPaused()) {
            return;
        }
        ticks++;
        shakeBefore = shake;
        blackBefore = black;
        if (minecraft.level == null) {
            SOUNDS.rumble(0);
            return;
        }
        if (level != null) {
            changeTheScene(minecraft);
        }
        if (minecraft.gui.screen() instanceof LevelLoadingScreen) {
            return;
        }
        if (show.scene() == Scene.QUIET) {
            shake *= AFTERSHOCK_FADES;
            black = Math.max(0, black - 1.0 / LIFTS);
            SOUNDS.rumble(shake < 0.05 ? 0 : 0.6 * shake);
            return;
        }
        play(minecraft.player);
    }

    private static void changeTheScene(Minecraft minecraft) {
        boolean sameLevel = level == minecraft.level;
        switch (Curtain.act(show, sameLevel, crawler == minecraft.player)) {
            case GOES_ON -> { }
            case STARTS_OVER -> raise(show, minecraft);
            case COMES_DOWN -> {
                boolean arrives = !sameLevel && isAlmostOver();
                if (!sameLevel) {
                    stage = null;
                }
                end();
                if (arrives) {
                    shake = 0.8;
                    SOUNDS.landing();
                }
            }
        }
    }

    private static void play(LocalPlayer player) {
        show = show.later(1);
        shake = Quake.shake(show) * (1 - CALM_SHARE * (stage == null ? 0 : stage.calmness()));
        SOUNDS.rumble(Quake.rumble(show));
        if (Quake.jolts(show)) {
            SOUNDS.jolt(shake);
        }
        if (stage != null) {
            stage.tick(show);
        }
        if (show.scene() == Scene.UPHEAVAL && falling == null && show.progress() >= Breaking.fallBegins(show.lasts())) {
            letFall(player);
        }
        if (falling != null) {
            fallOn(player);
        }
        if (show.scene() == Scene.UPHEAVAL || show.scene() == Scene.FALL) {
            black = Math.max(black, 1 - (double) show.ticksLeft() / GOES_BLACK);
        }
        if (show.ticksLeft() == 0) {
            waited++;
            if (waited > WAITS_FOR_THE_DUNGEON) {
                end();
            }
        }
    }

    private static void letFall(LocalPlayer player) {
        if (falling != null) {
            return;
        }
        fellFrom = player.getEyePosition();
        fallenFor = 0;
        falling = new Marker(EntityTypes.MARKER, player.level());
        falling.setPos(fellFrom.subtract(0, player.getEyeHeight(), 0));
        falling.setOldPosAndRot();
        Minecraft.getInstance().setCameraEntity(falling);
        SOUNDS.fall();
    }

    private static void fallOn(LocalPlayer player) {
        fallenFor++;
        falling.setOldPosAndRot();
        double sinkingEye = player.getEyeHeight() * Math.pow(0.5, fallenFor);
        falling.setPos(fellFrom.x, fellFrom.y - sinkingEye - ShardMotion.fallen(Math.max(0, fallenFor - 6)), fellFrom.z);
    }

    private static void standUp() {
        Minecraft minecraft = Minecraft.getInstance();
        if (falling != null && minecraft.getCameraEntity() == falling) {
            minecraft.setCameraEntity(minecraft.player);
        }
        falling = null;
    }

    private static void end() {
        if (stage != null) {
            stage.close();
        }
        standUp();
        stage = null;
        level = null;
        crawler = null;
        show = Show.QUIET;
        waited = 0;
    }

    @SubscribeEvent
    static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        stage = null;
        end();
        shake = 0;
        black = 0;
    }

    @SubscribeEvent
    static void onCameraTurned(ViewportEvent.ComputeCameraAngles event) {
        LocalPlayer player = Minecraft.getInstance().player;
        float partialTick = event.getPartialTick();
        if (falling != null && player != null) {
            event.setYaw(player.getViewYRot(partialTick));
            event.setPitch(player.getViewXRot(partialTick));
        }
        double strength = (shakeBefore + (shake - shakeBefore) * partialTick) * EndingSettings.shake()
                * Minecraft.getInstance().options.screenEffectScale().get();
        if (strength > 0) {
            double time = ticks + partialTick;
            event.setYaw((float) (event.getYaw() + MOST_YAW * strength * tremble(time, 0)));
            event.setPitch((float) (event.getPitch() + MOST_PITCH * strength * tremble(time, 40)));
            event.setRoll((float) (event.getRoll() + MOST_ROLL * strength * tremble(time * 0.7, 80)));
        }
    }

    private static double tremble(double time, double apart) {
        return 0.5 * Math.sin(time * 1.31 + apart) + 0.3 * Math.sin(time * 2.17 + apart * 1.7) + 0.2 * Math.sin(time * 3.43 + apart * 2.9);
    }

    @SubscribeEvent
    static void onPlayerDrawn(RenderPlayerEvent.Pre<?> event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (falling != null && player != null && event.getRenderState().id == player.getId()) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    static void onSubmit(SubmitCustomGeometryEvent event) {
        if (stage != null && Minecraft.getInstance().level == level) {
            stage.submit(event.getPoseStack(), event.getSubmitNodeCollector(), event.getLevelRenderState().cameraRenderState,
                    event.getLevelRenderState().worldPartialTicks);
        }
    }

    @SubscribeEvent
    static void onExtract(ExtractLevelRenderStateEvent event) {
        if (show.scene() != Scene.QUIET) {
            EndingLight.darken(event.getRenderState(), show, stage == null ? 0 : stage.calmness());
        }
    }

    @SubscribeEvent
    static void onFogColour(ViewportEvent.ComputeFogColor event) {
        if (show.scene() != Scene.QUIET) {
            EndingLight.darken(event, show);
        }
    }

    @SubscribeEvent
    static void onRegisterGuiLayers(RegisterGuiLayersEvent event) {
        event.registerAbove(VanillaGuiLayers.CAMERA_OVERLAYS, Identifier.fromNamespaceAndPath(CrawlMode.MOD_ID, "ending"), (graphics, delta) -> {
            double strength = blackBefore + (black - blackBefore) * delta.getGameTimeDeltaPartialTick(false);
            if (strength > 0) {
                graphics.fill(0, 0, graphics.guiWidth(), graphics.guiHeight(), ARGB.color((int) Math.round(255 * Math.min(1, strength)), 0));
            }
        });
    }

    @SubscribeEvent
    static void onScreenDrawn(ScreenEvent.Render.Post event) {
        if (event.getScreen() instanceof LevelLoadingScreen && black > 0) {
            event.getGuiGraphics().fill(0, 0, event.getScreen().width, event.getScreen().height, 0xFF000000);
        }
    }
}
