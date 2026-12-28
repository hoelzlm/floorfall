package dev.crawlmode.adapter;

import dev.crawlmode.creature.AbilityPuddle;
import dev.crawlmode.creature.BossLook;
import dev.crawlmode.creature.CrawlCreature;
import dev.crawlmode.creature.CreatureTypes;
import dev.crawlmode.creature.GroundMark;
import dev.crawlmode.creature.Territory;
import dev.crawlmode.engine.Effect;
import dev.crawlmode.engine.boss.Lair;
import dev.crawlmode.engine.faction.AbilityKind;
import dev.crawlmode.gametest.MockCrawlers;
import io.netty.channel.embedded.EmbeddedChannel;
import io.netty.util.ReferenceCountUtil;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.common.ClientboundKeepAlivePacket;
import net.minecraft.network.protocol.common.ServerboundKeepAlivePacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

final class SparringBout {
    record Result(double seconds, double damage, double biggestHit, String biggestHitFrom, double maxHealth, boolean won,
            Map<String, Double> sources) {
        double healthBars() {
            return damage / maxHealth;
        }

        double biggestShare() {
            return biggestHit / maxHealth;
        }
    }

    static final int TIME_LIMIT = 4800;
    private static final int ROOM = 16;
    private static final int TALL = 8;
    private static final int REACTION = 8;
    private static final int QUIET = 60;
    private static final double RUN = 2.8;
    private static final double SAFE_DISTANCE = 6;

    record Ring(GameTestHelper helper, ServerLevel level, ServerPlayer crawler, BlockPos corner, boolean emptied) {
        static Ring build(GameTestHelper helper, BlockPos corner) {
            return build(helper, helper.getLevel(), MockCrawlers.join(helper), corner);
        }

        static Ring build(GameTestHelper helper, ServerLevel level, ServerPlayer crawler, BlockPos corner) {
            for (BlockPos at : BlockPos.betweenClosed(corner, corner.offset(ROOM, TALL, ROOM))) {
                boolean edge = at.getX() == corner.getX() || at.getX() == corner.getX() + ROOM
                        || at.getZ() == corner.getZ() || at.getZ() == corner.getZ() + ROOM;
                level.setBlock(at, (at.getY() == corner.getY() || edge ? Blocks.STONE : Blocks.AIR).defaultBlockState(), Block.UPDATE_CLIENTS);
            }
            return new Ring(helper, level, crawler, corner, true);
        }

        private void enter() {
            crawler.teleportTo(level, corner.getX() + 3.5, corner.getY() + 1, corner.getZ() + 8.5, Set.of(), -90, 0, false);
            level.getChunkSource().move(crawler);
            crawler.removeAllEffects();
            if (emptied) {
                level.getEntitiesOfClass(CrawlCreature.class, space().inflate(ROOM, TALL, ROOM)).forEach(Entity::discard);
            }
        }

        private boolean isAwake() {
            return (emptied || !level.getBlockState(corner).isAir()) && level.isPositionEntityTicking(corner)
                    && level.isPositionEntityTicking(corner.offset(ROOM, 0, ROOM));
        }

        private AABB space() {
            return AABB.encapsulatingFullBlocks(corner, corner.offset(ROOM, TALL, ROOM));
        }

        private boolean holds(Entity entity) {
            return space().contains(entity.position());
        }

        void rest() {
            EmbeddedChannel channel = (EmbeddedChannel) crawler.connection.getConnection().channel();
            for (Object sent = channel.readOutbound(); sent != null; sent = channel.readOutbound()) {
                if (sent instanceof ClientboundKeepAlivePacket asked) {
                    crawler.connection.handleKeepAlive(new ServerboundKeepAlivePacket(asked.getId()));
                }
                ReferenceCountUtil.release(sent);
            }
            crawler.setHealth(crawler.getMaxHealth());
            crawler.getFoodData().setFoodLevel(20);
            for (EquipmentSlot slot : EquipmentSlot.VALUES) {
                crawler.getItemBySlot(slot).setDamageValue(0);
            }
        }
    }

