package dev.crawlmode.adapter;

import dev.crawlmode.creature.BossLook;
import dev.crawlmode.creature.CrawlCreature;
import dev.crawlmode.creature.CreatureCombat;
import dev.crawlmode.engine.LootTier;
import dev.crawlmode.engine.boss.Bosses;
import dev.crawlmode.engine.boss.GateGeometry;
import dev.crawlmode.engine.boss.Lair;
import dev.crawlmode.engine.faction.Domains;
import dev.crawlmode.engine.faction.Faction;
import dev.crawlmode.engine.faction.PlannedSpawn;
import dev.crawlmode.engine.faction.Rank;
import dev.crawlmode.engine.floorgen.Cell;
import dev.crawlmode.engine.floorgen.CellPos;
import dev.crawlmode.engine.floorgen.FloorLayout;
import dev.crawlmode.engine.floorgen.FloorTemplate;
import dev.crawlmode.engine.floorgen.Gate;
import dev.crawlmode.engine.map.FloorMapConfig;
import dev.crawlmode.engine.progression.CharacterSheet;
import dev.crawlmode.gametest.Awake;
import dev.crawlmode.gametest.CrawlGameTest;
import dev.crawlmode.gametest.Crawls;
import dev.crawlmode.gametest.Enchanted;
import dev.crawlmode.gametest.MockCrawlers;
import dev.crawlmode.network.CharacterSheetPayload;
import dev.crawlmode.network.HostLinePayload;
import dev.crawlmode.network.RevealMapPayload;
import dev.crawlmode.npc.NpcTypes;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.ToLongFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

final class BossRewardGameTests {
    private static final int LONG = 6000;
    private static final int ITS_OWN_AND_THE_ACHIEVEMENTS = 2;
    private static final int MIDDLE = FloorTemplate.SIZE / 2;

    private BossRewardGameTests() {}

    private record Hall(GameTestHelper helper, ServerPlayer crawler, AtomicReference<CrawlCreature> found, Predicate<CrawlCreature> wanted) {
        Hall(GameTestHelper helper, ServerPlayer crawler, AtomicReference<CrawlCreature> found) {
            this(helper, crawler, found, mob -> mob.entityTags().contains(Bosses.MOB_TAG + revealer()));
        }

        static Hall enter(GameTestHelper helper) {
            return enter(helper, MockCrawlers.join(helper));
        }

        static Hall enter(GameTestHelper helper, ServerPlayer crawler) {
            return enter(new Hall(helper, crawler, new AtomicReference<>()));
        }

        private static Hall enter(Hall hall) {
            GameTestHelper helper = hall.helper;
            Crawls.apocalypse(helper.getLevel().getServer());
            helper.onEachTick(() -> hall.crawler.setHealth(hall.crawler.getMaxHealth()));
            return hall;
        }

        Hall hunting(String bossId) {
            return new Hall(helper, crawler, new AtomicReference<>(), mob -> mob.entityTags().contains(Bosses.MOB_TAG + bossId));
        }

        GameTestSequence fighting() {
            return fighting(helper.startSequence());
        }

        GameTestSequence fighting(GameTestSequence sequence) {
            List<CellPos> cells = List.copyOf(BossAdapter.bossCells(1));
            return sequence.thenWaitUntil(() -> {
                if (found.get() == null) {
                    CellPos cell = cells.get((int) (helper.getTick() / 40 % cells.size()));
                    goTo(new Vec3(cell.originX() + MIDDLE, FloorLayout.FLOOR_Y + 1, cell.originZ() + MIDDLE));
                }
                look();
                helper.assertTrue(found.get() != null, "no Boss found");
                stay();
                helper.assertTrue(boss().bossLook().mood() == BossLook.Mood.FIGHTING, "the Boss is " + boss().bossLook());
            });
        }

        void look() {
            crawler.level().getEntitiesOfClass(CrawlCreature.class, crawler.getBoundingBox().inflate(FloorTemplate.SIZE),
                    wanted).forEach(found::set);
        }

