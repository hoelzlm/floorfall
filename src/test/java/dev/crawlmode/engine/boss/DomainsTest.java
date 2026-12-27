package dev.crawlmode.engine.boss;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.crawlmode.engine.content.DataFormatException;
import java.io.StringReader;
import java.util.List;
import org.junit.jupiter.api.Test;

class DomainsTest {
    private static final String VALID = DomainFixture.DOMAINS + DomainFixture.FACTION_BOSSES + DomainFixture.AREA_BOSSES;

    private static void rejects(String fragment, String text) {
        DataFormatException e = assertThrows(DataFormatException.class,
                () -> Bosses.load(new StringReader(text), DomainFixture.FACTIONS));
        assertTrue(e.getMessage().contains(fragment), e.getMessage());
    }

    private static String with(String old, String replacement) {
        assertTrue(VALID.contains(old), old);
        return VALID.replace(old, replacement);
    }

    @Test
    void anAreaBossIsReadUnderTheIdOfItsDomain() {
        BossDef lab = DomainFixture.bosses().of("lab");

        assertEquals(BossKind.AREA, lab.kind());
        assertEquals(List.of("marble_goblins", "brass_constructs"), lab.factions());
        assertEquals(BossKind.FACTION, DomainFixture.bosses().of("sour_llamas").kind());
        assertEquals(List.of("lab", "wilds"), DomainFixture.domains().stream().map(domain -> domain.id()).toList());
    }

    @Test
    void aDomainHasTwoOrThreeFactionsOfThisFloor() {
        rejects("2 or 3 Factions", with("factions=marble_goblins,brass_constructs", "factions=marble_goblins"));
        rejects("2 or 3 Factions", with("factions=marble_goblins,brass_constructs",
                "factions=marble_goblins,brass_constructs,sour_llamas,mash_grubs"));
        rejects("unknown faction 'rust_wasps'", with("factions=marble_goblins,brass_constructs", "factions=marble_goblins,rust_wasps"));
    }

    @Test
    void everyFactionBelongsToExactlyOneDomain() {
        rejects("belongs to 0 Domains", with("sour_llamas,mash_grubs,dune_dingoes", "sour_llamas,mash_grubs"));
        rejects("belongs to 2 Domains",
                with("factions=marble_goblins,brass_constructs", "factions=marble_goblins,brass_constructs,sour_llamas"));
    }

    @Test
    void aDomainHasAnIdOfItsOwnAndABoss() {
        rejects("id of its own", with("domain lab ", "domain sour_llamas "));
        rejects("id of its own", with("domain lab ", "domain area "));
        rejects("lab: missing boss", DomainFixture.DOMAINS + DomainFixture.FACTION_BOSSES
                + DomainFixture.AREA_BOSSES.substring(DomainFixture.AREA_BOSSES.indexOf("boss wilds")));
    }

    @Test
    void anAreaBossIsTheLargerFight() {
        rejects("at least 3 phases", with("phase lab from=33 ability=overload ability=column_drop\n", ""));
        rejects("more health than", with("health=1600", "health=800"));
        rejects("tier is below", with("health=1600 damage=4 tier=radiant", "health=1600 damage=4 tier=gold"));
        rejects("reveals a Stairwell", with("tier=radiant reveals=true bar=purple", "tier=radiant bar=purple"));
    }

    @Test
    void anAreaBossFightsWithWhatItsVassalsTaught() {
        rejects("only the signature attacks of its vassals",
                with("phase lab from=33 ability=overload ability=column_drop", "phase lab from=33 ability=overload ability=rampage"));
        rejects("only the signature attacks of its vassals", with("bar=purple signature=column_drop\nphase lab from=100 ability=column_drop",
                "bar=purple signature=rampage\nphase lab from=100 ability=rampage"));
        rejects("never uses the signature attack of brass_constructs", with("""
                phase lab from=66 ability=column_drop ability=overload
                phase lab from=33 ability=overload ability=column_drop
                """, """
                phase lab from=66 ability=column_drop
                phase lab from=33 ability=column_drop
                """));
    }

    @Test
    void onlyFactionBossesCountForTheStairwellsAFloorGivesAway() {
        Bosses.load(new StringReader(VALID), DomainFixture.FACTIONS);
        rejects("most bosses must not reveal",
                with("tier=radiant bar=yellow signature=overload", "tier=radiant reveals=true bar=yellow signature=overload"));
    }
}