    private final SparringGear gear;
    private final List<String> opponents;
    private final double attention;
    private final Map<UUID, Integer> seen = new HashMap<>();
    private final Set<UUID> missed = new HashSet<>();
    private final Map<String, Double> sources = new HashMap<>();
    private final Set<CrawlCreature> bosses = new HashSet<>();
    private Ring ring;
    private Effect.ShowCharacterSheet training;
    private ServerPlayer crawler;
    private ServerLevel level;
    private boolean started;
    private int quiet;
    private int most;
    private Result result;
    private int ticks;
    private double damage;
    private double biggest;
    private String biggestFrom = "-";

    SparringBout(SparringGear gear, List<String> opponents, double attention) {
        this.gear = gear;
        this.opponents = opponents;
        this.attention = attention;
    }

    void enter(Ring ring) {
        this.ring = ring;
        crawler = ring.crawler();
        level = ring.level();
        ring.enter();
        gear.equip(ring.helper(), crawler);
        training = gear.training(crawler);
    }

    void train() {
        ProgressionAdapter.show(level.getServer(), training);
    }

    int mostAtOnce() {
        return most;
    }

    Optional<Result> result() {
        return Optional.ofNullable(result);
    }

    void hurt(double amount, Entity attacker, String kind) {
        if (result == null) {
            String from = attacker instanceof CrawlCreature creature ? creature.act().map(AbilityKind::key).orElse("melee") : kind;
            damage += amount;
            sources.merge(from, amount, Double::sum);
            if (amount > biggest) {
                biggest = amount;
                biggestFrom = from;
            }
        }
    }

    String state() {
        return gear + " vs " + opponents + " for " + ticks + " ticks, " + (started ? "started" : "waiting for its ring at " + ring.corner());
    }

    void tick() {
        if (result != null || !ring.isAwake()) {
            return;
        }
        if (!started) {
            started = true;
            for (int i = 0; i < opponents.size(); i++) {
                spawn(opponents.get(i), Vec3.atLowerCornerOf(ring.corner()).add(11.5, 1, 8.5 + (i - (opponents.size() - 1) / 2.0) * 3));
            }
            return;
        }
        ticks++;
        List<CrawlCreature> enemies = level.getEntitiesOfClass(CrawlCreature.class, ring.space().inflate(ROOM, 0, ROOM),
                enemy -> enemy.isAlive() && (ring.holds(enemy) || enemy.getTarget() == crawler));
        bosses.stream().filter(boss -> boss.isAlive() && !enemies.contains(boss)).forEach(enemies::add);
        quiet = enemies.isEmpty() ? quiet + 1 : 0;
        if (quiet > (opponents.isEmpty() ? QUIET : 0) || ticks >= TIME_LIMIT) {
            result = new Result(ticks / 20.0, damage, biggest, biggestFrom, crawler.getMaxHealth(), enemies.isEmpty(),
                    Map.copyOf(sources));
            if (!opponents.isEmpty()) {
                enemies.forEach(Entity::discard);
            }
            return;
        }
        if (!enemies.isEmpty()) {
            if (ring.holds(crawler)) {
                most = Math.max(most, (int) enemies.stream().filter(enemy -> enemy.getTarget() == crawler).count());
            }
            fight(prey(enemies), enemies);
        }
    }

    private void spawn(String opponent, Vec3 at) {
        CommandSourceStack source = level.getServer().createCommandSourceStack().withLevel(level).withPosition(at);
        source.getServer().getCommands().performPrefixedCommand(source, "crawl spawn " + opponent);
        BlockPos corner = ring.corner();
        level.getEntitiesOfClass(CrawlCreature.class, ring.space(), CrawlCreature::isBoss).forEach(boss -> {
            bosses.add(boss);
            Territory.bindTo(boss, new Lair(corner.getX() + 1, corner.getZ() + 1, corner.getX() + ROOM, corner.getZ() + ROOM));
        });
    }