        void beatWhenItFights() {
            stay();
            helper.assertTrue(boss().bossLook().mood() == BossLook.Mood.FIGHTING, "the Boss is " + boss().bossLook());
            beat();
        }

        private static String revealer() {
            Bosses bosses = BossAdapter.loadBosses();
            return FactionMobs.factions().forFloor(1).stream().map(Faction::id).filter(id -> bosses.of(id).revealsStairwell()).findFirst().orElseThrow();
        }

        CrawlCreature boss() {
            return found.get();
        }

        void waitInTheLairOf(CrawlCreature gone) {
            Lair lair = Lair.around(gone.getBlockX(), gone.getBlockZ());
            goTo(new Vec3(lair.centreX(), gone.getY(), lair.centreZ()));
        }

        void stay() {
            Lair lair = Lair.around(boss().getBlockX(), boss().getBlockZ());
            Vec3 centre = new Vec3(lair.centreX(), boss().getY(), lair.centreZ());
            Vec3 way = centre.subtract(boss().position()).multiply(1, 0, 1);
            goTo(boss().position().add((way.length() < 0.5 ? new Vec3(1, 0, 0) : way.normalize()).scale(2.5)));
        }

        private void goTo(Vec3 at) {
            crawler.teleportTo(at.x, at.y, at.z);
            ((ServerLevel) crawler.level()).getChunkSource().move(crawler);
        }

        void beat() {
            stay();
            boss().damageCooldownTime = 0;
            boss().hurtServer(crawler.level(), crawler.damageSources().playerAttack(crawler), 1000);
            helper.assertTrue(boss().isDeadOrDying(), "the Boss still stands");
        }

        boolean opensItsGates() {
            return gatesAreOpen(boss().level(), boss().position());
        }

        int trophies() {
            List<String> own = BossAdapter.loadBosses().of(revealer()).trophies();
            return crawler.getInventory().getNonEquipmentItems().stream()
                    .filter(stack -> own.contains(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString()))
                    .mapToInt(ItemStack::getCount).sum();
        }

        int boxes() {
            ItemStack box = LootBoxAdapter.stack(LootTier.GOLD);
            return crawler.getInventory().getNonEquipmentItems().stream().filter(stack -> ItemStack.isSameItem(stack, box))
                    .mapToInt(ItemStack::getCount).sum();
        }
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void aSeatGateStaysShutUntilTheLastVassalIsDead(GameTestHelper helper) {
        Hall any = Hall.enter(helper);
        Hall seat = any.hunting("servants_wing");
        Hall first = any.hunting("marble_goblins");
        Hall last = any.hunting("marble_staff");
        AtomicReference<List<BlockPos>> gate = new AtomicReference<>();
        GameTestSequence sequence = seat.fighting().thenExecute(() -> {
            gate.set(gateInto(seat.boss()));
            assertShut(helper, seat.crawler().level(), gate.get());
        });
        sequence = first.fighting(sequence).thenWaitUntil(first::beat).thenIdle(5)
                .thenExecute(() -> assertShut(helper, seat.crawler().level(), gate.get()));
        last.fighting(sequence).thenWaitUntil(last::beat).thenIdle(5).thenExecute(() -> {
            ServerLevel level = (ServerLevel) seat.crawler().level();
            helper.assertTrue(gate.get().stream().noneMatch(at -> BossAdapter.isClosedGateBlock(1, at.getX(), at.getY(), at.getZ())
                    || level.getBlockState(at).is(Blocks.IRON_BARS)), "the Seat is still shut");
        }).thenSucceed();
    }

    private static List<BlockPos> gateInto(CrawlCreature boss) {
        FloorLayout layout = TemplateFloorAdapter.layoutFor(boss.level()).orElseThrow();
        int area = layout.cellAt(boss.getX(), boss.getZ()).orElseThrow().area();
        return layout.gates().stream().filter(gate -> gate.area() == area).flatMap(gate -> GateGeometry.blocks(layout, gate).stream())
                .map(at -> new BlockPos(at.x(), at.y(), at.z())).toList();
    }

