package dev.crawlmode.engine.floorgen;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.crawlmode.engine.faction.Faction;
import dev.crawlmode.engine.faction.Factions;
import dev.crawlmode.engine.faction.MobDef;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class BorrowedFloorsTest {
    private static final Factions FACTIONS = Factions.shipped();

    private static Set<String> creatures(FloorSpec spec) {
        return FACTIONS.forFloor(spec.floor()).stream().map(Faction::mobs).flatMap(mobs -> mobs.values().stream())
                .map(MobDef::entity).collect(Collectors.toSet());
    }

    private static Set<String> templates(FloorSpec spec) {
        return Stream.of(FloorFile.TEMPLATES.of(spec).text().split("---")).map(BorrowedFloorsTest::withoutName)
                .filter(template -> !template.isBlank()).collect(Collectors.toSet());
    }

    private static String withoutName(String template) {
        return template.lines().filter(line -> !line.isBlank() && !line.startsWith("//") && !line.startsWith("name "))
                .collect(Collectors.joining("\n"));
    }

    private static boolean share(Set<String> one, Set<String> other) {
        return one.stream().anyMatch(other::contains);
    }

    private static boolean borrows(FloorSpec spec) {
        return FloorSpec.ALL.stream().filter(other -> other.floor() < spec.floor())
                .anyMatch(other -> share(creatures(spec), creatures(other)) || share(templates(spec), templates(other)));
    }

    @Test
    void theFloorsMarkedAsBorrowedAreExactlyThoseThatStillBorrow() {
        List<Integer> marked = FloorSpec.ALL.stream().filter(FloorSpec::borrowed).map(FloorSpec::floor).toList();

        assertEquals(FloorSpec.ALL.stream().filter(BorrowedFloorsTest::borrows).map(FloorSpec::floor).toList(), marked);
    }
}
