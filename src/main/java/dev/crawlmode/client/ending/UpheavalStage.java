package dev.crawlmode.client.ending;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.crawlmode.engine.ending.Breaking;
import dev.crawlmode.engine.ending.Quake;
import dev.crawlmode.engine.ending.Shards;
import dev.crawlmode.engine.ending.Show;
import it.unimi.dsi.fastutil.longs.LongLinkedOpenHashSet;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.OptionalInt;
import java.util.Set;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

final class UpheavalStage implements Stage {
    private static final int NEAR_SIZE = 6;
    private static final int FAR_SIZE = 9;
    private static final double SIGHT = 46;
    private static final int THICK = 5;
    private static final int PIT = 11;
    private static final int ABYSS = 24;
    private static final double ABYSS_REACH = 7;
    private static final int FAR_PIT = 7;
    private static final double CRACKS_RUN = 0.3;
    private static final double SEAMS_BEGIN = 0.1;
    private static final double SEAMS_END = 0.5;
    private static final double SOLID_FOOTING = 2.4;
    private static final int PER_TICK = 2;
    private static final int PER_TICK_FALLING = 9;
    private static final int SEAMS_PER_TICK = 14;
    private static final double BARE_GROUND = 0.3;
    private static final int LASTS = 110;

    private final ClientLevel level;
    private final LocalPlayer crawler;
    private final RandomSource random = RandomSource.create();
    private final Excavation excavation;
    private final Pieces pieces;
    private final Ground ground;
    private final Dust dust;
    private final EndingSounds sounds;
    private final Shards near;
    private final Shards far;
    private final Set<Shards.Site> broken = new HashSet<>();
    private final Set<Shards.Site> farBroken = new HashSet<>();
    private final Set<Shards.Column> seams = new HashSet<>();
    private final Cracks cracks;

    UpheavalStage(ClientLevel level, LocalPlayer crawler, EndingSounds sounds) {
        this.level = level;
        this.crawler = crawler;
        this.sounds = sounds;
        this.excavation = new Excavation(level);
        this.pieces = new Pieces(level, excavation);
        this.ground = new Ground(level, crawler.blockPosition());
        this.dust = new Dust(level, random);
        this.near = new Shards(random.nextLong(), NEAR_SIZE);
        this.far = new Shards(random.nextLong(), FAR_SIZE);
        this.cracks = new Cracks(level);
    }

    @Override
    public void tick(Show show) {
        double progress = show.progress();
        boolean falling = progress >= Breaking.fallBegins(show.lasts());
        spreadCracks(progress);
        openSeams(progress);
        breakNear(show, falling);
        if (!falling) {
            breakFar(progress);
        }
        if (Quake.jolts(show)) {
            shakeLoose();
        }
        excavation.tick();
        pieces.tick();
    }

    private void spreadCracks(double progress) {
        double front = 1.5 + Breaking.NEAR * Math.min(1, progress / CRACKS_RUN);
        for (int i = 0; i < 40; i++) {
            double turn = random.nextDouble() * Math.TAU;
            double reach = front * Math.sqrt(random.nextDouble());
            int x = (int) Math.floor(crawler.getX() + reach * Math.cos(turn));
            int z = (int) Math.floor(crawler.getZ() + reach * Math.sin(turn));
            if (near.isEdge(x, z) || random.nextInt(9) == 0) {
                ground.at(new Shards.Column(x, z)).ifPresent(y -> cracks.deepen(new BlockPos(x, y, z), near.isEdge(x, z) ? 9 : 4));
            }
        }
    }

    private void openSeams(double progress) {
        double share = Math.clamp((progress - SEAMS_BEGIN) / (SEAMS_END - SEAMS_BEGIN), 0, 1);
        if (share <= 0) {
            return;
        }
        double front = SOLID_FOOTING + (Breaking.NEAR - SOLID_FOOTING) * share;
        int opened = 0;
        for (int i = 0; i < 260 && opened < SEAMS_PER_TICK; i++) {
            double turn = random.nextDouble() * Math.TAU;
            double reach = front * Math.sqrt(random.nextDouble());
            Shards.Column column = new Shards.Column((int) Math.floor(crawler.getX() + reach * Math.cos(turn)), (int) Math.floor(crawler.getZ() + reach * Math.sin(turn)));
            if (distance(column.x() + 0.5, column.z() + 0.5) < SOLID_FOOTING || !near.isEdge(column.x(), column.z()) || !seams.add(column)) {
                continue;
            }
            OptionalInt y = ground.at(column);
            if (y.isPresent()) {
                openSeam(new BlockPos(column.x(), y.getAsInt(), column.z()));
                opened++;
            }
        }
    }