    private static void assertShut(GameTestHelper helper, Level level, List<BlockPos> gate) {
        helper.assertTrue(!gate.isEmpty() && gate.stream().allMatch(at -> BossAdapter.isClosedGateBlock(1, at.getX(), at.getY(), at.getZ())
                && level.getBlockState(at).is(Blocks.IRON_BARS)), "the Seat is not shut");
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void aBossGivesItsRewardsExactlyOnce(GameTestHelper helper) {
        Hall hall = Hall.enter(helper);
        hall.fighting().thenExecute(() -> helper.assertValueEqual(hall.boxes(), 0, "boxes before the fight"))
                .thenWaitUntil(hall::beat)
                .thenWaitUntil(() -> helper.assertTrue(hall.boss().isRemoved(), "the Boss is not gone"))
                .thenIdle(40)
                .thenExecute(() -> {
                    CrawlCreature boss = hall.boss();
                    helper.assertValueEqual(hall.boxes(), ITS_OWN_AND_THE_ACHIEVEMENTS, "Loot Boxes");
                    helper.assertValueEqual(hall.trophies(), 1, "Trophies");
                    helper.assertTrue(hall.opensItsGates(), "a gate behind the Boss is still closed");
                    List<String> hints = MockCrawlers.received(hall.crawler(), HostLinePayload.class).stream().map(HostLinePayload::text)
                            .filter(text -> text.contains("Stairwell") && text.contains("map")).toList();
                    helper.assertValueEqual(hints.size(), 1, "hints at the Stairwell");
                    helper.assertTrue(Arrays.stream("north south east west".split(" ")).anyMatch(hints.getFirst()::contains),
                            "no direction in " + hints);
                    helper.assertFalse(hints.getFirst().matches(".*\\d.*"), "coordinates in " + hints);
                    helper.assertTrue(hall.crawler().getInventory().getNonEquipmentItems().stream().anyMatch(stack -> stack.is(NpcTypes.COIN))
                            || !boss.level().getEntitiesOfClass(ItemEntity.class, boss.getBoundingBox().inflate(MIDDLE),
                            item -> item.getItem().is(NpcTypes.COIN)).isEmpty(), "no Crawl Coins");
                })
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void aBeatenBossStaysDeadAfterARestart(GameTestHelper helper) {
        Hall hall = Hall.enter(helper);
        AtomicReference<Vec3> lair = new AtomicReference<>();
        AtomicReference<Hall> after = new AtomicReference<>();
        hall.fighting().thenExecute(() -> lair.set(hall.boss().position()))
                .thenWaitUntil(hall::beat)
                .thenWaitUntil(() -> helper.assertTrue(hall.boss().isRemoved(), "the Boss is not gone"))
                .thenIdle(40)
                .thenExecute(() -> Restart.cleanly(helper.getLevel().getServer(), () -> after.set(new Hall(helper,
                        MockCrawlers.comeBackWhereTheyLeft(helper, hall.crawler()), hall.found()))))
                .thenWaitUntil(() -> helper.assertTrue(after.get() != null, "not back yet"))
                .thenExecute(() -> {
                    ServerPlayer crawler = after.get().crawler();
                    helper.assertValueEqual(after.get().boxes(), ITS_OWN_AND_THE_ACHIEVEMENTS, "Loot Boxes");
                    helper.assertValueEqual(after.get().trophies(), 1, "Trophies");
                    crawler.setPermanentlyInvulnerable(true);
                    crawler.teleportTo(lair.get().x, lair.get().y, lair.get().z);
                    hall.found().set(null);
                })
                .thenIdle(100)
                .thenExecute(() -> {
                    after.get().look();
                    helper.assertTrue(hall.found().get() == null, "the Boss is back");
                    helper.assertTrue(gatesAreOpen(after.get().crawler().level(), lair.get()), "a gate behind the dead Boss is closed again");
                })
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void aBossCountsAsNoEliteButUpstartKnowsIt(GameTestHelper helper) {
        Hall hall = Hall.enter(helper);
        hall.fighting().thenWaitUntil(() -> {
            hall.stay();
            helper.assertTrue(hall.boss().bossLook().mood() == BossLook.Mood.FIGHTING, "not fighting");
            ServerPlayer crawler = hall.crawler();
            float plain = Enchanted.damageOfHit(crawler, new ItemStack(Items.IRON_SWORD), hall.boss());
            float upstart = Enchanted.damageOfHit(crawler, Enchanted.with(helper, Items.IRON_SWORD, "upstart", 2), hall.boss());
            helper.assertTrue(plain > 0, "the Boss took nothing");
            helper.assertTrue(upstart > plain + 3, "Upstart did " + upstart + " instead of more than " + plain);
            LivingDeathEvent death = new LivingDeathEvent(hall.boss(), crawler.damageSources().playerAttack(crawler));
            helper.assertValueEqual(AchievementAdapter.eventFor(death), Optional.empty(), "event for a Boss kill");
        }).thenSucceed();
    }

    private static boolean gatesAreOpen(Level level, Vec3 lair) {
        FloorLayout layout = TemplateFloorAdapter.layoutFor(level).orElseThrow();
        int area = layout.cellAt(lair.x, lair.z).orElseThrow().area();
        return layout.gates().stream().filter(gate -> gate.parentArea() == area && !isSeatGate(layout, gate)).flatMap(gate -> GateGeometry.blocks(layout, gate).stream())
                .noneMatch(at -> BossAdapter.isClosedGateBlock(1, at.x(), at.y(), at.z()));
    }

    private static boolean isSeatGate(FloorLayout layout, Gate gate) {
        return gate.area() >= layout.areaCount() - Domains.shippedOn(1).all().size();
    }

    private record Border(Cell village, int dx, int dz) {
        Vec3 inside(double blocks) {
            return edge(blocks);
        }

        Vec3 outside(double blocks) {
            return edge(-blocks);
        }

        private Vec3 edge(double inwards) {
            double x = village.pos().originX() + MIDDLE + dx * (MIDDLE - inwards);
            double z = village.pos().originZ() + MIDDLE + dz * (MIDDLE - inwards);
            return new Vec3(x, FloorLayout.FLOOR_Y + 1, z);
        }
    }

    private static Border border(ServerLevel level) {
        FloorLayout layout = TemplateFloorAdapter.layoutFor(level).orElseThrow();
        for (Cell cell : layout.cells()) {
            if (cell.template().role() == FloorTemplate.Role.VILLAGE) {
                for (int[] way : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                    Optional<Cell> next = layout.cell(new CellPos(cell.pos().x() + way[0], cell.pos().z() + way[1]));
                    if (next.filter(other -> other.template().role() != FloorTemplate.Role.VILLAGE).isPresent()
                            && cell.open().stream().anyMatch(side -> side.dx == way[0] && side.dz == way[1])) {
                        return new Border(cell, way[0], way[1]);
                    }
                }
            }
        }
        throw new IllegalStateException("no village with a way out");
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void aMonsterGivesUpItsChaseAtTheEdgeOfAVillage(GameTestHelper helper) {
        ServerPlayer crawler = MockCrawlers.join(helper);
        Crawls.apocalypse(helper.getLevel().getServer());
        ServerLevel level = helper.getLevel().getServer().getLevel(Floors.key(3));
        Border border = border(level);
        FloorLayout layout = TemplateFloorAdapter.layoutFor(level).orElseThrow();
        AtomicReference<Mob> chaser = new AtomicReference<>();
        helper.onEachTick(() -> crawler.setHealth(crawler.getMaxHealth()));
        Vec3 bait = border.outside(3);
        Vec3 refuge = border.inside(4);
        crawler.teleportTo(level, bait.x, bait.y, bait.z, Set.of(), 0, 0, false);
        helper.startSequence()
                .thenWaitUntil(() -> {
                    helper.assertTrue(layout.isVillage(refuge.x, refuge.z) && !layout.isVillage(bait.x, bait.z), "wrong border");
                    helper.assertTrue(Awake.at(helper, level, crawler.blockPosition()), "the Floor does not tick yet");
                    Vec3 start = border.outside(9);
                    chaser.set(FactionMobs.spawn(level, new PlannedSpawn(
                            FactionMobs.factions().faction("wild_beasts").mob(Rank.GRUNT), (int) Math.floor(start.x), (int) start.y,
                            (int) Math.floor(start.z))));
                    helper.assertTrue(chaser.get() != null, "no room for the monster");
                })
                .thenWaitUntil(() -> helper.assertTrue(chaser.get().getTarget() == crawler, "no chase"))
                .thenExecute(() -> crawler.teleportTo(refuge.x, refuge.y, refuge.z))
                .thenExecuteFor(120, () -> helper.assertFalse(layout.isVillage(chaser.get().getX(), chaser.get().getZ()),
                        "a monster in the village"))
                .thenExecute(() -> helper.assertTrue(chaser.get().getTarget() == null, "still hunting"))
                .thenWaitUntil(() -> helper.assertTrue(
                        chaser.get().position().distanceTo(Vec3.atBottomCenterOf(chaser.get().getHomePosition())) < 9, "not back home"))
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void aBossKilledByAPartyOfThreeAndAStrangerPaysExactlyTheThree(GameTestHelper helper) {
        ServerPlayer second = MockCrawlers.join(helper);
        ServerPlayer third = MockCrawlers.join(helper);
        ServerPlayer stranger = MockCrawlers.join(helper);
        List<ServerPlayer> others = List.of(second, third, stranger);
        ServerPlayer first = MockCrawlers.join(helper);
        command(first, "party create Payday " + first.getGameProfile().name().substring(5));
        for (ServerPlayer mate : List.of(second, third)) {
            command(first, "party invite " + mate.getGameProfile().name());
            command(mate, "party accept");
        }
        Hall hall = Hall.enter(helper, first);
        others.forEach(other -> helper.onEachTick(() -> other.setHealth(other.getMaxHealth())));
        hall.fighting().thenIdle(5).thenExecute(() -> {
            helper.assertTrue(mapped(second, hall.boss().getBlockX(), hall.boss().getBlockZ()), "a mate far off sees no new rooms");
            helper.assertFalse(stranger.distanceTo(hall.boss()) > FloorMapConfig.DEFAULT_REVEAL_RADIUS
                    && mapped(stranger, hall.boss().getBlockX(), hall.boss().getBlockZ()), "a stranger sees them too");
            others.forEach(other -> other.teleportTo(first.getX(), first.getY(), first.getZ()));
        }).thenIdle(1).thenWaitUntil(hall::beatWhenItFights).thenIdle(5).thenExecute(() -> {
            for (ServerPlayer mate : List.of(second, third)) {
                helper.assertTrue(carried(mate, "_loot_box") > 0, "a mate has no Loot Box");
                helper.assertTrue(carried(mate, "coin") > 0, "a mate has no coins");
                helper.assertValueEqual(carried(mate, "coin"), carried(first, "coin"), "coins of equal mates");
                helper.assertValueEqual(experience(mate), experience(first), "level and experience");
            }
            helper.assertValueEqual(carried(stranger, "_loot_box"), 0, "Loot Boxes of a stranger");
            helper.assertValueEqual(carried(stranger, "coin"), 0, "coins of a stranger");
            helper.assertTrue(hall.trophies() > 0, "who struck last has no Trophy");
            command(second, "party leave");
            command(third, "party leave");
            command(first, "party leave");
        }).thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void onlyWhoBeatABossIsShownTheStairwellItHid(GameTestHelper helper) {
        onlyTheVictorsHear(helper, first -> new Hall(helper, first, new AtomicReference<>()), BossRewardGameTests::hints);
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void onlyWhoBeatABossHearsOfItsGate(GameTestHelper helper) {
        onlyTheVictorsHear(helper, first -> new Hall(helper, first, new AtomicReference<>(), BossRewardGameTests::guardsAGate),
                BossRewardGameTests::openGates);
    }

    private static boolean guardsAGate(CrawlCreature mob) {
        FloorLayout layout = TemplateFloorAdapter.layoutFor(mob.level()).orElseThrow();
        return CreatureCombat.bossIdOf(mob).isPresent() && layout.cellAt(mob.getX(), mob.getZ())
                .filter(cell -> layout.gates().stream().anyMatch(gate -> gate.parentArea() == cell.area() && !isSeatGate(layout, gate))).isPresent();
    }

    private static void onlyTheVictorsHear(GameTestHelper helper, Function<ServerPlayer, Hall> hallOf, ToLongFunction<ServerPlayer> news) {
        ServerPlayer mate = MockCrawlers.join(helper);
        ServerPlayer helping = MockCrawlers.join(helper);
        ServerPlayer rival = MockCrawlers.join(helper);
        ServerPlayer first = MockCrawlers.join(helper);
        String party = "Payday " + first.getGameProfile().name().substring(5);
        command(first, "party create " + party);
        command(first, "party invite " + mate.getGameProfile().name());
        command(mate, "party accept");
        Hall hall = Hall.enter(hallOf.apply(first));
        List.of(mate, helping, rival).forEach(other -> helper.onEachTick(() -> other.setHealth(other.getMaxHealth())));
        hall.fighting().thenExecute(() -> {
            Vec3 nextDoor = anotherRoomOfTheArea(hall.boss());
            rival.teleportTo(nextDoor.x, nextDoor.y, nextDoor.z);
        }).thenIdle(20).thenWaitUntil(() -> {
            hall.stay();
            helper.assertTrue(hall.boss().bossLook().mood() == BossLook.Mood.FIGHTING, "the Boss is " + hall.boss().bossLook());
            helper.assertValueEqual(bars(hall), 1, "Boss bars of the fighter");
            helper.assertValueEqual(MockCrawlers.bars(rival, hall.boss().getUUID()::equals), 0, "Boss bars of the rival next door");
            helping.teleportTo(first.getX(), first.getY(), first.getZ());
            hall.boss().damageCooldownTime = 0;
            hall.boss().hurtServer(first.level(), first.damageSources().playerAttack(helping), 1);
            helping.teleportTo(rival.getX(), rival.getY(), rival.getZ());
        }).thenWaitUntil(hall::beatWhenItFights).thenIdle(5).thenExecute(() -> {
            for (ServerPlayer beatIt : List.of(first, mate, helping)) {
                helper.assertValueEqual(news.applyAsLong(beatIt), 1L, "news for who beat the Boss");
            }
            helper.assertValueEqual(news.applyAsLong(rival), 0L, "news for a rival");
            helper.assertTrue(MockCrawlers.received(rival, HostLinePayload.class).stream().anyMatch(line -> line.text().contains(party)),
                    "the rival does not know who took the Boss");
            helper.assertTrue(hall.opensItsGates(), "the gate is closed");
            command(mate, "party leave");
            command(first, "party leave");
        }).thenSucceed();
    }

    private static Vec3 anotherRoomOfTheArea(CrawlCreature boss) {
        FloorLayout layout = TemplateFloorAdapter.layoutFor(boss.level()).orElseThrow();
        Cell lair = layout.cellAt(boss.getX(), boss.getZ()).orElseThrow();
        CellPos next = layout.cells().stream().filter(cell -> cell.area() == lair.area() && !cell.pos().equals(lair.pos()))
                .map(Cell::pos).min(Comparator.comparingInt(at -> Math.abs(at.x() - lair.pos().x()) + Math.abs(at.z() - lair.pos().z())))
                .orElseThrow();
        return new Vec3(next.originX() + MIDDLE, FloorLayout.FLOOR_Y + 1, next.originZ() + MIDDLE);
    }

    private static long hints(ServerPlayer crawler) {
        return MockCrawlers.received(crawler, HostLinePayload.class).stream().map(HostLinePayload::text)
                .filter(text -> text.contains("Stairwell") && text.contains("map")).count();
    }

    private static long openGates(ServerPlayer crawler) {
        return MockCrawlers.packets(crawler, ClientboundSystemChatPacket.class).stream()
                .filter(packet -> packet.content().getString().contains("A gate has opened")).count();
    }

    private static void command(ServerPlayer crawler, String command) {
        crawler.level().getServer().getCommands().performPrefixedCommand(crawler.createCommandSourceStack(), command);
    }

    private static List<Integer> experience(ServerPlayer crawler) {
        CharacterSheet sheet = MockCrawlers.received(crawler, CharacterSheetPayload.class).getLast().sheet().orElseThrow();
        return List.of(sheet.level(), sheet.experience());
    }

    private static boolean mapped(ServerPlayer crawler, int x, int z) {
        return MockCrawlers.received(crawler, RevealMapPayload.class).stream().flatMap(payload -> payload.spans().stream())
                .anyMatch(span -> span.z() == z && span.fromX() <= x && x <= span.toX());
    }

    private static int carried(ServerPlayer crawler, String ending) {
        return crawler.getInventory().getNonEquipmentItems().stream()
                .filter(stack -> BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath().endsWith(ending))
                .mapToInt(ItemStack::getCount).sum();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void aBossThatVanishedComesBack(GameTestHelper helper) {
        Hall hall = Hall.enter(helper);
        AtomicReference<CrawlCreature> vanished = new AtomicReference<>();
        hall.fighting().thenExecute(() -> {
            vanished.set(hall.boss());
            hall.found().set(null);
            vanished.get().discard();
        }).thenWaitUntil(() -> {
            hall.waitInTheLairOf(vanished.get());
            hall.look();
            helper.assertTrue(hall.boss() != null && hall.boss() != vanished.get(),
                    "no Boss came back to " + vanished.get().position() + ", the Crawler is at " + hall.crawler().position());
        }).thenWaitUntil(hall::beatWhenItFights)
                .thenExecute(() -> helper.assertTrue(hall.opensItsGates(), "a gate behind the Boss is still closed"))
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void aVisitElsewhereDoesNotFreezeTheFight(GameTestHelper helper) {
        Hall hall = Hall.enter(helper);
        AtomicReference<Vec3> beside = new AtomicReference<>();
        hall.fighting().thenExecute(() -> {
            hall.boss().setHealth(hall.boss().getMaxHealth() * 0.7F);
            beside.set(hall.crawler().position());
            travel(hall, 2, new Vec3(8, 100, 8));
        }).thenIdle(200).thenExecute(() -> {
            hall.found().set(null);
            travel(hall, 1, beside.get());
        }).thenWaitUntil(() -> {
            hall.look();
            helper.assertTrue(hall.boss() != null, "no Boss found");
        }).thenIdle(20).thenExecute(() -> {
            helper.assertValueEqual(hall.boss().getHealth(), hall.boss().getMaxHealth(), "health");
        }).thenSucceed();
    }

    private static void travel(Hall hall, int floor, Vec3 at) {
        hall.crawler().teleportTo(hall.helper().getLevel().getServer().getLevel(Floors.key(floor)), at.x, at.y, at.z, Set.of(), 0, 0, false);
        MockCrawlers.arrive(hall.crawler());
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void theBossBarGoesWithWhoeverLeavesTheBossBehind(GameTestHelper helper) {
        Hall hall = Hall.enter(helper);
        PlayerList list = helper.getLevel().getServer().getPlayerList();
        int near = list.getSimulationDistance();
        int far = list.getViewDistance();
        hall.fighting().thenWaitUntil(() -> helper.assertValueEqual(bars(hall), 1, "Boss bars"))
                .thenExecute(() -> {
                    list.setViewDistance(12);
                    list.setSimulationDistance(5);
                })
                .thenIdle(40)
                .thenExecute(() -> hall.crawler().teleportTo(hall.boss().getX() + 128, hall.boss().getY(), hall.boss().getZ()))
                .thenIdle(200)
                .thenExecute(() -> {
                    list.setViewDistance(far);
                    list.setSimulationDistance(near);
                    helper.assertFalse(hall.boss().isRemoved(), "the Boss is not loaded");
                    helper.assertValueEqual(bars(hall), 0, "Boss bars far away");
                })
                .thenSucceed();
    }

    private static int bars(Hall hall) {
        return MockCrawlers.bars(hall.crawler(), hall.boss().getUUID()::equals);
    }
}
