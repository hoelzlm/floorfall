package dev.crawlmode.engine.npc;

import dev.crawlmode.engine.content.DataFile;
import dev.crawlmode.engine.content.DataFormatException;
import dev.crawlmode.engine.faction.OptionLine;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class Npcs {
    public static final String RESOURCE = "/data/crawlmode/npc/npcs.txt";

    private final Map<String, Npc> byId;

    private Npcs(Map<String, Npc> byId) {
        this.byId = Collections.unmodifiableMap(byId);
    }

    public static Npcs shipped() {
        return load(DataFile.read(RESOURCE));
    }

    public static Npcs load(DataFile file) {
        Map<String, Npc> byId = new LinkedHashMap<>();
        file.forEachLine(line -> {
            Npc npc = Npc.parse(OptionLine.parse(line));
            if (byId.putIfAbsent(npc.id(), npc) != null) {
                throw new DataFormatException("duplicate npc '" + npc.id() + "'");
            }
        });
        Npcs npcs = new Npcs(byId);
        if (npcs.at(Npc.Role.GUIDE, Npc.Place.SAFE_ROOM).size() != 1) {
            throw new DataFormatException(file.path() + ": the Safe Room needs exactly one guide");
        }
        if (npcs.at(Npc.Role.TRADER, Npc.Place.SAFE_ROOM).size() != 1) {
            throw new DataFormatException(file.path() + ": the Safe Room needs exactly one trader");
        }
        if (npcs.villageTraders().isEmpty()) {
            throw new DataFormatException(file.path() + ": the villages need a trader (at=village)");
        }
        return npcs;
    }

    private List<Npc> at(Npc.Role role, Npc.Place place) {
        return byId.values().stream().filter(npc -> npc.role() == role && npc.place() == place).toList();
    }

    public Collection<Npc> all() {
        return byId.values();
    }

    public Optional<Npc> npc(String id) {
        return Optional.ofNullable(byId.get(id));
    }

    public Npc guide() {
        return at(Npc.Role.GUIDE, Npc.Place.SAFE_ROOM).getFirst();
    }

    public Npc safeRoomTrader() {
        return at(Npc.Role.TRADER, Npc.Place.SAFE_ROOM).getFirst();
    }

    public List<Npc> villageTraders() {
        return at(Npc.Role.TRADER, Npc.Place.VILLAGE);
    }
}
