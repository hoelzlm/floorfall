package dev.crawlmode.gametest;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.crawlmode.backlot.SetChanges;
import dev.crawlmode.engine.backlot.SetChange;
import dev.crawlmode.engine.floorgen.Cell;
import dev.crawlmode.engine.floorgen.CellPos;
import dev.crawlmode.engine.floorgen.FloorLayout;
import dev.crawlmode.engine.floorgen.FloorSpec;
import dev.crawlmode.engine.floorgen.FloorTemplate;
import dev.crawlmode.engine.floorgen.Side;
import dev.crawlmode.engine.floorgen.TemplateLibrary;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

final class SetChangeGameTests {
    private static final int LONG = 1200;
    private static final int WRITE = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SKIP_ON_PLACE;
    private static final BlockState OWN = Blocks.COBBLESTONE.defaultBlockState();

    private SetChangeGameTests() {}

    private record Stage(FloorArena arena, FloorTemplate first, CellPos pos, SetChanges changes) {
        static Stage build(GameTestHelper helper) {
            FloorArena arena = FloorArena.enter(helper);
            CellPos pos = CellPos.containing(arena.origin().getX(), arena.origin().getZ());
            FloorTemplate first = TemplateLibrary.shipped(FloorSpec.forFloor(8).orElseThrow()).rooms().stream()
                    .filter(room -> room.otherScene().isPresent()).findFirst().orElseThrow();
            Cell cell = new Cell(pos, 0, EnumSet.allOf(Side.class), first);
            Stage stage = new Stage(arena, first, pos, new SetChanges(List.of(cell), Set.of(), Stage::state));
            stage.first.changing().forEach(at -> arena.level().setBlock(stage.at(at), stage.of(first, at), WRITE));
            helper.onEachTick(() -> stage.changes.tick(arena.level()));
            return stage;
        }

        static BlockState state(String id) {
            try {
                return BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK, id, false).blockState();
            } catch (CommandSyntaxException e) {
                throw new IllegalArgumentException(id, e);
            }
        }

        BlockPos at(FloorTemplate.Marker at) {
            return new BlockPos(pos.originX() + at.x(), FloorLayout.FLOOR_Y + at.y(), pos.originZ() + at.z());
        }

        BlockState of(FloorTemplate scene, FloorTemplate.Marker at) {
            return scene.blockAt(at.x(), at.y(), at.z(), Set.of()).map(block -> state(block.blockId())).orElse(Blocks.AIR.defaultBlockState());
        }

        FloorTemplate second() {
            return first.otherScene().orElseThrow();
        }

        long wrong(FloorTemplate scene) {
            return first.changing().stream().filter(at -> !arena.level().getBlockState(at(at)).equals(of(scene, at))).count();
        }

        FloorTemplate.Marker filledLater() {
            return first.changing().stream().filter(at -> at.y() == 1 && of(first, at).isAir() && !of(second(), at).isAir()).findFirst().orElseThrow();
        }
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void aStageChangesItsSceneAfterTheNoticeAndNotBefore(GameTestHelper helper) {
        Stage stage = Stage.build(helper);
        helper.startSequence().thenExecute(() -> stage.changes.call(stage.pos)).thenIdle(SetChange.NOTICE - 5)
                .thenExecute(() -> helper.assertValueEqual(stage.wrong(stage.first), 0L, "places changed without notice"))
                .thenWaitUntil(() -> helper.assertValueEqual(stage.wrong(stage.second()), 0L, "places of the old scene"))
                .thenExecuteAfter(5, () -> stage.changes.call(stage.pos))
                .thenWaitUntil(() -> helper.assertValueEqual(stage.wrong(stage.first), 0L, "places not changed back"))
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void noSceneryIsSetIntoWhoeverStandsInItsWay(GameTestHelper helper) {
        Stage stage = Stage.build(helper);
        BlockPos spot = stage.at(stage.filledLater());
        stage.arena.crawler().setNoGravity(true);
        helper.onEachTick(() -> {
            if (stage.arena.crawler().getY() < stage.arena.origin().getY() - 1) {
                AABB body = stage.arena.crawler().getBoundingBox().deflate(0.05);
                helper.assertTrue(stage.arena.level().noBlockCollision(stage.arena.crawler(), body), "scenery in a Crawler");
            }
        });
        helper.startSequence().thenExecute(() -> {
            stage.arena.crawler().teleportTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5);
            stage.changes.call(stage.pos);
        }).thenIdle(2 * SetChange.NOTICE).thenExecute(() -> {
            helper.assertTrue(stage.arena.level().getBlockState(spot).isAir(), "it did not wait");
            stage.arena.crawler().teleportTo(spot.getX() + 0.5, stage.arena.origin().getY() + 1, spot.getZ() + 0.5);
        }).thenWaitUntil(() -> helper.assertValueEqual(stage.wrong(stage.second()), 0L, "places of the old scene")).thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void aBlockOfACrawlerIsTheirOwnAndMakesWayForTheScenery(GameTestHelper helper) {
        Stage stage = Stage.build(helper);
        BlockPos spot = stage.at(stage.filledLater());
        stage.arena.level().setBlockAndUpdate(spot, OWN);
        helper.assertFalse(stage.changes.isScenery(stage.arena.level(), spot), "a Crawler may not break their own block");
        helper.startSequence().thenExecute(() -> stage.changes.call(stage.pos))
                .thenWaitUntil(() -> helper.assertValueEqual(stage.wrong(stage.second()), 0L, "places of the old scene"))
                .thenExecute(() -> helper.assertTrue(stage.changes.isScenery(stage.arena.level(), spot), "the scenery may be broken"))
                .thenSucceed();
    }
}
