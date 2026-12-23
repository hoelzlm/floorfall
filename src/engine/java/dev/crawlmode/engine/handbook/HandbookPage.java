package dev.crawlmode.engine.handbook;

import java.util.List;

public record HandbookPage(String title, List<List<HandbookPart>> paragraphs) {
    public HandbookPage {
        paragraphs = List.copyOf(paragraphs);
    }
}
