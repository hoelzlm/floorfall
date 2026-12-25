package dev.crawlmode.engine.arms;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.crawlmode.engine.faction.LanguageFiles;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.MatchResult;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

class ItemTextsTest {
    private static final Pattern ONE_OF_MANY = Pattern.compile(
            "(?<![\\d.])1 (seconds|blocks|minutes|times|hearts|monsters|kills|hits|little ones|Crawl Coins)\\b");

    private final String language = LanguageFiles.text();
    private final List<String> wrong = new ArrayList<>();

    private void read(String key, List<Double> figures) {
        String text = Pattern.compile("\"" + Pattern.quote(key) + "\": \"(.*)\"").matcher(language).results()
                .map(found -> found.group(1)).findFirst().orElseThrow(() -> new AssertionError("no text " + key));
        String said = String.format(text, figures.stream().map(figure -> figure == Math.rint(figure)
                ? Long.toString(Math.round(figure)) : Double.toString(figure)).toArray());
        ONE_OF_MANY.matcher(said).results().map(MatchResult::group).forEach(found -> wrong.add(key + ": " + found));
    }

    @Test
    void noItemTextCountsOneOfSeveral() {
        Arsenal arsenal = Arsenal.shipped();
        arsenal.weapons().forEach(weapon -> {
            read("item.crawlmode." + weapon.id() + ".effect", weapon.ability().figures());
            read("tooltip.crawlmode.cooldown", List.of((double) weapon.cooldownSeconds()));
        });
        arsenal.explosives().forEach(explosive -> read("item.crawlmode." + explosive.id() + ".effect", explosive.figures()));
        arsenal.draughts().forEach(draught -> read("item.crawlmode." + draught.id() + ".effect", draught.sip().figures()));
        arsenal.trinkets().forEach(trinket -> read("item.crawlmode." + trinket.id() + ".effect", trinket.charm().figures()));
        arsenal.armour().forEach(set -> read("tooltip.crawlmode.set." + set.id(), set.power().figures()));

        assertEquals(List.of(), wrong);
    }
}