    private void openSeam(BlockPos at) {
        BlockState state = level.getBlockState(at);
        if (excavation.isGone(at) || !level.getBlockState(at.above(2)).isAir()) {
            return;
        }
        if (random.nextInt(4) == 0) {
            pieces.fling(state, Vec3.atCenterOf(at.above()), random, 0.7, 0.16, 50);
        }
        excavation.dig(at.above(), 0);
        dig(at.getX(), at.getY(), at.getZ(), PIT);
        dust.burst(state, at.getX() + 0.5, at.getY() + 1, at.getZ() + 0.5, 5, 1);
        if (random.nextInt(5) == 0) {
            dust.cloud(at.getX() + 0.5, at.getY() + 0.8, at.getZ() + 0.5, 4, 0.6);
            sounds.crack(at, random);
        }
    }

    private void dig(int x, int top, int z, int depth) {
        for (int below = 0; below < depth; below++) {
            excavation.dig(new BlockPos(x, top - below, z), below < 2 ? 1 : 2);
        }
    }

    private void breakNear(Show show, boolean falling) {
        List<Shards.Site> due = near.sitesNear(crawler.getX(), crawler.getZ(), Breaking.NEAR).stream()
                .filter(site -> !broken.contains(site) && Breaking.near(near, site, crawler.getX(), crawler.getZ(), show.lasts()).at() <= show.progress())
                .sorted(Comparator.comparingDouble(site -> site.distanceTo(crawler.getX(), crawler.getZ())))
                .limit(falling ? PER_TICK_FALLING : PER_TICK).toList();
        for (Shards.Site site : due) {
            broken.add(site);
            double distance = site.distanceTo(crawler.getX(), crawler.getZ());
            Breaking breaking = Breaking.near(near, site, crawler.getX(), crawler.getZ(), show.lasts());
            release(near.columnsOf(site), site, breaking, distance < ABYSS_REACH ? ABYSS : PIT);
        }
    }

    private void breakFar(double progress) {
        far.sitesNear(crawler.getX(), crawler.getZ(), SIGHT).stream()
                .filter(site -> site.distanceTo(crawler.getX(), crawler.getZ()) > Breaking.NEAR + FAR_SIZE && !farBroken.contains(site)
                        && Breaking.far(far, site).at() <= progress)
                .findFirst().ifPresent(site -> {
                    farBroken.add(site);
                    List<Shards.Column> columns = far.columnsOf(site);
                    if (pieces.hasRoom() && (far.chance(site, 8) < BARE_GROUND || ground.carriesSomething(columns))) {
                        release(columns, site, Breaking.far(far, site), FAR_PIT);
                    }
                });
    }

    private void release(List<Shards.Column> columns, Shards.Site site, Breaking breaking, int depth) {
        OptionalInt middle = ground.at(new Shards.Column((int) Math.floor(site.x()), (int) Math.floor(site.z())));
        LongLinkedOpenHashSet blocks = ground.piece(columns, THICK, excavation);
        if (middle.isEmpty() || blocks.isEmpty()) {
            return;
        }
        pieces.release(blocks, new Vec3(site.x(), middle.getAsInt(), site.z()), middle.getAsInt(),
                BlockPos.containing(site.x(), middle.getAsInt() + 1, site.z()), new Flight.Breaking(breaking.motion(), LASTS), () -> {});
        blocks.forEach(block -> excavation.dig(BlockPos.of(block), BlockPos.getY(block) > middle.getAsInt() ? 0 : 1));
        for (Shards.Column column : columns) {
            ground.at(column).ifPresent(y -> dig(column.x(), y, column.z(), depth));
        }
        BlockPos at = BlockPos.containing(site.x(), middle.getAsInt(), site.z());
        dust.cloud(site.x(), middle.getAsInt() + 1, site.z(), 10, NEAR_SIZE / 2.0);
        dust.burst(level.getBlockState(at), site.x(), middle.getAsInt() + 1, site.z(), 14, NEAR_SIZE);
        sounds.breaking(at, random);
    }

    private void shakeLoose() {
        for (int i = 0; i < 14; i++) {
            Shards.Column column = new Shards.Column(crawler.getBlockX() + random.nextInt(25) - 12, crawler.getBlockZ() + random.nextInt(25) - 12);
            ground.at(column).ifPresent(y -> dust.cloud(column.x() + 0.5, y + 1, column.z() + 0.5, 5, 1));
        }
    }

    private double distance(double x, double z) {
        return Math.hypot(crawler.getX() - x, crawler.getZ() - z);
    }

    @Override
    public void submit(PoseStack poses, SubmitNodeCollector collector, CameraRenderState camera, float partialTick) {
        pieces.submit(poses, collector, camera.pos, camera.cullFrustum, partialTick);
    }

    @Override
    public boolean isGone(double x, double z) {
        return false;
    }

    @Override
    public double calmness() {
        return 0;
    }

    @Override
    public void close() {
        pieces.clear();
        cracks.clear();
        excavation.restore(block -> true);
    }
}
