package dev.crawlmode.calling;

import java.util.ArrayList;
import java.util.List;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

final class Later {
    private record Act(int atTick, Runnable act) {}

    private final List<Act> waiting = new ArrayList<>();
    private int now;

    Later() {
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event) -> tick());
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> waiting.clear());
    }

    void in(int ticks, Runnable act) {
        waiting.add(new Act(now + ticks, act));
    }

    private void tick() {
        now++;
        List<Act> due = waiting.stream().filter(act -> act.atTick() <= now).toList();
        waiting.removeAll(due);
        due.forEach(act -> act.act().run());
    }
}
