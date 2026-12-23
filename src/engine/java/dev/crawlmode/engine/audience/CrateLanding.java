package dev.crawlmode.engine.audience;

import dev.crawlmode.engine.floorgen.CellPos;
import dev.crawlmode.engine.floorgen.FloorLayout;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.IntUnaryOperator;

public record CrateLanding(int fewestSteps, int mostSteps, int leastHeight, int mostHeight) {
    private static final int[][] SIDES = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
    private static final int BELOW_A_JUMP = 4;

    public interface Ground {
        boolean isSolid(int x, int y, int z);

        boolean isFree(int x, int y, int z);
    }

    public record Spot(int x, int y, int z, int fall) {}

    private record Step(int x, int y, int z, int count) {}

    private record Place(int x, int y, int z) {}

    public Optional<Spot> choose(FloorLayout layout, Set<CellPos> bossCells, Ground ground, int x, int y, int z,
            IntUnaryOperator pick) {
        List<Spot> spots = new ArrayList<>();
        for (Step step : walkFrom(ground, x, y, z)) {
            int height = height(ground, step);
            if (step.count() >= fewestSteps && height >= leastHeight && welcomes(layout, bossCells, step)) {
                spots.add(new Spot(step.x(), step.y(), step.z(), height - 1));
            }
        }
        return spots.isEmpty() ? Optional.empty() : Optional.of(spots.get(pick.applyAsInt(spots.size())));
    }

    private static boolean welcomes(FloorLayout layout, Set<CellPos> bossCells, Step step) {
        CellPos cell = CellPos.containing(step.x(), step.z());
        return layout.cell(cell).isPresent() && !bossCells.contains(cell)
                && layout.stairwells().stream().noneMatch(well -> well.cell().equals(cell));
    }

    private int height(Ground ground, Step step) {
        int height = 0;
        while (height < mostHeight && ground.isFree(step.x(), step.y() + height, step.z())) {
            height++;
        }
        return height;
    }

    private List<Step> walkFrom(Ground ground, int x, int y, int z) {
        List<Step> walked = new ArrayList<>();
        Deque<Step> next = new ArrayDeque<>();
        Set<Place> seen = new HashSet<>();
        for (int down = 0; down < BELOW_A_JUMP && next.isEmpty(); down++) {
            if (canStand(ground, x, y - down, z)) {
                next.add(new Step(x, y - down, z, 0));
            }
        }
        while (!next.isEmpty()) {
            Step step = next.remove();
            if (!seen.add(new Place(step.x(), step.y(), step.z()))) {
                continue;
            }
            walked.add(step);
            if (step.count() < mostSteps) {
                for (int[] side : SIDES) {
                    stepTo(ground, step, side).ifPresent(next::add);
                }
            }
        }
        return walked;
    }

    private static Optional<Step> stepTo(Ground ground, Step from, int[] side) {
        int x = from.x() + side[0];
        int z = from.z() + side[1];
        for (int up = 1; up >= -1; up--) {
            int y = from.y() + up;
            boolean unhindered = up <= 0 ? ground.isFree(x, from.y() + 1, z) : ground.isFree(from.x(), y + 1, from.z());
            if (unhindered && canStand(ground, x, y, z)) {
                return Optional.of(new Step(x, y, z, from.count() + 1));
            }
        }
        return Optional.empty();
    }

    private static boolean canStand(Ground ground, int x, int y, int z) {
        return ground.isSolid(x, y - 1, z) && ground.isFree(x, y, z) && ground.isFree(x, y + 1, z);
    }
}
