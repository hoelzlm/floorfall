package dev.crawlmode.engine.faction;

import dev.crawlmode.engine.content.DataFile;
import dev.crawlmode.engine.floorgen.FloorSpec;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public final class LanguageFiles {
    private LanguageFiles() {}

    public static String text() {
        return Stream.concat(Stream.of(DataFile.read("/assets/crawlmode/lang/en_us.json")), FloorSpec.ALL.stream()
                        .map(spec -> "/assets/crawlmode_floor_" + spec.floor() + "/lang/en_us.json")
                        .filter(path -> LanguageFiles.class.getResource(path) != null).map(DataFile::read))
                .map(DataFile::text).collect(Collectors.joining("\n"));
    }
}
