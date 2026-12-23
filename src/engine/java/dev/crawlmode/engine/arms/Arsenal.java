package dev.crawlmode.engine.arms;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class Arsenal {
    public static final int TICKS_PER_SECOND = 20;
    private static final String RESOURCE = "/data/crawlmode/arms/arms.txt";

    private final List<SignatureWeapon> weapons = new ArrayList<>();
    private final List<Explosive> explosives = new ArrayList<>();
    private final List<Draught> draughts = new ArrayList<>();
    private final Set<String> ids = new HashSet<>();
    private int draughtCooldownSeconds;
    private ArmourSet armour;

    private Arsenal() {}

    public static Arsenal shipped() {
        try (InputStream in = Arsenal.class.getResourceAsStream(RESOURCE)) {
            if (in == null) {
                throw new IllegalStateException("Missing " + RESOURCE);
            }
            return load(new InputStreamReader(in, StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public static Arsenal load(Reader reader) {
        Arsenal arsenal = new Arsenal();
        List<String> lines = new BufferedReader(reader).lines().map(String::strip).toList();
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            try {
                arsenal.read(line.split("\\s+"));
            } catch (ArsenalFormatException e) {
                throw new ArsenalFormatException("line " + (i + 1) + ": " + e.getMessage());
            }
        }
        if (arsenal.armour == null) {
            throw new ArsenalFormatException("missing 'armour'");
        }
        if (arsenal.draughtCooldownSeconds == 0) {
            throw new ArsenalFormatException("missing 'potions'");
        }
        return arsenal;
    }

    private void read(String[] parts) {
        if (parts[0].equals("potions")) {
            LineOptions options = new LineOptions(parts, 1);
            draughtCooldownSeconds = options.whole("cooldown");
            options.expectNoMore();
            return;
        }
        if (parts.length < 2) {
            throw new ArsenalFormatException("expected '<entry> <id> ...'");
        }
        String id = parts[1];
        LineOptions options = new LineOptions(parts, 2);
        switch (parts[0]) {
            case "weapon" -> {
                WeaponAbility ability = ability(options);
                weapons.add(new SignatureWeapon(id, options.number("attack"), options.number("speed"),
                        options.whole("durability"), options.whole("cooldown"), ability));
            }
            case "explosive" -> {
                Payload payload = payload(options);
                explosives.add(new Explosive(id, options.number("power"), options.number("radius"),
                        options.number("self"), payload));
            }
            case "potion" -> draughts.add(new Draught(id, restores(options), options.whole("percent")));
            case "armour" -> armour = new ArmourSet(id, options.whole("helmet"), options.whole("chestplate"),
                    options.whole("leggings"), options.whole("boots"), options.whole("durability"),
                    options.number("self_blast"), options.whole("rescue_cooldown"));
            default -> throw new ArsenalFormatException("unknown entry '" + parts[0] + "'");
        }
        options.expectNoMore();
        if (!ids.add(id)) {
            throw new ArsenalFormatException("'" + id + "' is defined twice");
        }
    }

    private static WeaponAbility ability(LineOptions options) {
        String name = options.text("ability");
        return switch (name) {
            case "slam" -> new WeaponAbility.Slam(options.number("power"), options.number("reach"));
            case "lunge" -> new WeaponAbility.Lunge(options.number("power"), options.number("reach"));
            case "reap" -> new WeaponAbility.Reap(options.number("power"), options.number("reach"),
                    options.number("heal"), options.whole("most"));
            case "vent" -> new WeaponAbility.Vent(options.number("power"), options.number("reach"), options.whole("most"));
            case "chain" -> new WeaponAbility.Chain(options.number("power"), options.number("reach"),
                    options.number("jump"), options.whole("most"));
            case "frost" -> new WeaponAbility.Frost(options.number("power"), options.number("reach"), options.number("seconds"));
            case "hook" -> new WeaponAbility.Hook(options.number("power"), options.number("reach"));
            case "boomerang" -> new WeaponAbility.Boomerang(options.number("power"), options.number("reach"));
            case "scatter" -> new WeaponAbility.Scatter(options.number("power"), options.number("reach"),
                    options.whole("pieces"));
            default -> throw new ArsenalFormatException("unknown ability '" + name + "'");
        };
    }

    private static Payload payload(LineOptions options) {
        String name = options.text("effect");
        return switch (name) {
            case "blast" -> new Payload.Blast(options.number("fuse"));
            case "burn" -> new Payload.Burn(options.number("seconds"));
            case "smoke" -> new Payload.Smoke(options.number("seconds"));
            case "mine" -> new Payload.Mine(options.number("trigger"), options.number("arm"), options.number("seconds"));
            case "implode" -> new Payload.Implode(options.number("fuse"));
            default -> throw new ArsenalFormatException("unknown effect '" + name + "'");
        };
    }

    private static Draught.Restores restores(LineOptions options) {
        String name = options.text("restores");
        return switch (name) {
            case "health" -> Draught.Restores.HEALTH;
            case "mana" -> Draught.Restores.MANA;
            default -> throw new ArsenalFormatException("nothing restores '" + name + "'");
        };
    }

    public List<SignatureWeapon> weapons() {
        return List.copyOf(weapons);
    }

    public List<Explosive> explosives() {
        return List.copyOf(explosives);
    }

    public List<Draught> draughts() {
        return List.copyOf(draughts);
    }

    public int draughtCooldownSeconds() {
        return draughtCooldownSeconds;
    }

    public ArmourSet armour() {
        return armour;
    }
}