    private CrawlCreature prey(List<CrawlCreature> enemies) {
        Comparator<CrawlCreature> nearest = Comparator.<CrawlCreature, Boolean>comparing(enemy -> !crawler.hasLineOfSight(enemy))
                .thenComparingDouble(crawler::distanceToSqr);
        Optional<CrawlCreature> boss = enemies.stream().filter(CrawlCreature::isBoss).min(nearest);
        Optional<CrawlCreature> helper = enemies.stream().filter(enemy -> !enemy.isBoss()).min(nearest);
        if (boss.isPresent() && helper.isPresent()) {
            boolean reeling = boss.get().bossLook().mood() == BossLook.Mood.STAGGERED;
            return !reeling && (boss.get().bossLook().guarded() || crawler.distanceTo(helper.get()) < SAFE_DISTANCE) ? helper.get() : boss.get();
        }
        return boss.or(() -> helper).orElseThrow();
    }

    private void fight(CrawlCreature prey, List<CrawlCreature> enemies) {
        Vec3 towards = prey.position().subtract(crawler.position()).multiply(1, 0, 1);
        double gap = towards.length() - prey.getBbWidth() / 2;
        Vec3 way = danger(enemies).map(this::withinTheRing).orElse(gap > 1.8 ? towards : gap < 0.8 ? towards.scale(-1) : Vec3.ZERO);
        if (enemies.stream().anyMatch(this::halts)) {
            way = Vec3.ZERO;
        }
        crawler.setLastClientInput(new Input(way.length() >= 0.01, false, false, false, false, false, false));
        if (way.y > 0) {
            crawler.move(MoverType.SELF, way);
            return;
        }
        double pace = crawler.getAttributeValue(Attributes.MOVEMENT_SPEED) * RUN;
        crawler.move(MoverType.SELF, way.length() < 0.01 ? new Vec3(0, -0.4, 0) : way.normalize().scale(pace).add(0, -0.4, 0));
        crawler.lookAt(EntityAnchorArgument.Anchor.EYES, prey.getEyePosition());
        if (crawler.getAttackStrengthScale(0.5F) >= 1 && prey.damageCooldownTime <= 10 && crawler.isWithinEntityInteractionRange(prey, 0)) {
            crawler.attack(prey);
        }
    }

    private boolean halts(CrawlCreature enemy) {
        return enemy.act().filter(AbilityKind.RAIL_HALT::equals).isPresent() && notices(enemy, true);
    }

    private Vec3 withinTheRing(Vec3 way) {
        if (way.y > 0) {
            return way;
        }
        Vec3 inwards = Vec3.atLowerCornerOf(ring.corner()).add(ROOM / 2.0 + 0.5, 0, ROOM / 2.0 + 0.5).subtract(crawler.position()).multiply(1, 0, 1);
        Vec3 step = way.length() < 0.1 ? inwards.normalize() : way.normalize();
        Vec3 there = inwards.subtract(step.scale(2));
        boolean blocked = Math.max(Math.abs(there.x), Math.abs(there.z)) > ROOM / 2.0 - 1;
        return blocked ? step.add(inwards.normalize().scale(1.2)) : step;
    }

    private boolean notices(Entity threat, boolean threatening) {
        if (!threatening) {
            seen.remove(threat.getUUID());
            missed.remove(threat.getUUID());
            return false;
        }
        int since = seen.merge(threat.getUUID(), 1, Integer::sum);
        if (since == 1 && level.getRandom().nextDouble() >= attention) {
            missed.add(threat.getUUID());
        }
        return since > REACTION && !missed.contains(threat.getUUID());
    }

