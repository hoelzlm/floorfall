package dev.crawlmode.engine.calling;

import dev.crawlmode.engine.content.DataFormatException;
import java.util.LinkedHashMap;
import java.util.Map;

final class PassiveLine {
    private static final String NUMBER = "\\d{1,6}(\\.\\d+)?";
    private static final int ARMOUR_SLOTS = 4;

    private final Map<String, String> values = new LinkedHashMap<>();
    private final String kind;

    private PassiveLine(String kind) {
        this.kind = kind;
    }

    private void take(String[] options, int from) {
        Map<String, String> taken = new LinkedHashMap<>();
        for (int i = from; i < options.length; i++) {
            String[] pair = options[i].split("=", 2);
            if (pair.length != 2 || taken.put(pair[0], pair[1]) != null) {
                throw new DataFormatException("bad option '" + options[i] + "'");
            }
        }
        values.putAll(taken);
    }

    private static PassiveLine of(String text) {
        String[] parts = text.split("\\s+");
        PassiveLine line = new PassiveLine(parts[0]);
        line.take(parts, 1);
        return line;
    }

    static Passive parse(String text) {
        return of(text).passive();
    }

    static Passive parse(String text, String changes) {
        PassiveLine line = of(text);
        line.take(changes.split("\\s+"), 0);
        return line.passive();
    }

    private Passive passive() {
        Passive passive = read();
        if (!values.isEmpty()) {
            throw new DataFormatException("unknown option '" + values.keySet().iterator().next() + "'");
        }
        return passive;
    }

    private Passive read() {
        return switch (kind) {
            case "cannonball" -> new Passive.Cannonball(number("throw"), extra("lift", 0.85), number("power"), number("radius"),
                    number("most"), count("skips"));
            case "chain-burst" -> new Passive.ChainBurst(share("share"), number("least"), number("most"), number("radius"),
                    extra("fuse", 0.6), extra("pull"));
            case "encore" -> new Passive.Encore(whole("mana"), extra("cools", 1), extra("after"));
            case "combo" -> new Passive.Combo(number("power"), whole("every"), number("seconds"), number("finish"), extra("sweep"));
            case "unseen" -> new Passive.Unseen(number("notice"), number("sneaking"), number("surprise"), extra("forget"));
            case "pack" -> new Passive.Pack(number("power"), number("seconds"), whole("most"));
            case "defiance" -> new Passive.Defiance(share("below"), extraShare("share"), extra("rage"));
            case "ricochet" -> new Passive.Ricochet(whole("jumps"), number("range"), share("keeps"), flag("biggest"));
            case "showtime" -> new Passive.Showtime(whole("kills"), number("within"), number("radius"), number("seconds"),
                    share("bosses"), flag("spellbound"));
            case "belch" -> new Passive.Belch(number("power"), number("radius"), extra("heal"), count("hiccups"), extra("reach"));
            case "wildfire" -> new Passive.Wildfire(number("burn"), number("every"), number("radius"), flag("panic"),
                    extra("flash"), extra("reach"));
            case "swoop" -> new Passive.Swoop(number("times"), extra("bounce"), extra("stack"), extra("pin"));
            case "bulwark" -> new Passive.Bulwark(number("most"), number("reach"), extra("beckon"), extra("reply"));
            case "hire" -> new Passive.Hire(share("below"), count("coins"), number("seconds"), whole("most"), flag("promoted"));
            case "crowd" -> new Passive.Crowd(number("every"), whole("fans"), whole("most"), number("power"), number("reach"),
                    extra("sticky"), extra("pile"));
            case "costume" -> new Passive.Costume(number("seconds"), number("rest"), flag("everyone"), flag("stays"));
            case "variety" -> new Passive.Variety(number("each"), whole("most"), number("seconds"), flag("quick"), count("finale"));
            case "parcel" -> new Passive.Parcel(number("power"), number("radius"), number("seconds"), whole("most"), extra("lure"),
                    extra("sticky"));
            case "sidestep" -> sidestep(number("every"), number("each"), flag("behind"), flag("partner"));
            case "bottles" -> new Passive.Bottles(whole("count"), number("power"), extra("stun"), extra("shards"), extra("flies"));
            case "tether" -> new Passive.Tether(number("length"), number("seconds"), number("power"), whole("most"), flag("yank"));
            case "bond" -> new Passive.Bond(extraShare("share"), number("fury"), number("seconds"), number("reach"), extraShare("echo"));
            case "lecture" -> new Passive.Lecture(number("after"), number("reach"), number("seconds"), extra("rude"), flag("around"));
            case "donor" -> new Passive.Donor(number("per"), number("least"), extra("stronger"), extra("over"), extra("forgives"));
            case "scenery" -> new Passive.Scenery(number("every"), number("power"), number("radius"), count("pieces"), extra("pin"));
            case "frost" -> new Passive.Frost(number("seconds"), extra("shatter"), number("radius"), flag("spreads"), flag("lasts"));
            case "toss" -> new Passive.Toss(number("times"), number("speed"), number("every"), count("through"), extra("pin"));
            case "grudge" -> new Passive.Grudge(number("times"), extraShare("heals"), number("seconds"), whole("most"),
                    extraShare("softer"));
            case "gather" -> new Passive.Gather(number("radius"), number("pull"), number("every"), extra("hold"), extra("outward"));
            case "mop" -> new Passive.Mop(number("seconds"), extra("slip"), extra("bleach"), extra("glide"));
            default -> throw new DataFormatException("unknown passive '" + kind + "'");
        };
    }

    private static Passive sidestep(double every, double each, boolean behind, boolean partner) {
        if (every - ARMOUR_SLOTS * each < 1) {
            throw new DataFormatException("a sidestep needs at least a second of rest without any armour");
        }
        return new Passive.Sidestep(every, each, behind, partner);
    }

    private double number(String name) {
        String text = values.remove(name);
        if (text == null) {
            throw new DataFormatException("missing '" + name + "'");
        }
        if (!text.matches(NUMBER) || Double.parseDouble(text) <= 0) {
            throw new DataFormatException(name + " must be a number above 0, not '" + text + "'");
        }
        return Double.parseDouble(text);
    }

    private double share(String name) {
        return atMostOne(name, number(name));
    }

    private int whole(String name) {
        return whole(name, number(name));
    }

    private double extra(String name, double otherwise) {
        String text = values.remove(name);
        if (text == null) {
            return otherwise;
        }
        if (!text.matches(NUMBER)) {
            throw new DataFormatException(name + " must be a number of at least 0, not '" + text + "'");
        }
        return Double.parseDouble(text);
    }

    private double extra(String name) {
        return extra(name, 0);
    }

    private double extraShare(String name) {
        return atMostOne(name, extra(name));
    }

    private int count(String name) {
        return whole(name, extra(name));
    }

    private boolean flag(String name) {
        double number = extra(name);
        if (number != 0 && number != 1) {
            throw new DataFormatException(name + " must be 0 or 1");
        }
        return number == 1;
    }

    private static double atMostOne(String name, double number) {
        if (number > 1) {
            throw new DataFormatException(name + " must be a share of at most 1");
        }
        return number;
    }

    private static int whole(String name, double number) {
        if (number != Math.rint(number)) {
            throw new DataFormatException(name + " must be a whole number");
        }
        return (int) number;
    }
}
