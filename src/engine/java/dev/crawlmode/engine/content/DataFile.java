package dev.crawlmode.engine.content;

import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.OptionalInt;
import java.util.function.Consumer;
import java.util.regex.Pattern;

public record DataFile(String path, String text) {
    public static DataFile read(String path) {
        try (InputStream in = DataFile.class.getResourceAsStream(path)) {
            if (in == null) {
                throw new IllegalStateException("Missing " + path);
            }
            return new DataFile(path, new String(in.readAllBytes(), StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public static DataFile of(String name, Reader reader) {
        try (reader) {
            return new DataFile(name, reader.readAllAsString());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public void forEachLine(Consumer<String> parse) {
        List<String> lines = text.lines().map(String::strip).toList();
        for (int i = 0; i < lines.size(); i++) {
            if (lines.get(i).isEmpty() || lines.get(i).startsWith("#")) {
                continue;
            }
            try {
                parse.accept(lines.get(i));
            } catch (DataFormatException e) {
                throw new DataFormatException(path + " line " + (i + 1) + ": " + e.getMessage());
            }
        }
    }

    public OptionalInt lineOf(String id) {
        Pattern use = Pattern.compile("(?<![a-z0-9_./:-])" + Pattern.quote(id) + "(?![a-z0-9_./-])");
        List<String> lines = text.lines().toList();
        for (int i = 0; i < lines.size(); i++) {
            if (!lines.get(i).strip().startsWith("#") && use.matcher(lines.get(i)).find()) {
                return OptionalInt.of(i + 1);
            }
        }
        return OptionalInt.empty();
    }
}
