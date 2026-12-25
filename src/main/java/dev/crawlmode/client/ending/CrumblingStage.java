package dev.crawlmode.client.ending;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.crawlmode.engine.Clock;
import dev.crawlmode.engine.ending.Quake;
import dev.crawlmode.engine.ending.RuinPlan;
import dev.crawlmode.engine.ending.Scene;
import dev.crawlmode.engine.ending.ShardMotion;
import dev.crawlmode.engine.ending.Shards;
import dev.crawlmode.engine.ending.Show;
import dev.crawlmode.engine.floorgen.CellPos;
import dev.crawlmode.engine.floorgen.FloorLayout;
import dev.crawlmode.engine.floorgen.FloorTemplate;
import it.unimi.dsi.fastutil.longs.LongLinkedOpenHashSet;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

final class CrumblingStage implements Stage {
    private static final int FLOOR = FloorLayout.FLOOR_Y;
    private static final int LOWEST = FLOOR - 12;
    private static final int HIGHEST = FLOOR + 26;
    private static final int THICKEST = 6;
    private static final int LOW_THINGS = 3;
    private static final double REACH = 22;
    private static final double ELBOW_ROOM = 2.2;
    private static final double FOOTING = 3;
    private static final double FALL_REACH = 15;
    private static final int SITE = 5;
    private static final int FEWEST_COLUMNS = 4;
    private static final int QUARTER = FloorTemplate.SIZE / 2;
    private static final int FARTHEST_ROOM = 7;
    private static final double IN_SIGHT = 3;
    private static final double DROPS_AT = 9;
    private static final double COMES_BACK_AT = 3;
    private static final int ABYSS = FLOOR - 34;
    private static final int RIM = 150;
    private static final int BLACK = 0xFF020103;
    private static final int EMBERS = 0xFF1A0705;
    private static final int LASTS = 110;

    private record Quarter(int x, int z, double tiltX, double tiltZ) {}

    private final ClientLevel level;
    private final LocalPlayer crawler;
    private final RuinPlan plan;
    private final EndingSounds sounds;
    private final RandomSource random = RandomSource.create();
    private final Excavation excavation;
    private final Pieces pieces;
    private final Dust dust;
    private final Cracks cracks;
    private final Shards shards;
    private final Set<Shards.Site> broken = new HashSet<>();
    private final Set<Shards.Site> fallen = new HashSet<>();
    private final Set<CellPos> dropped = new HashSet<>();
    private final Set<CellPos> kept = new HashSet<>();
    private final Deque<Quarter> dropping = new ArrayDeque<>();
    private double due;
    private double roomsDue;
    private double calm;
    private boolean nothingHolds;

    CrumblingStage(ClientLevel level, LocalPlayer crawler, RuinPlan plan, EndingSounds sounds) {
        this.level = level;
        this.crawler = crawler;
        this.plan = plan;
        this.sounds = sounds;
        this.excavation = new Excavation(level);
        this.pieces = new Pieces(level, excavation);
        this.dust = new Dust(level, random);
        this.cracks = new Cracks(level);
        this.shards = new Shards(random.nextLong(), SITE);
    }

    @Override
    public void tick(Show show) {
        calm += ((plan.isCalm(crawler.getX(), crawler.getZ()) ? 1 : 0) - calm) * 0.1;
        if (show.scene() == Scene.FALL) {
            giveWay();
        } else {
            crumble(show);
        }
        excavation.tick();
        pieces.tick();
    }

    private void crumble(Show show) {
        due += Quake.piecesPerSecond(show) / Clock.TICKS_PER_SECOND + (Quake.jolts(show) ? 2 + 3 * show.progress() : 0);
        for (; due >= 1; due--) {
            if (pieces.hasRoom()) {
                breakSomething(show);
            }
        }
        roomsDue += Quake.roomsPerSecond(show) / Clock.TICKS_PER_SECOND;
        if (roomsDue >= 1) {
            roomsDue--;
            dropARoom();
        }
        if (!dropping.isEmpty()) {
            drop(dropping.poll());
        }
        returnWhatIsNeeded();
        for (int i = 0; i < 3 + 16 * show.progress(); i++) {
            somewhere(REACH).flatMap(this::ceilingOver).ifPresent(at -> dust.trickle(at.below(), level.getBlockState(at)));
        }
        for (int i = 0; i < 1 + 9 * show.progress(); i++) {
            crackSomething();
        }
    }

