package dev.crawlmode.engine.save;

import dev.crawlmode.engine.CrawlEngine;
import java.util.Map;

public record CrawlSave(long now, CrawlEngine.Snapshot crawl, Map<Integer, FloorTraces> floors) {}
