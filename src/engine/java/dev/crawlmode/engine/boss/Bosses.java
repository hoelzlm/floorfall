package dev.crawlmode.engine.boss;

import dev.crawlmode.engine.LootTier;
import dev.crawlmode.engine.content.DataFile;
import dev.crawlmode.engine.content.DataFormatException;
import dev.crawlmode.engine.faction.Ability;
import dev.crawlmode.engine.faction.AbilityKind;
import dev.crawlmode.engine.faction.Domain;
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
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public final class Bosses {
    public static final String MOB_TAG = "crawlmode_boss:";
    public static final String RANK_KEY = BossKind.FACTION.payKey();
    public static final String PAY_TAG = "crawlmode_pays:";
    public static final int SHORTEST_SIGNATURE_WINDUP = 20;
    public static final LootTier LEAST_TIER = LootTier.GOLD;
    private static final int FEWEST_PHASES = 2;
    private static final int FEWEST_PHASES_OF_AN_AREA_BOSS = 3;
    private static final String TAKEN_BY_THE_TRIGGER = "area";
    private static final Set<String> BOSS_OPTIONS = Set.of("entity", "name", "health", "damage", "tier", "reveals", "bar",
            "signature", "mainhand", "offhand", "head", "chest", "legs", "feet");
    private static final Set<String> PHASE_OPTIONS = Set.of("from", "ability", "summon", "guarded", "pace");

    private final Map<String, BossDef> byId;
    private final Map<Integer, List<Domain>> domains;

    private Bosses(Map<String, BossDef> byId, Map<Integer, List<Domain>> domains) {
        this.byId = byId;
        this.domains = domains;
    }

    public static Bosses shipped(Factions factions) {
        for (FloorSpec spec : FloorSpec.ALL) {
            FloorFile.BOSSES.of(spec).forEachLine(line -> {
                OptionLine parsed = OptionLine.parse(line);
                if (parsed.tokens().getFirst().equals(Domain.KEYWORD) && Domain.parse(parsed).factions().stream()
                        .anyMatch(id -> factions.faction(id) == null || factions.faction(id).floor() != spec.floor())) {
                    throw new DataFormatException("a Domain in this folder rules Factions of floor=" + spec.floor());
                }
            });
        }
        return load(FloorFile.BOSSES.ofEveryFloor(), factions);
    }

    public static Bosses load(Reader reader, Factions factions) {
        return load(List.of(DataFile.of("bosses", reader)), factions);
    }

    private static Bosses load(List<DataFile> files, Factions factions) {
        Map<String, BossDef> defs = new LinkedHashMap<>();
        Map<String, Domain> domains = new LinkedHashMap<>();
        files.forEach(file -> file.forEachLine(line -> parseLine(OptionLine.parse(line), factions, domains, defs)));
        Map<Integer, List<Domain>> perFloor = domains.values().stream()
                .collect(Collectors.groupingBy(domain -> factions.faction(domain.factions().getFirst()).floor(),
                        LinkedHashMap::new, Collectors.toList()));
        requireABossPerFaction(defs, factions);
        requireEveryFactionInOneDomain(perFloor, factions);
        for (Domain domain : domains.values()) {
            if (!defs.containsKey(domain.id())) {
                throw new DataFormatException(domain.id() + ": missing boss");
            }
        }
        defs.values().forEach(Bosses::requirePhases);
        requireOwnSignatures(defs.values().stream().filter(boss -> boss.kind() == BossKind.FACTION).toList(), factions);
        defs.values().stream().filter(boss -> boss.kind() == BossKind.AREA)
                .forEach(boss -> requireToRuleItsDomain(boss, defs, factions));
        return new Bosses(Collections.unmodifiableMap(defs), perFloor);
    }

    private static void parseLine(OptionLine line, Factions factions, Map<String, Domain> domains, Map<String, BossDef> defs) {
        if (line.tokens().size() < 2) {
            throw new DataFormatException("expected 'domain', 'boss', 'phase' or 'trophy' and a faction or domain");
        }
        String id = line.tokens().get(1);
        if (line.tokens().getFirst().equals(Domain.KEYWORD)) {
            addDomain(Domain.parse(line), factions, domains);
            return;
        }
        if (factions.faction(id) == null && !domains.containsKey(id)) {
            throw new DataFormatException("unknown faction or domain '" + id + "'");
        }
        switch (line.tokens().getFirst()) {
            case "boss" -> {
                if (defs.putIfAbsent(id, parseBoss(id, line, factions, Optional.ofNullable(domains.get(id)))) != null) {
                    throw new DataFormatException("duplicate boss for '" + id + "'");
                }
            }
            case "phase" -> {
                BossDef boss = defs.get(id);
                if (boss == null) {
                    throw new DataFormatException("a phase of '" + id + "' needs its 'boss' line above");
                }
                defs.put(id, withPhase(boss, parsePhase(line, factions)));
            }
            case "trophy" -> {
                BossDef boss = defs.get(id);
                if (boss == null) {
                    throw new DataFormatException("a trophy of '" + id + "' needs its 'boss' line above");
                }
                defs.put(id, withTrophy(boss, line.tokens()));
            }
            default -> throw new DataFormatException("unknown line type '" + line.tokens().getFirst() + "'");
        }
    }

    private static void addDomain(Domain domain, Factions factions, Map<String, Domain> domains) {
        if (factions.faction(domain.id()) != null || domain.id().equals(TAKEN_BY_THE_TRIGGER)) {
            throw new DataFormatException("a Domain needs an id of its own, not '" + domain.id() + "'");
        }
        domain.factions().stream().filter(id -> factions.faction(id) == null).findFirst().ifPresent(unknown -> {
            throw new DataFormatException(domain.id() + ": unknown faction '" + unknown + "'");
        });
        if (domain.factions().stream().map(id -> factions.faction(id).floor()).distinct().count() > 1) {
            throw new DataFormatException(domain.id() + ": the Factions of a Domain stand on one Floor");
        }
        if (domains.putIfAbsent(domain.id(), domain) != null) {
            throw new DataFormatException("duplicate domain '" + domain.id() + "'");
        }
    }

    private static void requireEveryFactionInOneDomain(Map<Integer, List<Domain>> perFloor, Factions factions) {
        perFloor.forEach((floor, domains) -> {
            for (Faction faction : factions.forFloor(floor)) {
                long ruled = domains.stream().filter(domain -> domain.factions().contains(faction.id())).count();
                if (ruled != 1) {
                    throw new DataFormatException(faction.id() + ": belongs to " + ruled + " Domains instead of exactly one");
                }
            }
        });
    }

    private static void requireToRuleItsDomain(BossDef boss, Map<String, BossDef> defs, Factions factions) {
        if (boss.phases().size() < FEWEST_PHASES_OF_AN_AREA_BOSS) {
            throw new DataFormatException(boss.id() + ": an Area Boss needs at least " + FEWEST_PHASES_OF_AN_AREA_BOSS + " phases");
        }
        if (!boss.revealsStairwell()) {
            throw new DataFormatException(boss.id() + ": an Area Boss reveals a Stairwell");
        }
        int floor = floorOf(boss, factions);
        for (Faction faction : factions.forFloor(floor)) {
            if (boss.health() <= defs.get(faction.id()).health()) {
                throw new DataFormatException(boss.id() + ": an Area Boss has more health than " + faction.id());
            }
        }
        List<BossDef> vassals = boss.factions().stream().map(defs::get).toList();
        for (BossDef vassal : vassals) {
            if (boss.tier().compareTo(vassal.tier()) < 0) {
                throw new DataFormatException(boss.id() + ": its tier is below that of " + vassal.id());
            }
        }
        Set<AbilityKind> taught = vassals.stream().map(vassal -> vassal.signature().kind()).collect(Collectors.toSet());
        Set<AbilityKind> used = boss.phases().stream().flatMap(phase -> phase.attacks().stream()).map(Ability::kind)
                .collect(Collectors.toSet());
        if (!taught.contains(boss.signature().kind())
                || used.stream().anyMatch(kind -> kind.isSignature() && !taught.contains(kind))) {
            throw new DataFormatException(boss.id() + ": uses only the signature attacks of its vassals");
        }
        for (BossDef vassal : vassals) {
            if (!used.contains(vassal.signature().kind())) {
                throw new DataFormatException(boss.id() + ": never uses the signature attack of " + vassal.id());
            }
        }
    }

    private static BossDef parseBoss(String id, OptionLine line, Factions factions, Optional<Domain> domain) {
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
        return new BossDef(id, options.id("entity"), options.text("name"), options.count("health"), options.count("damage"),
                tier, options.has("reveals") && options.flag("reveals"), BossBar.parse(options.text("bar")), signature, List.of(),
                Map.copyOf(gear), List.of(), domain.isPresent() ? BossKind.AREA : BossKind.FACTION,
                domain.map(Domain::factions).orElse(List.of(id)));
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
        return new BossDef(boss.id(), boss.entity(), boss.name(), boss.health(), boss.damage(), boss.tier(),
                boss.revealsStairwell(), boss.bar(), boss.signature(), List.copyOf(phases), boss.gear(), boss.trophies(),
                boss.kind(), boss.factions());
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
        return new BossDef(boss.id(), boss.entity(), boss.name(), boss.health(), boss.damage(), boss.tier(),
                boss.revealsStairwell(), boss.bar(), boss.signature(), boss.phases(), boss.gear(), trophies, boss.kind(),
                boss.factions());
    }

    private static void requirePhases(BossDef boss) {
        List<BossPhase> phases = boss.phases();
        if (phases.size() < FEWEST_PHASES) {
            throw new DataFormatException(boss.id() + ": a boss needs at least " + FEWEST_PHASES + " phases");
        }
        if (phases.getFirst().from() != 1 || !phases.getFirst().summons().isEmpty()) {
            throw new DataFormatException(boss.id() + ": the first phase starts from=100 and summons nobody");
        }
        for (int i = 1; i < phases.size(); i++) {
            if (phases.get(i).from() >= phases.get(i - 1).from()) {
                throw new DataFormatException(boss.id() + ": each phase must start at less health than the one before");
            }
        }
        if (phases.stream().noneMatch(phase -> phase.attacks().contains(boss.signature()))) {
            throw new DataFormatException(boss.id() + ": no phase uses the signature attack " + boss.signature().id());
        }
    }

    private static void requireOwnSignatures(List<BossDef> bosses, Factions factions) {
        for (BossDef boss : bosses) {
            for (BossDef other : bosses) {
                if (boss == other || !areCompared(floorOf(boss, factions), floorOf(other, factions))) {
                    continue;
                }
                if (boss.signature().kind() == other.signature().kind()) {
                    throw new DataFormatException(boss.id() + ": shares its signature attack with " + other.id());
                }
                boolean quotes = floorOf(other, factions) < floorOf(boss, factions);
                if (boss.phases().stream().limit(quotes ? 1 : boss.phases().size()).flatMap(phase -> phase.attacks().stream())
                        .anyMatch(attack -> attack.kind() == other.signature().kind())) {
                    throw new DataFormatException(boss.id() + ": uses the signature attack of " + other.id());
                }
            }
        }
    }

    private static int floorOf(BossDef boss, Factions factions) {
        return factions.faction(boss.factions().getFirst()).floor();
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

    public static boolean isBossPay(String key) {
        return Stream.of(BossKind.values()).anyMatch(kind -> kind.payKey().equals(key));
    }

    public List<BossDef> all() {
        return List.copyOf(byId.values());
    }

    public BossDef of(String id) {
        return byId.get(id);
    }

    public List<Domain> domainsOn(int floor) {
        return List.copyOf(domains.getOrDefault(floor, List.of()));
    }
}