    private Optional<Shards.Column> somewhere(double reach) {
        double ahead = Math.toRadians(crawler.getYRot() + 90);
        double turn = random.nextInt(3) == 0 ? random.nextDouble() * Math.TAU : ahead + 1.4 * (random.nextDouble() - 0.5);
        double far = ELBOW_ROOM + (reach - ELBOW_ROOM) * Math.sqrt(random.nextDouble());
        double x = crawler.getX() + far * Math.cos(turn);
        double z = crawler.getZ() + far * Math.sin(turn);
        return plan.isCalm(x, z) ? Optional.empty() : Optional.of(new Shards.Column(Mth.floor(x), Mth.floor(z)));
    }

    private Optional<Shards.Column> somewhereOutOfSight(double reach) {
        return somewhere(reach).filter(at -> !plan.hidesAStairwell(crawler.getX(), crawler.getZ(), at.x() + 0.5, at.z() + 0.5));
    }

    private void breakSomething(Show show) {
        double chance = random.nextDouble();
        boolean done = chance < 0.25 && tipAWall() || chance < 0.55 && show.progress() > 0.2 && somewhere(REACH).filter(this::openTheFloor).isPresent();
        for (int tries = 0; tries < 6 && !done; tries++) {
            done = somewhereOutOfSight(REACH * 0.8).flatMap(this::ceilingOver).filter(at -> breakTheCeiling(at, show.progress())).isPresent();
        }
        if (!done) {
            somewhere(REACH).ifPresent(this::openTheFloor);
        }
    }

    private Optional<BlockPos> ceilingOver(Shards.Column column) {
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos(column.x(), Math.max(FLOOR + 1, crawler.getBlockY()) + 1, column.z());
        if (!level.getBlockState(at).isAir()) {
            return Optional.empty();
        }
        while (at.getY() < HIGHEST && level.getBlockState(at).isAir()) {
            at.setY(at.getY() + 1);
        }
        return at.getY() >= HIGHEST || at.getY() < FLOOR + 4 || !canBreak(at) ? Optional.empty() : Optional.of(at.immutable());
    }

    private boolean canBreak(BlockPos at) {
        BlockState state = level.getBlockState(at);
        return !state.isAir() && state.getFluidState().isEmpty() && level.getBlockEntity(at) == null && !excavation.isGone(at)
                && (nothingHolds || !plan.isCalm(at.getX(), at.getZ()));
    }

    private boolean breakTheCeiling(BlockPos middle, double progress) {
        double wide = 0.9 + 1.1 * random.nextDouble() + 0.8 * progress;
        LongLinkedOpenHashSet blocks = new LongLinkedOpenHashSet();
        int reach = Mth.ceil(wide);
        for (BlockPos at : BlockPos.betweenClosed(middle.offset(-reach, 0, -reach), middle.offset(reach, 2, reach))) {
            double across = Math.hypot(at.getX() - middle.getX(), at.getZ() - middle.getZ());
            if (across <= wide - 0.4 * random.nextDouble() - 0.5 * (at.getY() - middle.getY()) && canBreak(at)) {
                blocks.add(at.asLong());
            }
        }
        if (blocks.isEmpty()) {
            return false;
        }
        List<BlockState> stones = statesOf(blocks);
        double height = middle.getY() - FLOOR - 1;
        Vec3 pivot = Vec3.atCenterOf(middle);
        pieces.release(blocks, pivot, LOWEST, middle.below(), new Flight.Dropping(height, 9 + random.nextInt(8), random.nextDouble() - 0.5, random.nextDouble() - 0.5),
                () -> shatter(stones, new Vec3(pivot.x, FLOOR + 1.2, pivot.z), wide));
        blocks.forEach(block -> excavation.dig(BlockPos.of(block), 0));
        dust.burst(stones.getFirst(), pivot.x, middle.getY() - 0.4, pivot.z, 8, 2 * wide);
        sounds.crack(middle, random);
        return true;
    }

