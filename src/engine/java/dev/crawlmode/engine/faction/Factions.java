package dev.crawlmode.engine.faction;

import dev.crawlmode.engine.content.DataFile;
import dev.crawlmode.engine.content.DataFormatException;
import dev.crawlmode.engine.floorgen.FloorFile;
import dev.crawlmode.engine.floorgen.FloorSpec;
import java.io.Reader;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public final class Factions {
    public static final String MOB_TAG = "crawlmode_mob";

    public static final int MIN_FACTIONS_PER_FLOOR = 3;

    private static final Set<String> MOB_OPTIONS = Stream.concat(
            Stream.of("entity", "name", "health", "damage", "weight", "ability", "leaves"),
            Stream.of(GearSlot.values()).map(GearSlot::key)).collect(Collectors.toUnmodifiableSet());

    private final Map<String, Faction> byId;
    private final Map<String, Ability> abilities;
    private final Map<String, Offshoot> offshoots;

    private Factions(Map<String, Faction> byId, Map<String, Ability> abilities, Map<String, Offshoot> offshoots) {
        this.byId = byId;
        this.abilities = abilities;
        this.offshoots = offshoots;
    }

    private record Draft(String id, String name, int floor, Map<Rank, MobDef> mobs) {}

    public static Factions shipped() {
        for (FloorSpec spec : FloorSpec.ALL) {
            DataFile file = FloorFile.FACTIONS.of(spec);
            file.forEachLine(line -> {
                OptionLine parsed = OptionLine.parse(line);
                if (parsed.tokens().getFirst().equals("faction") && parsed.optionsFrom(2).count("floor") != spec.floor()) {
                    throw new DataFormatException("a Faction in this folder lives on floor=" + spec.floor());
                }
            });
        }
        Factions factions = load(FloorFile.FACTIONS.ofEveryFloor());
        for (FloorSpec spec : FloorSpec.ALL) {
            if (factions.forFloor(spec.floor()).isEmpty()) {
                throw new DataFormatException(FloorFile.FACTIONS.of(spec).path() + ": no Factions");
            }
        }
        return factions;
    }

    public static Factions load(Reader reader) {
        return load(List.of(DataFile.of("factions", reader)));
    }

    public static Factions load(List<DataFile> files) {
        Map<String, Draft> drafts = new LinkedHashMap<>();
        Map<String, Ability> abilities = new LinkedHashMap<>();
        Map<String, Offshoot> offshoots = new LinkedHashMap<>();
        files.forEach(file -> file.forEachLine(line -> parseLine(OptionLine.parse(line), abilities, offshoots, drafts)));
        Map<String, Faction> result = new LinkedHashMap<>();
        Map<Integer, Integer> perFloor = new LinkedHashMap<>();
        for (Draft d : drafts.values()) {
            for (Rank rank : Rank.values()) {
                if (!d.mobs().containsKey(rank)) {
                    throw new DataFormatException(d.id() + ": missing " + rank.key());
                }
            }
            int g = d.mobs().get(Rank.GRUNT).weight();
            int e = d.mobs().get(Rank.ELITE).weight();
            int s = d.mobs().get(Rank.SHAMAN).weight();
            if (!(g > e && e > s)) {
                throw new DataFormatException(d.id() + ": each rank must be rarer than the one before (weights grunt > elite > shaman)");
            }
            result.put(d.id(), new Faction(d.id(), d.name(), d.floor(), Map.copyOf(d.mobs())));
            perFloor.merge(d.floor(), 1, Integer::sum);
        }
        perFloor.forEach((floor, n) -> {
            if (n < MIN_FACTIONS_PER_FLOOR) {
                throw new DataFormatException("floor " + floor + " needs at least " + MIN_FACTIONS_PER_FLOOR + " factions");
            }
        });
        requireOffshoots(result.values(), abilities.values(), offshoots);
        return new Factions(result, abilities, offshoots);
    }

    private static void requireOffshoots(Collection<Faction> factions, Collection<Ability> abilities, Map<String, Offshoot> known) {
        for (Ability ability : abilities) {
            if (ability.specials().bringsOffshoots() && !known.containsKey(ability.specials().into())) {
                throw new DataFormatException(ability.id() + ": unknown offshoot '" + ability.specials().into() + "'");
            }
        }
        factions.stream().flatMap(faction -> faction.mobs().values().stream()).flatMap(mob -> mob.leaves().stream())
                .filter(left -> !known.containsKey(left)).findFirst().ifPresent(left -> {
                    throw new DataFormatException("unknown offshoot '" + left + "'");
                });
    }

    private static void parseLine(OptionLine line, Map<String, Ability> abilities, Map<String, Offshoot> offshoots,
            Map<String, Draft> drafts) {
        if (line.tokens().size() < 2) {
            throw new DataFormatException("expected 'ability <id> ...', 'offshoot <id> ...', 'faction <id> ...' or 'mob <faction> <rank> ...'");
        }
        String id = line.tokens().get(1);
        switch (line.tokens().get(0)) {
            case "ability" -> {
                if (abilities.putIfAbsent(id, Ability.parse(line)) != null) {
                    throw new DataFormatException("duplicate ability '" + id + "'");
                }
            }
            case "offshoot" -> {
                if (offshoots.putIfAbsent(id, Offshoot.parse(line, abilities, offshoots.keySet())) != null) {
                    throw new DataFormatException("duplicate offshoot '" + id + "'");
                }
            }
            case "faction" -> {
                if (drafts.containsKey(id)) {
                    throw new DataFormatException("duplicate faction '" + id + "'");
                }
                OptionLine.Options options = line.optionsFrom(2);
                options.allowOnly(Set.of("name", "floor"));
                drafts.put(id, new Draft(id, options.text("name"), options.count("floor"), new EnumMap<>(Rank.class)));
            }
            case "mob" -> parseMob(line, abilities, drafts);
            default -> throw new DataFormatException("unknown line type '" + line.tokens().get(0) + "'");
        }
    }

    private static void parseMob(OptionLine line, Map<String, Ability> known, Map<String, Draft> drafts) {
        if (line.tokens().size() < 3) {
            throw new DataFormatException("expected 'mob <faction> <rank> ...'");
        }
        Draft draft = drafts.get(line.tokens().get(1));
        if (draft == null) {
            throw new DataFormatException("unknown faction '" + line.tokens().get(1) + "'");
        }
        Rank rank = Rank.fromKey(line.tokens().get(2));
        if (rank == null) {
            throw new DataFormatException("unknown rank '" + line.tokens().get(2) + "'");
        }
        if (draft.mobs().containsKey(rank)) {
            throw new DataFormatException("duplicate " + rank.key() + " for " + draft.id());
        }
        OptionLine.Options options = line.optionsFrom(3);
        options.allowOnly(MOB_OPTIONS);
        Map<GearSlot, String> gear = new EnumMap<>(GearSlot.class);
        for (GearSlot slot : GearSlot.values()) {
            if (options.has(slot.key())) {
                gear.put(slot, options.id(slot.key()));
            }
        }
        List<Ability> abilities = new ArrayList<>();
        for (String key : options.all("ability")) {
            if (!known.containsKey(key)) {
                throw new DataFormatException("unknown ability '" + key + "', declare it on an 'ability' line above");
            }
            if (known.get(key).kind().isSignature()) {
                throw new DataFormatException("only a boss may use '" + key + "'");
            }
            abilities.add(known.get(key));
        }
        if (rank == Rank.SHAMAN && abilities.isEmpty()) {
            throw new DataFormatException("a shaman needs at least one ability");
        }
        draft.mobs().put(rank, new MobDef(draft.id(), rank, options.id("entity"), options.text("name"),
                options.count("health"), options.count("damage"), options.count("weight"), Map.copyOf(gear),
                List.copyOf(abilities), options.all("leaves")));
    }

    public Optional<Ability> ability(String id) {
        return Optional.ofNullable(abilities.get(id));
    }

    public Collection<Ability> abilities() {
        return abilities.values();
    }

    public Optional<Offshoot> offshoot(String id) {
        return Optional.ofNullable(offshoots.get(id));
    }

    public Collection<Offshoot> offshoots() {
        return offshoots.values();
    }

    public Optional<MobDef> mob(String factionId, String rankKey) {
        return Optional.ofNullable(byId.get(factionId)).map(f -> f.mobs().get(Rank.fromKey(rankKey)));
    }

    public List<Faction> all() {
        return List.copyOf(byId.values());
    }

    public List<Faction> forFloor(int floor) {
        return byId.values().stream().filter(f -> f.floor() == floor).toList();
    }

    public Faction faction(String id) {
        return byId.get(id);
    }
}