    private Optional<Vec3> danger(List<CrawlCreature> enemies) {
        Optional<Vec3> green = level.getEntities(CreatureTypes.GROUND_MARK.get(), ring.space(), HothouseManners::isGreen).stream()
                .filter(mark -> notices(mark, true)).findFirst().map(mark -> HothouseManners.stepOnto(crawler, mark));
        if (green.isPresent()) {
            return green;
        }
        Optional<Vec3> finaleGreen = FinaleManners.stepOnto(crawler, level.getEntities(CreatureTypes.GROUND_MARK.get(), ring.space(),
                FinaleManners::isGreen).stream().filter(mark -> notices(mark, true)).toList());
        if (finaleGreen.isPresent()) {
            return finaleGreen;
        }
        for (GroundMark mark : level.getEntities(CreatureTypes.GROUND_MARK.get(), ring.space(), mark -> true)) {
            if (!notices(mark, true)) {
                continue;
            }
            Vec3 off = crawler.position().subtract(mark.position()).multiply(1, 0, 1);
            Optional<Vec3> finale = FinaleManners.answer(crawler, mark, off);
            if (finale.isPresent()) {
                return finale;
            }
            if (mark.form() == GroundMark.Form.REFUGE) {
                Vec3 lamp = level.getEntities(CreatureTypes.GROUND_MARK.get(), ring.space(), other -> other.form() == GroundMark.Form.REFUGE).stream()
                        .map(Entity::position).min(Comparator.comparingDouble(at -> at.distanceToSqr(crawler.position()))).orElseThrow();
                Vec3 there = lamp.subtract(crawler.position()).multiply(1, 0, 1);
                return Optional.of(there.length() < 0.5 ? Vec3.ZERO : there);
            }
            if (mark.form() == GroundMark.Form.CIRCLE && off.length() < mark.halfWidth() + 0.7) {
                return Optional.of(off);
            }
            if (mark.form() == GroundMark.Form.LANE) {
                Vec3 along = Vec3.directionFromRotation(0, mark.turn());
                double ahead = off.dot(along);
                Vec3 aside = off.subtract(along.scale(ahead));
                if (ahead > -1 && ahead < mark.length() + 1 && aside.length() < mark.halfWidth() + 0.7) {
                    return Optional.of(aside.length() < 0.1 ? along.yRot((float) Math.PI / 2) : aside);
                }
            }
        }
        for (AbilityPuddle puddle : level.getEntities(CreatureTypes.PUDDLE.get(), ring.space(), puddle -> true)) {
            Vec3 off = crawler.position().subtract(puddle.position()).multiply(1, 0, 1);
            if (notices(puddle, true) && off.length() < puddle.radius() + 0.5) {
                return Optional.of(off);
            }
        }
        for (CrawlCreature enemy : enemies) {
            Optional<AbilityKind> act = enemy.act();
            if (!notices(enemy, act.isPresent())) {
                continue;
            }
            Vec3 off = crawler.position().subtract(enemy.position()).multiply(1, 0, 1);
            Optional<Vec3> learnt = HothouseManners.answer(crawler, enemy, off).or(() -> FinaleManners.answer(enemy, off));
            if (learnt.isPresent()) {
                return learnt;
            }
            switch (act.orElseThrow()) {
                case SLAM, DETONATE, WHIRL, TOSS, JET, RIPPLE -> {
                    if (off.length() < SAFE_DISTANCE) {
                        return Optional.of(off);
                    }
                }
                case CHARGE, DIVE, POUNCE, LEAP, SCATTER, SHOOT, VOLLEY, GRASP, SWARM, LASSO, LOB, ERUPT, PUDDLE, RAIL_GUARD -> {
                    return Optional.of(new Vec3(-off.z, 0, off.x));
                }
                case RAMPAGE -> {
                    Vec3 along = Vec3.directionFromRotation(0, enemy.getYRot());
                    Vec3 aside = off.subtract(along.scale(off.dot(along)));
                    if (aside.length() < enemy.getBbWidth() / 2 + 1.5) {
                        return Optional.of(aside.length() < 0.1 ? along.yRot((float) Math.PI / 2) : aside);
                    }
                }
                default -> { }
            }
        }
        return Optional.empty();
    }
}