    private void shatter(List<BlockState> stones, Vec3 at, double wide) {
        if (level.getBlockState(BlockPos.containing(at.x, FLOOR, at.z)).isAir()) {
            return;
        }
        for (int i = 0; i < Math.min(6, 2 + stones.size() / 3); i++) {
            BlockState stone = stones.get(random.nextInt(stones.size()));
            pieces.fling(stone, at.add(wide * (random.nextDouble() - 0.5), 0.4, wide * (random.nextDouble() - 0.5)), random, 0.42, 0.34, 11 + random.nextInt(5));
            dust.burst(stone, at.x, at.y, at.z, 10, 2 * wide);
        }
        dust.cloud(at.x, at.y, at.z, 9, wide);
        sounds.impact(BlockPos.containing(at), random);
    }

    private List<BlockState> statesOf(LongLinkedOpenHashSet blocks) {
        return blocks.longStream().mapToObj(block -> level.getBlockState(BlockPos.of(block))).toList();
    }

    private boolean tipAWall() {
        double turn = Math.toRadians(crawler.getYRot() + 90) + 2.2 * (random.nextDouble() - 0.5);
        BlockPos before = BlockPos.containing(crawler.getX(), FLOOR + 2, crawler.getZ());
        for (double far = 1; far < REACH; far += 0.25) {
            BlockPos at = BlockPos.containing(crawler.getX() + far * Math.cos(turn), FLOOR + 2, crawler.getZ() + far * Math.sin(turn));
            if (!level.getBlockState(at).isAir()) {
                Direction into = Direction.getApproximateNearest(before.getX() - at.getX(), 0, before.getZ() - at.getZ());
                return far > 4 && into.getAxis().isHorizontal() && tip(at, into);
            }
            before = at;
        }
        return false;
    }

    private boolean standsInTheWay(BlockPos at) {
        return plan.keepsTheGround(at.getX(), at.getZ()) && !level.getBlockState(at).isCollisionShapeFullBlock(level, at);
    }

    private boolean tip(BlockPos middle, Direction into) {
        if (plan.isCalm(middle.getX() + 4 * into.getStepX(), middle.getZ() + 4 * into.getStepZ())
                || plan.hidesAStairwell(crawler.getX(), crawler.getZ(), middle.getX() + 2.0 * into.getStepX(), middle.getZ() + 2.0 * into.getStepZ())) {
            return false;
        }
        Direction along = into.getClockWise();
        int wide = 1 + random.nextInt(2);
        int high = 3 + random.nextInt(3);
        LongLinkedOpenHashSet blocks = new LongLinkedOpenHashSet();
        for (int up = 1; up <= high; up++) {
            for (int beside = -wide; beside <= wide; beside++) {
                BlockPos at = middle.relative(along, beside).atY(FLOOR + up);
                boolean ragged = (up == high || Math.abs(beside) == wide) && random.nextInt(3) == 0;
                if (!ragged && canBreak(at) && !standsInTheWay(at) && level.getBlockState(at.relative(into)).isAir()) {
                    blocks.add(at.asLong());
                }
            }
        }
        if (blocks.size() < 2 * high) {
            return false;
        }
        List<BlockState> stones = statesOf(blocks);
        Vec3 foot = Vec3.atBottomCenterOf(middle.atY(FLOOR + 1)).relative(into, 0.5);
        pieces.release(blocks, foot, LOWEST, middle.relative(into), new Flight.Tipping(into.getStepZ(), -into.getStepX(), 10, 15),
                () -> shatter(stones, foot.relative(into, high / 2.0), high / 2.0));
        blocks.forEach(block -> excavation.dig(BlockPos.of(block), 0));
        sounds.crack(middle, random);
        return true;
    }

    private boolean openTheFloor(Shards.Column near) {
        Shards.Site site = shards.siteOf(near.x(), near.z());
        if (broken.contains(site) || site.distanceTo(crawler.getX(), crawler.getZ()) < FOOTING + SITE / 2.0) {
            return false;
        }
        List<Shards.Column> columns = shards.columnsOf(site).stream().filter(column -> !plan.keepsTheGround(column.x(), column.z())).toList();
        return columns.size() >= FEWEST_COLUMNS && sink(site, columns);
    }

