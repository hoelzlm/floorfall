package dev.crawlmode.engine.faction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.crawlmode.engine.content.DataFormatException;
import dev.crawlmode.engine.floorgen.FloorSpec;
import java.io.StringReader;
import java.util.List;
import org.junit.jupiter.api.Test;

class OffshootsTest {
    private static final int MOST_PER_MONSTER = 4;
    private static final String SIGHTS = " cooldown=60 windup=10 particle=minecraft:smoke sound=minecraft:entity.tnt.primed\n";
    private static final String BITE = "ability pounce leap range=2-7 damage=4 radius=1 active=10" + SIGHTS;
    private static final String REAVER = "offshoot reaver entity=crawlmode:vatborn name=\"Vatborn\" health=30 damage=6 ability=pounce\n";
    private static final String HATCH = "ability cocoon hatch into=reaver after=600" + SIGHTS;
    private static final String FACTIONS = """
            faction a floor=1 name="A"
            mob a grunt entity=minecraft:zombie name="G" health=1 damage=1 weight=3 ability=cocoon
            mob a elite entity=minecraft:husk name="E" health=1 damage=1 weight=2 leaves=reaver
            mob a shaman entity=minecraft:witch name="S" health=1 damage=1 weight=1 ability=cocoon
            """;
    private static final String FILE = BITE + HATCH + REAVER + FACTIONS;

    private static Factions load(String text) {
        String more = FACTIONS.replace("leaves=reaver", "").replace("ability=cocoon", "ability=pounce");
        return Factions.load(new StringReader(text + more.replace(" a ", " b ") + more.replace(" a ", " c ")));
    }

    private static void rejects(String text, String fragment) {
        DataFormatException e = assertThrows(DataFormatException.class, () -> load(text));
        assertTrue(e.getMessage().contains(fragment), e.getMessage());
    }

    @Test
    void readsAnOffshootFromItsLine() {
        Factions factions = load(FILE);

        assertEquals(new Offshoot("reaver", "crawlmode:vatborn", "Vatborn", 30, 6, List.of(factions.ability("pounce").orElseThrow())),
                factions.offshoot("reaver").orElseThrow());
    }

    @Test
    void aMobSaysWhatItLeavesBehind() {
        assertEquals(List.of("reaver"), load(FILE).faction("a").mob(Rank.ELITE).leaves());
    }

    @Test
    void everyOffshootNamedMustExist() {
        rejects(BITE + HATCH + FACTIONS.replace("leaves=reaver", ""), "cocoon: unknown offshoot 'reaver'");
        rejects(FILE.replace("leaves=reaver", "leaves=ghost"), "unknown offshoot 'ghost'");
    }

    @Test
    void anOffshootNeverBringsAnotherOne() {
        rejects(FILE.replace("ability=pounce\nfaction", "ability=pounce ability=cocoon\nfaction"), "reaver");
    }

    @Test
    void anOffshootMayHatchIntoOneDeclaredBeforeItBecauseItTakesItsPlace() {
        String egg = "offshoot egg entity=crawlmode:vat_grub name=\"Egg\" health=4 damage=1 ability=cocoon\n";

        assertTrue(load(BITE + HATCH + REAVER + egg + FACTIONS).offshoot("egg").isPresent());
        rejects(BITE + HATCH + egg + REAVER + FACTIONS, "declared above");
    }

    @Test
    void onlyABossMayUseASignatureAttack() {
        String fall = "ability fall topple range=0-9 damage=5 radius=1 active=4" + SIGHTS;
        rejects(fall + FILE.replace("weight=2", "weight=2 ability=fall"), "only a boss");
        rejects(fall + FILE.replace("ability=pounce\nfaction", "ability=fall\nfaction"), "only a boss");
    }

    @Test
    void theShippedOffshootsStayFew() {
        Factions factions = Factions.load(new StringReader(FloorSpec.readFactionData("factions")));
        assertFalse(factions.offshoots().isEmpty());
        for (Faction faction : factions.all()) {
            for (MobDef mob : faction.mobs().values()) {
                assertTrue(mob.mostOffshoots() <= MOST_PER_MONSTER, mob.name() + " brings " + mob.mostOffshoots());
            }
        }
    }

    @Test
    void theMostAMonsterCanBringCountsItsBroodsAndWhatItLeaves() {
        String brood = "ability lay brood into=reaver count=2 uses=3" + SIGHTS;
        MobDef elite = load(brood + FILE.replace("leaves=reaver", "leaves=reaver ability=lay")).faction("a").mob(Rank.ELITE);

        assertEquals(7, elite.mostOffshoots());
    }
}
