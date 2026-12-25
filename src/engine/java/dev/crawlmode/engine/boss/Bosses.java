package dev.crawlmode.engine.boss;

import dev.crawlmode.engine.LootTier;
import dev.crawlmode.engine.content.DataFile;
import dev.crawlmode.engine.content.DataFormatException;
import dev.crawlmode.engine.faction.Ability;
import dev.crawlmode.engine.faction.Faction;
import dev.crawlmode.engine.faction.Factions;
import dev.crawlmode.engine.faction.GearSlot;
import dev.crawlmode.engine.faction.OptionLine;
import dev.crawlmode.engine.floorgen.FloorFile;
import dev.crawlmode.engine.floorgen.FloorSpec;
import java.io.Reader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

public final class Bosses {
    public static final String MOB_TAG = "crawlmode_boss:";
    public static final String RANK_KEY = "boss";
    public static final int SHORTEST_SIGNATURE_WINDUP = 20;
    public static final LootTier LEAST_TIER = LootTier.GOLD;
    private static final int FEWEST_PHASES = 2;
    private static final Set<String> BOSS_OPTIONS = Set.of("entity", "name", "health", "damage", "tier", "reveals", "bar",
            "signature", "mainhand", "offhand", "head", "chest", "legs", "feet");
    private static final Set<String> PHASE_OPTIONS = Set.of("from", "ability", "summon", "guarded", "pace");

    private final Map<String, BossDef> byFaction;

    private Bosses(Map<String, BossDef> byFaction) {
        this.byFaction = byFaction;
    }

    public static Bosses shipped(Factions factions) {
        return load(FloorFile.BOSSES.ofEveryFloor(), factions);
    }

    public static Bosses load(Reader reader, Factions factions) {
        return load(List.of(DataFile.of("bosses", reader)), factions);
    }

    private static Bosses load(List<DataFile> files, Factions factions) {
        Map<String, BossDef> defs = new LinkedHashMap<>();
        files.forEach(file -> file.forEachLine(line -> parseLine(OptionLine.parse(line), factions, defs)));
        requireABossPerFaction(defs, factions);
        defs.values().forEach(Bosses::requirePhases);
        requireOwnSignatures(List.copyOf(defs.values()), factions);
        return new Bosses(Collections.unmodifiableMap(defs));
    }

    private static void parseLine(OptionLine line, Factions factions, Map<String, BossDef> defs) {
        if (line.tokens().size() < 2) {
            throw new DataFormatException("expected 'boss', 'phase' or 'trophy' and a faction");
        }
        String factionId = line.tokens().get(1);
        if (factions.faction(factionId) == null) {
            throw new DataFormatException("unknown faction '" + factionId + "'");
        }
        switch (line.tokens().getFirst()) {
            case "boss" -> {
                if (defs.putIfAbsent(factionId, parseBoss(factionId, line, factions)) != null) {
                    throw new DataFormatException("duplicate boss for '" + factionId + "'");
                }
            }
            case "phase" -> {
                BossDef boss = defs.get(factionId);
                if (boss == null) {
                    throw new DataFormatException("a phase of '" + factionId + "' needs its 'boss' line above");
                }
                defs.put(factionId, withPhase(boss, parsePhase(line, factions)));
            }
            case "trophy" -> {
                BossDef boss = defs.get(factionId);
                if (boss == null) {
                    throw new DataFormatException("a trophy of '" + factionId + "' needs its 'boss' line above");
                }
                defs.put(factionId, withTrophy(boss, line.tokens()));
            }
            default -> throw new DataFormatException("unknown line type '" + line.tokens().getFirst() + "'");
        }
    }