    private boolean sink(Shards.Site site, List<Shards.Column> columns) {
        broken.add(site);
        LongLinkedOpenHashSet blocks = new LongLinkedOpenHashSet();
        for (Shards.Column column : columns) {
            if (!level.getBlockState(new BlockPos(column.x(), FLOOR + LOW_THINGS + 1, column.z())).isAir()) {
                continue;
            }
            for (int y = FLOOR + LOW_THINGS; y > FLOOR - THICKEST; y--) {
                BlockPos at = new BlockPos(column.x(), y, column.z());
                if (canBreak(at)) {
                    blocks.add(at.asLong());
                }
            }
        }
        if (blocks.size() < FEWEST_COLUMNS) {
            return false;
        }
        double lean = 30 * (random.nextDouble() - 0.5);
        pieces.release(blocks, new Vec3(site.x(), FLOOR + 1, site.z()), FLOOR, BlockPos.containing(site.x(), FLOOR + 1.0, site.z()),
                new Flight.Breaking(new ShardMotion(ShardMotion.Way.SINK, 0, lean, 30 * (random.nextDouble() - 0.5)), LASTS), () -> {});
        blocks.forEach(block -> excavation.dig(BlockPos.of(block), 1));
        dust.cloud(site.x(), FLOOR + 1.0, site.z(), 7, SITE / 2.0);
        sounds.breaking(BlockPos.containing(site.x(), FLOOR, site.z()), random);
        return true;
    }

    private void crackSomething() {
        somewhere(REACH * 0.7).ifPresent(column -> {
            BlockPos floor = new BlockPos(column.x(), FLOOR, column.z());
            if (random.nextInt(3) > 0) {
                cracks.deepen(floor, shards.isEdge(column.x(), column.z()) ? 9 : 5);
            } else {
                ceilingOver(column).ifPresent(at -> cracks.deepen(at, 9));
            }
        });
    }

    private void dropARoom() {
        List<RuinPlan.Being> beings = beings();
        CellPos home = CellPos.containing(crawler.getBlockX(), crawler.getBlockZ());
        plan.rooms().stream().map(RuinPlan.Room::cell)
                .filter(cell -> !dropped.contains(cell) && !kept.contains(cell) && distance(cell, home) <= FARTHEST_ROOM && plan.mayDrop(cell, crawler.getX(), crawler.getZ(), DROPS_AT)
                        && !RuinPlan.isMetIn(cell, crawler.getX(), crawler.getZ(), beings) && level.hasChunkAt(new BlockPos(cell.originX(), FLOOR, cell.originZ())))
                .min(Comparator.comparingDouble(cell -> distance(cell, home) + 2 * random.nextDouble() - (isInLineWith(cell, home) ? IN_SIGHT : 0))).ifPresent(cell -> {
                    dropped.add(cell);
                    List<Quarter> quarters = new ArrayList<>();
                    for (int i = 0; i < 4; i++) {
                        quarters.add(new Quarter(cell.originX() + QUARTER * (i % 2), cell.originZ() + QUARTER * (i / 2),
                                36 * (random.nextDouble() - 0.5), 36 * (random.nextDouble() - 0.5)));
                    }
                    dropping.addAll(quarters);
                });
    }

    private static boolean isInLineWith(CellPos one, CellPos other) {
        return one.x() == other.x() || one.z() == other.z();
    }

    private static double distance(CellPos one, CellPos other) {
        return Math.hypot(one.x() - other.x(), one.z() - other.z());
    }

