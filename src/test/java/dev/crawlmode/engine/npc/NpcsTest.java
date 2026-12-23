package dev.crawlmode.engine.npc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.crawlmode.engine.content.DataFile;
import dev.crawlmode.engine.content.DataFormatException;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class NpcsTest {
    private static final String BODY = " width=0.6 height=1.8 eye=1.5 voice=minecraft:entity.villager.yes";
    private static final String GUIDE = "npc host guide at=safe_room" + BODY;
    private static final String SHOP = "npc shop trader at=safe_room" + BODY;
    private static final String STALL = "npc stall trader at=village" + BODY + " pitch=80";

    private static Npcs load(String... lines) {
        return Npcs.load(new DataFile("npcs.txt", String.join("\n", lines)));
    }

    private static void rejects(String fragment, String... lines) {
        DataFormatException e = assertThrows(DataFormatException.class, () -> load(lines));
        assertTrue(e.getMessage().contains(fragment), e.getMessage());
    }

    @Test
    void readsWhoStandsWhere() {
        Npcs npcs = load("# comment", GUIDE, SHOP, STALL);
        assertEquals("host", npcs.guide().id());
        assertEquals("shop", npcs.safeRoomTrader().id());
        assertEquals(List.of("stall"), npcs.villageTraders().stream().map(Npc::id).toList());
        assertEquals(0.8f, npcs.npc("stall").orElseThrow().pitch());
    }

    @Test
    void aMistakeNamesItsLine() {
        rejects("npcs.txt line 2: ", GUIDE, "npc shop trader at=moon" + BODY, STALL);
        rejects("line 2: ", GUIDE, "npc shop singer at=safe_room" + BODY, STALL);
        rejects("duplicate", GUIDE, SHOP, SHOP, STALL);
        rejects("door", GUIDE.replace("height=1.8", "height=3.5"), SHOP, STALL);
        rejects("unknown option", GUIDE + " hat=yes", SHOP, STALL);
    }

    @Test
    void theSafeRoomNeedsOneGuideAndOneTraderAndTheVillagesATrader() {
        rejects("guide", SHOP, STALL);
        rejects("trader", GUIDE, STALL);
        rejects("village", GUIDE, SHOP);
        rejects("guide", GUIDE, GUIDE.replace("host", "other"), SHOP, STALL);
    }

    @Test
    void everyShippedNpcHasAShapeATextureAndAName() {
        Npcs npcs = Npcs.shipped();
        String lang = DataFile.read("/assets/crawlmode/lang/en_us.json").text();
        assertEquals(List.of(), npcs.all().stream().map(Npc::id).filter(id -> !lang.contains("\"entity.crawlmode." + id + "\"")
                || Stream.of("creature/" + id + ".json", "textures/entity/" + id + ".png")
                        .anyMatch(file -> NpcsTest.class.getResource("/assets/crawlmode/" + file) == null)).toList());
    }
}
