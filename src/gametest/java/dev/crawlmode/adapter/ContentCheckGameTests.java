package dev.crawlmode.adapter;

import dev.crawlmode.engine.content.ContentReference;
import dev.crawlmode.engine.content.ContentReference.Kind;
import dev.crawlmode.gametest.CrawlGameTest;
import java.util.List;
import net.minecraft.gametest.framework.GameTestHelper;

final class ContentCheckGameTests {
    private ContentCheckGameTests() {}

    @CrawlGameTest
    static void everyUnknownIdIsNamedWithItsPlace(GameTestHelper helper) {
        List<ContentReference> references = List.of(
                new ContentReference(Kind.ITEM, "minecraft:bread", "a.txt line 1"),
                new ContentReference(Kind.ITEM, "minecraft:braed", "a.txt line 2"),
                new ContentReference(Kind.ENTITY, "minecraft:zombei", "b.txt line 3"),
                new ContentReference(Kind.ENCHANTMENT, "crawlmode:Not An Id", "c.txt line 4"));
        String message = "";
        try {
            ContentCheck.requireKnown(helper.getLevel().registryAccess(), references);
        } catch (IllegalStateException e) {
            message = e.getMessage();
        }
        helper.assertValueEqual(message, """
                Unknown ids in data files:
                unknown item 'minecraft:braed' in a.txt line 2
                unknown entity 'minecraft:zombei' in b.txt line 3
                unknown enchantment 'crawlmode:Not An Id' in c.txt line 4""", "message");
        helper.succeed();
    }
}
