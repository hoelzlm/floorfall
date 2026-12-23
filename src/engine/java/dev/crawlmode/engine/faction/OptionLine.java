package dev.crawlmode.engine.faction;

import dev.crawlmode.engine.content.DataFormatException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public record OptionLine(List<String> tokens) {
    public static OptionLine parse(String line) {
        List<String> tokens = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        boolean quoted = false;
        for (char c : line.toCharArray()) {
            if (c == '"') {
                quoted = !quoted;
            } else if (Character.isWhitespace(c) && !quoted) {
                if (cur.length() > 0) {
                    tokens.add(cur.toString());
                    cur.setLength(0);
                }
            } else {
                cur.append(c);
            }
        }
        if (quoted) {
            throw new DataFormatException("unterminated quote");
        }
        if (cur.length() > 0) {
            tokens.add(cur.toString());
        }
        return new OptionLine(List.copyOf(tokens));
    }

    public Options optionsFrom(int index) {
        Map<String, List<String>> values = new LinkedHashMap<>();
        for (String token : tokens.subList(index, tokens.size())) {
            String[] pair = token.split("=", 2);
            if (pair.length != 2) {
                throw new DataFormatException("bad option '" + token + "'");
            }
            values.computeIfAbsent(pair[0], k -> new ArrayList<>()).add(pair[1]);
        }
        return new Options(values);
    }

    public static boolean isId(String text) {
        return text.matches("[a-z0-9_.-]+:[a-z0-9_./-]+");
    }

    public record Options(Map<String, List<String>> values) {
        public boolean has(String key) {
            return values.containsKey(key);
        }

        public List<String> all(String key) {
            return values.getOrDefault(key, List.of());
        }

        public String text(String key) {
            if (!has(key)) {
                throw new DataFormatException("missing '" + key + "'");
            }
            return all(key).get(0);
        }

        public String id(String key) {
            String text = text(key);
            if (!isId(text)) {
                throw new DataFormatException(key + " must be a namespaced id, not '" + text + "'");
            }
            return text;
        }

        public int count(String key) {
            return wholeNumber(text(key), key);
        }

        public double positive(String key) {
            try {
                double value = Double.parseDouble(text(key));
                if (value > 0 && Double.isFinite(value)) {
                    return value;
                }
            } catch (NumberFormatException ignored) {
            }
            throw new DataFormatException(key + " must be a number above 0");
        }

        public boolean flag(String key) {
            return switch (text(key)) {
                case "true" -> true;
                case "false" -> false;
                default -> throw new DataFormatException(key + " must be true or false");
            };
        }

        public void allowOnly(Set<String> known) {
            for (String key : values.keySet()) {
                if (!known.contains(key)) {
                    throw new DataFormatException("unknown option '" + key + "'");
                }
            }
        }
    }

    public static int wholeNumber(String text, String what) {
        try {
            int value = Integer.parseInt(text);
            if (value >= 1) {
                return value;
            }
        } catch (NumberFormatException ignored) {
        }
        throw new DataFormatException(what + " must be a whole number of at least 1");
    }
}
