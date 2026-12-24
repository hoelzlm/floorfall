package dev.crawlmode.engine.save;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.RecordComponent;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.zip.CRC32;

public final class SaveFormat {
    private static final Gson GSON = new Gson();
    private static final String SHAPE = checksum(String.join("\n", shapeOf(CrawlSave.class)));
    private static final int PARTS = 4;

    private SaveFormat() {}

    public sealed interface Reading {
        record Whole(CrawlSave save) implements Reading {}

        record Unusable(String reason) implements Reading {}
    }

    public static String write(CrawlSave save, String edition) {
        String body = GSON.toJson(save);
        return String.join("\n", SHAPE, edition, checksum(body), body);
    }

    public static Reading read(String text, String edition) {
        String[] parts = text.split("\n", PARTS);
        if (parts.length < PARTS || !checksum(parts[3]).equals(parts[2])) {
            return new Reading.Unusable("it is damaged");
        }
        if (!parts[0].equals(SHAPE) || !parts[1].equals(edition)) {
            return new Reading.Unusable("it was written by another version of the mod or for another world: " + parts[1]
                    + " instead of " + edition);
        }
        try {
            return new Reading.Whole(GSON.fromJson(parts[3], CrawlSave.class));
        } catch (JsonParseException e) {
            return new Reading.Unusable("it cannot be read: " + e.getMessage());
        }
    }

    public static String checksum(String text) {
        CRC32 sum = new CRC32();
        sum.update(text.getBytes(StandardCharsets.UTF_8));
        return Long.toHexString(sum.getValue());
    }

    private static Set<String> shapeOf(Class<?> root) {
        Set<String> shape = new LinkedHashSet<>();
        describe(root, shape);
        return shape;
    }

    private static void describe(Type type, Set<String> shape) {
        if (type instanceof ParameterizedType generic) {
            Stream.of(generic.getActualTypeArguments()).forEach(argument -> describe(argument, shape));
        } else if (type instanceof Class<?> enumeration && enumeration.isEnum()) {
            shape.add(enumeration.getName() + Arrays.toString(enumeration.getEnumConstants()));
        } else if (type instanceof Class<?> value && value.isRecord()) {
            RecordComponent[] components = value.getRecordComponents();
            if (shape.add(value.getName() + Stream.of(components).map(component ->
                    component.getName() + ":" + component.getGenericType().getTypeName()).collect(Collectors.joining(",", "(", ")")))) {
                Stream.of(components).forEach(component -> describe(component.getGenericType(), shape));
            }
        }
    }
}
