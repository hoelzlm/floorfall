package dev.crawlmode.engine.arms;

import java.util.LinkedHashMap;
import java.util.Map;

final class LineOptions {
    private final Map<String, String> values = new LinkedHashMap<>();

    LineOptions(String[] parts, int from) {
        for (int i = from; i < parts.length; i++) {
            String[] pair = parts[i].split("=", 2);
            if (pair.length != 2) {
                throw new ArsenalFormatException("bad option '" + parts[i] + "'");
            }
            if (values.put(pair[0], pair[1]) != null) {
                throw new ArsenalFormatException("'" + pair[0] + "' given twice");
            }
        }
    }

    String text(String name) {
        String value = values.remove(name);
        if (value == null) {
            throw new ArsenalFormatException("missing '" + name + "'");
        }
        return value;
    }

    double number(String name) {
        String value = text(name);
        try {
            double number = Double.parseDouble(value);
            if (number > 0 && Double.isFinite(number)) {
                return number;
            }
        } catch (NumberFormatException ignored) {
        }
        throw new ArsenalFormatException("'" + name + "' must be a number above 0");
    }

    int whole(String name) {
        double number = number(name);
        if (number != Math.rint(number) || number > Integer.MAX_VALUE) {
            throw new ArsenalFormatException("'" + name + "' must be a whole number");
        }
        return (int) number;
    }

    void expectNoMore() {
        if (!values.isEmpty()) {
            throw new ArsenalFormatException("unknown option '" + values.keySet().iterator().next() + "'");
        }
    }
}