    private static BossDef parseBoss(String factionId, OptionLine line, Factions factions) {
        OptionLine.Options options = line.optionsFrom(2);
        options.allowOnly(BOSS_OPTIONS);
        LootTier tier;
        try {
            tier = LootTier.valueOf(options.text("tier").toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new DataFormatException("unknown tier '" + options.text("tier") + "'");
        }
        if (tier.compareTo(LEAST_TIER) < 0) {
            throw new DataFormatException("a boss rewards a " + LEAST_TIER.key() + " Loot Box or better");
        }
        Map<GearSlot, String> gear = new EnumMap<>(GearSlot.class);
        for (GearSlot slot : GearSlot.values()) {
            if (options.has(slot.key())) {
                gear.put(slot, options.id(slot.key()));
            }
        }
        Ability signature = ability(options.text("signature"), factions);
        if (signature.windup() < SHORTEST_SIGNATURE_WINDUP) {
            throw new DataFormatException("the signature attack " + signature.id() + " must be shown for at least "
                    + SHORTEST_SIGNATURE_WINDUP + " ticks");
        }
        return new BossDef(factionId, options.id("entity"), options.text("name"), options.count("health"), options.count("damage"),
                tier, options.has("reveals") && options.flag("reveals"), BossBar.parse(options.text("bar")), signature, List.of(),
                Map.copyOf(gear), List.of());
    }

    private static BossPhase parsePhase(OptionLine line, Factions factions) {
        OptionLine.Options options = line.optionsFrom(2);
        options.allowOnly(PHASE_OPTIONS);
        for (String summoned : options.all("summon")) {
            if (factions.offshoot(summoned).isEmpty()) {
                throw new DataFormatException("unknown offshoot '" + summoned + "'");
            }
        }
        List<Ability> attacks = options.all("ability").stream().map(id -> ability(id, factions)).toList();
        if (attacks.isEmpty()) {
            throw new DataFormatException("a phase needs at least one 'ability'");
        }
        int from = options.count("from");
        if (from > 100) {
            throw new DataFormatException("from must be a percentage from 1 to 100");
        }
        return new BossPhase(from / 100.0, attacks, options.all("summon"), options.has("guarded") && options.flag("guarded"),
                options.has("pace") ? options.count("pace") / 100.0 : 1);
    }

    private static Ability ability(String id, Factions factions) {
        return factions.ability(id).orElseThrow(() -> new DataFormatException("unknown ability '" + id + "'"));
    }

    private static BossDef withPhase(BossDef boss, BossPhase phase) {
        List<BossPhase> phases = new ArrayList<>(boss.phases());
        phases.add(phase);
        return new BossDef(boss.factionId(), boss.entity(), boss.name(), boss.health(), boss.damage(), boss.tier(),
                boss.revealsStairwell(), boss.bar(), boss.signature(), List.copyOf(phases), boss.gear(), boss.trophies());
    }

    private static BossDef withTrophy(BossDef boss, List<String> tokens) {
        if (tokens.size() != 3) {
            throw new DataFormatException("expected 'trophy <faction> <item>'");
        }
        String item = tokens.get(2);
        if (boss.trophies().contains(item)) {
            throw new DataFormatException("'" + item + "' is a trophy already");
        }
        List<String> trophies = Stream.concat(boss.trophies().stream(), Stream.of(item)).toList();
        return new BossDef(boss.factionId(), boss.entity(), boss.name(), boss.health(), boss.damage(), boss.tier(),
                boss.revealsStairwell(), boss.bar(), boss.signature(), boss.phases(), boss.gear(), trophies);
    }

    private static void requirePhases(BossDef boss) {
        List<BossPhase> phases = boss.phases();
        if (phases.size() < FEWEST_PHASES) {
            throw new DataFormatException(boss.factionId() + ": a boss needs at least " + FEWEST_PHASES + " phases");
        }
        if (phases.getFirst().from() != 1 || !phases.getFirst().summons().isEmpty()) {
            throw new DataFormatException(boss.factionId() + ": the first phase starts from=100 and summons nobody");
        }
        for (int i = 1; i < phases.size(); i++) {
            if (phases.get(i).from() >= phases.get(i - 1).from()) {
                throw new DataFormatException(boss.factionId() + ": each phase must start at less health than the one before");
            }
        }
        if (phases.stream().noneMatch(phase -> phase.attacks().contains(boss.signature()))) {
            throw new DataFormatException(boss.factionId() + ": no phase uses the signature attack " + boss.signature().id());
        }
    }

    private static void requireOwnSignatures(List<BossDef> bosses, Factions factions) {
        for (BossDef boss : bosses) {
            for (BossDef other : bosses) {
                if (boss == other || !areCompared(floorOf(boss, factions), floorOf(other, factions))) {
                    continue;
                }
                if (boss.signature().kind() == other.signature().kind()) {
                    throw new DataFormatException(boss.factionId() + ": shares its signature attack with " + other.factionId());
                }
                boolean quotes = floorOf(other, factions) < floorOf(boss, factions);
                if (boss.phases().stream().limit(quotes ? 1 : boss.phases().size()).flatMap(phase -> phase.attacks().stream())
                        .anyMatch(attack -> attack.kind() == other.signature().kind())) {
                    throw new DataFormatException(boss.factionId() + ": uses the signature attack of " + other.factionId());
                }
            }
        }
    }

    private static int floorOf(BossDef boss, Factions factions) {
        return factions.faction(boss.factionId()).floor();
    }

    private static boolean areCompared(int floor, int other) {
        return floor == other || !borrows(floor) && !borrows(other);
    }

    private static boolean borrows(int floor) {
        return FloorSpec.forFloor(floor).filter(FloorSpec::borrowed).isPresent();
    }

    private static void requireABossPerFaction(Map<String, BossDef> defs, Factions factions) {
        for (int floor : factions.all().stream().map(Faction::floor).distinct().toList()) {
            List<Faction> onFloor = factions.forFloor(floor);
            onFloor.stream().filter(faction -> !defs.containsKey(faction.id())).findFirst().ifPresent(faction -> {
                throw new DataFormatException(faction.id() + ": missing boss");
            });
            long revealing = onFloor.stream().filter(faction -> defs.get(faction.id()).revealsStairwell()).count();
            if (revealing == 0) {
                throw new DataFormatException("floor " + floor + ": at least one boss must reveal a Stairwell");
            }
            if (revealing * 2 >= onFloor.size()) {
                throw new DataFormatException("floor " + floor + ": most bosses must not reveal a Stairwell");
            }
        }
    }

    public List<BossDef> all() {
        return List.copyOf(byFaction.values());
    }

    public BossDef of(String factionId) {
        return byFaction.get(factionId);
    }
}