    private void drop(Quarter quarter) {
        LongLinkedOpenHashSet blocks = new LongLinkedOpenHashSet();
        for (BlockPos at : BlockPos.betweenClosed(quarter.x(), LOWEST, quarter.z(), quarter.x() + QUARTER - 1, HIGHEST, quarter.z() + QUARTER - 1)) {
            BlockState state = level.getBlockState(at);
            if (!state.isAir() && state.getFluidState().isEmpty() && !excavation.isGone(at)) {
                blocks.add(at.asLong());
            }
        }
        BlockPos middle = new BlockPos(quarter.x() + QUARTER / 2, FLOOR + 2, quarter.z() + QUARTER / 2);
        if (pieces.hasRoom()) {
            pieces.release(blocks, Vec3.atCenterOf(middle), LOWEST, middle,
                    new Flight.Breaking(new ShardMotion(ShardMotion.Way.TOPPLE, 0, quarter.tiltX(), quarter.tiltZ()), LASTS), () -> {});
        }
        blocks.forEach(block -> excavation.dig(BlockPos.of(block), 0));
        dust.cloud(middle.getX(), middle.getY(), middle.getZ(), 6, QUARTER / 2.0);
        sounds.breaking(middle, random);
    }

    private List<RuinPlan.Being> beings() {
        List<RuinPlan.Being> beings = new ArrayList<>();
        for (Entity entity : level.entitiesForRendering()) {
            if (entity != crawler && entity.isAlive() && (entity instanceof Mob || entity instanceof Player)) {
                beings.add(new RuinPlan.Being(entity.getX(), entity.getZ()));
            }
        }
        return beings;
    }

    private void returnWhatIsNeeded() {
        List<RuinPlan.Being> beings = dropped.isEmpty() ? List.of() : beings();
        for (CellPos cell : List.copyOf(dropped)) {
            if (!plan.mayDrop(cell, crawler.getX(), crawler.getZ(), COMES_BACK_AT)
                    || RuinPlan.isMetIn(cell, crawler.getX(), crawler.getZ(), beings)) {
                kept.add(cell);
                dropped.remove(cell);
                dropping.removeIf(quarter -> CellPos.containing(quarter.x(), quarter.z()).equals(cell));
                excavation.restore(block -> CellPos.containing(BlockPos.getX(block), BlockPos.getZ(block)).equals(cell));
            }
        }
    }

    private void giveWay() {
        nothingHolds = true;
        shards.sitesNear(crawler.getX(), crawler.getZ(), FALL_REACH).stream()
                .filter(site -> !fallen.contains(site))
                .sorted(Comparator.comparingDouble(site -> site.distanceTo(crawler.getX(), crawler.getZ()))).limit(6).toList()
                .forEach(site -> {
                    fallen.add(site);
                    sink(site, List.copyOf(shards.columnsOf(site)));
                });
        somewhere(REACH / 2).flatMap(this::ceilingOver).ifPresent(at -> breakTheCeiling(at, 1));
    }

    @Override
    public void submit(PoseStack poses, SubmitNodeCollector collector, CameraRenderState camera, float partialTick) {
        pieces.submit(poses, collector, camera.pos, camera.cullFrustum, partialTick);
        collector.submitCustomGeometry(poses, RenderTypes.debugQuads(), (pose, buffer) -> {
            Vec3 eye = camera.pos;
            float low = (float) (ABYSS - eye.y);
            float high = (float) (FLOOR - 7 - eye.y);
            corner(buffer, pose, -RIM, low, -RIM, BLACK);
            corner(buffer, pose, -RIM, low, RIM, BLACK);
            corner(buffer, pose, RIM, low, RIM, BLACK);
            corner(buffer, pose, RIM, low, -RIM, BLACK);
            for (Direction side : Direction.Plane.HORIZONTAL) {
                Direction along = side.getClockWise();
                int x = side.getStepX() * RIM;
                int z = side.getStepZ() * RIM;
                int dx = along.getStepX() * RIM;
                int dz = along.getStepZ() * RIM;
                corner(buffer, pose, x - dx, low, z - dz, BLACK);
                corner(buffer, pose, x + dx, low, z + dz, BLACK);
                corner(buffer, pose, x + dx, high, z + dz, EMBERS);
                corner(buffer, pose, x - dx, high, z - dz, EMBERS);
            }
        });
    }

    private static void corner(VertexConsumer buffer, PoseStack.Pose pose, float x, float y, float z, int colour) {
        buffer.addVertex(pose, x, y, z).setColor(ARGB.opaque(colour));
    }

    @Override
    public double calmness() {
        return calm;
    }

    @Override
    public void close() {
        pieces.clear();
        cracks.clear();
        excavation.restore(block -> true);
    }
}
