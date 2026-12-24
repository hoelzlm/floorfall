package dev.crawlmode.engine.rail;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntUnaryOperator;
import java.util.stream.IntStream;

public record Express(List<Integer> lanes, int notice, int gap) {
    public static final int PASSES = 20;

    public static Express of(int width, int runs, int notice, int gap, IntUnaryOperator random) {
        List<Integer> lanes = new ArrayList<>();
        for (int run = 0; run < runs; run++) {
            int next = random.applyAsInt(run == 0 ? width : width - 1);
            lanes.add(run > 0 && next >= lanes.getLast() ? next + 1 : next);
        }
        return new Express(List.copyOf(lanes), notice, gap);
    }

    public int departsAt(int run) {
        return notice + run * gap;
    }

    public int showsAt(int run) {
        return departsAt(run) - notice;
    }

    public List<Integer> dangerousAt(int tick) {
        return IntStream.range(0, lanes.size()).filter(run -> tick >= showsAt(run) && tick < departsAt(run) + PASSES)
                .mapToObj(lanes::get).toList();
    }
}
