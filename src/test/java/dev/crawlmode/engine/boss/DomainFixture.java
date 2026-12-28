package dev.crawlmode.engine.boss;

import dev.crawlmode.engine.LootTier;
import dev.crawlmode.engine.content.DataFile;
import dev.crawlmode.engine.faction.Domain;
import dev.crawlmode.engine.faction.Domains;
import dev.crawlmode.engine.faction.Faction;
import dev.crawlmode.engine.faction.FactionAreas;
import dev.crawlmode.engine.faction.Factions;
import dev.crawlmode.engine.floorgen.FloorFile;
import dev.crawlmode.engine.floorgen.FloorSpec;
import java.io.StringReader;
import java.util.List;
import java.util.Set;

public final class DomainFixture {
    public static final int SECTIONS = 9;
    public static final String LAB = "lab";
    public static final String WILDS = "wilds";

    private static final Set<String> KEPT = Set.of("marble_goblins", "brass_constructs", "sour_llamas", "mash_grubs", "dune_dingoes");
    private static final Set<String> OF_A_FACTION = Set.of("faction", "mob", "boss", "phase", "trophy");

    public static final Factions FACTIONS = Factions.load(List.of(
            new DataFile("factions.txt", kept(FloorFile.FACTIONS.of(floor(1)).text())),
            new DataFile("borrowed.txt", kept(FloorFile.FACTIONS.of(floor(2)).text()).replace("floor=2", "floor=1"))));

    public static final String DOMAINS = """
            domain lab name="The Lab" factions=marble_goblins,brass_constructs
            domain wilds name="The Wilds" factions=sour_llamas,mash_grubs,dune_dingoes
            """;

    public static final String AREA_BOSSES = """
            boss lab entity=crawlmode:goblin_warlord name="The Foreman" health=1600 damage=4 tier=radiant reveals=true bar=purple signature=column_drop
            phase lab from=100 ability=column_drop ability=warlord_sweep
            phase lab from=66 ability=column_drop ability=overload
            phase lab from=33 ability=overload ability=column_drop
            boss wilds entity=crawlmode:llama_overlord name="The Rancher" health=1800 damage=4 tier=gold reveals=true bar=purple signature=rampage
            phase wilds from=100 ability=rampage ability=overlord_spit
            phase wilds from=66 ability=rampage ability=clutch
            phase wilds from=33 ability=rampage ability=war_howl
            """;

    public static final String FACTION_BOSSES = kept(FloorFile.BOSSES.of(floor(1)).text()) + kept(FloorFile.BOSSES.of(floor(2)).text());

    private DomainFixture() {}

    public static Factions threeFactionsOfFloorOne() {
        return Factions.load(List.of(new DataFile("factions.txt", kept(FloorFile.FACTIONS.of(floor(1)).text()))));
    }

    private static FloorSpec floor(int number) {
        return FloorSpec.forFloor(number).orElseThrow();
    }

    private static String kept(String text) {
        return String.join("\n", text.lines().filter(DomainFixture::isKept).toList()) + "\n";
    }

    private static boolean isKept(String line) {
        String[] words = line.strip().split("\\s+", 3);
        return words.length < 2 || !words[0].equals(Domain.KEYWORD) && (!OF_A_FACTION.contains(words[0]) || KEPT.contains(words[1]));
    }

    public static Bosses bosses() {
        return Bosses.load(new StringReader(DOMAINS + FACTION_BOSSES + AREA_BOSSES), FACTIONS);
    }

    public static List<Faction> factions() {
        return FACTIONS.forFloor(1);
    }

    public static List<Domain> domains() {
        return bosses().domainsOn(1);
    }

    public static List<Set<Integer>> seatParents() {
        return new Domains(factions().stream().map(Faction::id).toList(), domains()).seatParents(SECTIONS);
    }

    public static FactionAreas areas() {
        return FactionAreas.assign(factions(), domains(), SECTIONS);
    }

    public static FloorSpec spec(int stairwells, int most) {
        return new FloorSpec(1, "Fixture", SECTIONS, stairwells, most, 1, 9, 1, 1, 1, LootTier.COPPER, false, false);
    }
}
