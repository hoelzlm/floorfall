package dev.crawlmode.engine.arms;

import dev.crawlmode.engine.content.DataFile;
import dev.crawlmode.engine.content.DataFormatException;
import java.io.Reader;
import java.io.StringReader;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class Arsenal {
    private static final String RESOURCE = "/data/crawlmode/arms/arms.txt";

    private final List<SignatureWeapon> weapons = new ArrayList<>();
    private final List<Explosive> explosives = new ArrayList<>();
    private final List<Draught> draughts = new ArrayList<>();
    private final List<Trinket> trinkets = new ArrayList<>();
    private final Set<String> ids = new HashSet<>();
    private int draughtCooldownSeconds;
    private final List<ArmourSet> armour = new ArrayList<>();

    private Arsenal() {}

    public static Arsenal shipped() {
        return load(new StringReader(DataFile.read(RESOURCE).text()));
    }

    public static Arsenal load(Reader reader) {
        Arsenal arsenal = new Arsenal();
        DataFile.of("arms.txt", reader).forEachLine(line -> arsenal.read(line.split("\\s+")));
        if (arsenal.armour.isEmpty()) {
            throw new DataFormatException("missing 'armour'");
        }
        if (arsenal.draughtCooldownSeconds == 0) {
            throw new DataFormatException("missing 'potions'");
        }
        arsenal.requireThatNoPotionOutlastsTheCooldown();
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
            throw new DataFormatException("expected '<entry> <id> ...'");
        }
        String id = parts[1];
        LineOptions options = new LineOptions(parts, 2);
        switch (parts[0]) {
            case "weapon" -> {
                WeaponAbility ability = AbilityLine.read(options);
                weapons.add(new SignatureWeapon(id, options.number("attack"), options.number("speed"),
                        options.whole("durability"), options.whole("cooldown"), ability));
            }
            case "explosive" -> {
                Payload payload = payload(options);
                explosives.add(new Explosive(id, options.number("power"), options.number("radius"),
                        options.numberOrNone("self"), payload));
            }
            case "potion" -> draughts.add(new Draught(id, sip(options)));
            case "armour" -> armour.add(new ArmourSet(id, options.whole("helmet"), options.whole("chestplate"),
                    options.whole("leggings"), options.whole("boots"), options.whole("durability"), power(options)));
            case "trinket" -> trinkets.add(new Trinket(id, charm(options)));
            default -> throw new DataFormatException("unknown entry '" + parts[0] + "'");
        }
        options.expectNoMore();
        if (!ids.add(id)) {
            throw new DataFormatException("'" + id + "' is defined twice");
        }
    }

    private static Payload payload(LineOptions options) {
        String name = options.text("effect");
        return switch (name) {
            case "blast" -> new Payload.Blast(options.number("fuse"));
            case "burn" -> new Payload.Burn(options.number("seconds"));
            case "smoke" -> new Payload.Smoke(options.number("seconds"));
            case "mine" -> new Payload.Mine(options.number("trigger"), options.number("arm"), options.number("seconds"));
            case "implode" -> new Payload.Implode(options.number("fuse"));
            case "cling" -> new Payload.Cling(options.number("fuse"));
            case "roll" -> new Payload.Roll(options.number("speed"), options.number("seconds"), options.number("ram"));
            case "cluster" -> new Payload.Cluster(options.number("fuse"), options.whole("pieces"));
            case "cue" -> new Payload.Cue(options.number("seconds"), options.whole("most"));
            case "flash" -> new Payload.Flash(options.number("fuse"), options.number("seconds"));
            case "heal" -> new Payload.Heal(options.number("each"), options.number("most"));
            case "disarm" -> new Payload.Disarm(options.number("seconds"), options.number("share"), options.number("boss"));
            case "tips" -> new Payload.Tips(options.number("fuse"), options.whole("times"));
            case "gas" -> new Payload.Gas(options.number("seconds"));
            case "runner" -> new Payload.Runner(options.number("speed"), options.number("reach"), options.number("seconds"));
            default -> throw new DataFormatException("unknown effect '" + name + "'");
        };
    }

    private static Sip sip(LineOptions options) {
        String name = options.text("gives");
        return switch (name) {
            case "health" -> new Sip.Health(options.number("percent"));
            case "mana" -> new Sip.Mana(options.number("percent"));
            case "courage" -> new Sip.Courage(options.number("seconds"), options.number("each"), options.number("most"), options.number("reach"));
            case "shrink" -> new Sip.Shrink(options.number("seconds"), options.number("size"), options.number("faster"));
            case "breath" -> new Sip.Breath(options.number("seconds"), options.number("power"), options.number("reach"), options.number("every"));
            case "statue" -> new Sip.Statue(options.number("seconds"), options.share("softer"));
            case "rush" -> new Sip.Rush(options.number("seconds"), options.number("swings"), options.number("steps"), options.number("crash"));
            case "climb" -> new Sip.Climb(options.number("seconds"), options.number("speed"));
            default -> throw new DataFormatException("no potion gives '" + name + "'");
        };
    }

    private static SetPower power(LineOptions options) {
        String name = options.text("gives");
        return switch (name) {
            case "rescue" -> new SetPower.Rescue(options.number("self_blast"), options.whole("cooldown"));
            case "drums" -> new SetPower.Drums(options.number("blocks"), options.number("power"), options.number("reach"));
            case "couch" -> new SetPower.Couch(options.number("seconds"), options.share("softer"));
            case "duet" -> new SetPower.Duet(options.whole("mana"), options.number("every"), options.number("share"), options.number("most"));
            case "dive" -> new SetPower.Dive(options.number("below"), options.number("power"), options.number("reach"), options.whole("cooldown"));
            default -> throw new DataFormatException("no armour gives '" + name + "'");
        };
    }

    private static Charm charm(LineOptions options) {
        String name = options.text("gives");
        return switch (name) {
            case "mitt" -> new Charm.Mitt(options.number("every"));
            case "magnet" -> new Charm.Magnet(options.number("reach"), options.number("speed"));
            case "mirror" -> new Charm.Mirror(options.share("softer"), options.number("reach"));
            case "squeak" -> new Charm.Squeak(options.number("reach"), options.number("every"));
            case "warranty" -> new Charm.Warranty(options.number("every"));
            case "overtime" -> new Charm.Overtime(options.number("seconds"));
            case "insurance" -> new Charm.Insurance(options.share("share"), options.whole("coins"));
            case "pouch" -> new Charm.Pouch(options.number("power"), options.number("every"), options.number("reach"));
            case "peels" -> new Charm.Peels(options.number("every"), options.number("seconds"), options.whole("most"), options.number("slip"));
            case "straw" -> new Charm.Straw(options.number("times"), options.number("reach"));
            case "record" -> new Charm.Record(options.number("each"), options.number("most"));
            case "spring" -> new Charm.Spring(options.number("power"), options.number("most"), options.number("lift"), options.number("every"));
            default -> throw new DataFormatException("no trinket gives '" + name + "'");
        };
    }

    private void requireThatNoPotionOutlastsTheCooldown() {
        for (Draught draught : draughts) {
            if (draught.sip() instanceof Sip.Lasting lasting && lasting.secondsWithAftermath() >= draughtCooldownSeconds) {
                throw new DataFormatException("'" + draught.id() + "' lasts longer than the cooldown of the potions");
            }
        }
    }

    public List<SignatureWeapon> weapons() {
        return List.copyOf(weapons);
    }

    public List<Explosive> explosives() {
        return List.copyOf(explosives);
    }

    public <T extends Sip> T sip(Class<T> kind) {
        return draughts.stream().map(Draught::sip).filter(kind::isInstance).map(kind::cast).findFirst().orElseThrow();
    }

    public List<Draught> draughts() {
        return List.copyOf(draughts);
    }

    public int draughtCooldownSeconds() {
        return draughtCooldownSeconds;
    }

    public List<ArmourSet> armour() {
        return List.copyOf(armour);
    }

    public <T extends SetPower> T power(Class<T> kind) {
        return armour.stream().map(ArmourSet::power).filter(kind::isInstance).map(kind::cast).findFirst().orElseThrow();
    }

    public List<Trinket> trinkets() {
        return List.copyOf(trinkets);
    }
}
