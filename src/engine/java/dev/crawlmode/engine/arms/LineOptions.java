package dev.crawlmode.engine.arms;

import dev.crawlmode.engine.content.DataFormatException;
import java.util.LinkedHashMap;
import java.util.Map;

final class LineOptions {
    private final Map<String, String> values = new LinkedHashMap<>();

    LineOptions(String[] parts, int from) {
        for (int i = from; i < parts.length; i++) {
            String[] pair = parts[i].split("=", 2);
            if (pair.length != 2) {
                throw new DataFormatException("bad option '" + parts[i] + "'");
            }
            if (values.put(pair[0], pair[1]) != null) {
                throw new DataFormatException("'" + pair[0] + "' given twice");
            }
        }
    }

    String text(String name) {
        String value = values.remove(name);
        if (value == null) {
            throw new DataFormatException("missing '" + name + "'");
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
        throw new DataFormatException("'" + name + "' must be a number above 0");
    }

    double numberOrNone(String name) {
        if ("0".equals(values.get(name))) {
            values.remove(name);
            return 0;
        }
        return number(name);
    }

    double share(String name) {
        double percent = number(name);
        if (percent >= 100) {
            throw new DataFormatException("'" + name + "' must be a share below 100 percent");
        }
        return percent;
    }

    int whole(String name) {
        double number = number(name);
        if (number != Math.rint(number) || number > Integer.MAX_VALUE) {
            throw new DataFormatException("'" + name + "' must be a whole number");
        }
        return (int) number;
    }

    void expectNoMore() {
        if (!values.isEmpty()) {
            throw new DataFormatException("unknown option '" + values.keySet().iterator().next() + "'");
        }
    }
}
