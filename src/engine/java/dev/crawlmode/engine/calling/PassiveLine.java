package dev.crawlmode.engine.calling;

import dev.crawlmode.engine.content.DataFormatException;
import java.util.LinkedHashMap;
import java.util.Map;

final class PassiveLine {
    private final Map<String, String> values = new LinkedHashMap<>();
    private final String kind;

    private PassiveLine(String text) {
        String[] parts = text.split("\\s+");
        kind = parts[0];
        for (int i = 1; i < parts.length; i++) {
            String[] pair = parts[i].split("=", 2);
            if (pair.length != 2 || values.put(pair[0], pair[1]) != null) {
                throw new DataFormatException("bad option '" + parts[i] + "'");
            }
        }
    }

    static Passive parse(String text) {
        PassiveLine line = new PassiveLine(text);
        Passive passive = line.read();
        if (!line.values.isEmpty()) {
            throw new DataFormatException("unknown option '" + line.values.keySet().iterator().next() + "'");
        }
        return passive;
    }

    private Passive read() {
        return switch (kind) {
            case "cannonball" -> new Passive.Cannonball(number("throw"), number("power"), number("radius"), number("most"));
            case "chain-burst" -> new Passive.ChainBurst(share("share"), number("least"), number("most"), number("radius"));
            case "encore" -> new Passive.Encore(whole("mana"));
            case "combo" -> new Passive.Combo(number("power"), whole("every"), number("seconds"), number("finish"));
            case "unseen" -> new Passive.Unseen(number("notice"), number("sneaking"), number("surprise"));
            case "pack" -> new Passive.Pack(number("power"), number("seconds"), whole("most"));
            case "defiance" -> new Passive.Defiance(share("below"), share("share"));
            case "ricochet" -> new Passive.Ricochet(whole("jumps"), number("range"), share("keeps"));
            case "showtime" -> new Passive.Showtime(whole("kills"), number("within"), number("radius"), number("seconds"),
                    share("bosses"));
            case "belch" -> new Passive.Belch(number("power"), number("radius"), number("heal"));
            default -> throw new DataFormatException("unknown passive '" + kind + "'");
        };
    }

    private double number(String name) {
        String text = values.remove(name);
        if (text == null) {
            throw new DataFormatException("missing '" + name + "'");
        }
        if (!text.matches("\\d{1,6}(\\.\\d+)?") || Double.parseDouble(text) <= 0) {
            throw new DataFormatException(name + " must be a number above 0, not '" + text + "'");
        }
        return Double.parseDouble(text);
    }

    private double share(String name) {
        double number = number(name);
        if (number > 1) {
            throw new DataFormatException(name + " must be a share of at most 1");
        }
        return number;
    }

    private int whole(String name) {
        double number = number(name);
        if (number != Math.rint(number)) {
            throw new DataFormatException(name + " must be a whole number");
        }
        return (int) number;
    }
}
