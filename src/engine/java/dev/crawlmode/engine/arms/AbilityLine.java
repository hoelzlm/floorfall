package dev.crawlmode.engine.arms;

import dev.crawlmode.engine.content.DataFormatException;

final class AbilityLine {
    private AbilityLine() {}

    static WeaponAbility read(LineOptions options) {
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
            case "ricochet" -> new WeaponAbility.Ricochet(options.number("power"), options.number("reach"),
                    options.whole("bounces"), options.number("gain"));
            case "scatter" -> new WeaponAbility.Scatter(options.number("power"), options.number("reach"),
                    options.whole("pieces"));
            case "brace" -> new HeldAbility.Brace(options.number("power"), options.number("reach"),
                    options.number("seconds"), options.number("length"));
            case "parry" -> new HeldAbility.Parry(options.number("power"), options.number("seconds"),
                    options.number("returns"), options.number("most"), options.number("stun"));
            case "evict" -> new HeldAbility.Evict(options.number("power"), options.number("reach"), options.number("crash"));
            case "beam" -> new HeldAbility.Beam(options.number("power"), options.number("reach"),
                    options.number("seconds"), options.number("rise"));
            case "yoyo" -> new HeldAbility.YoYo(options.number("power"), options.number("reach"), options.number("seconds"));
            case "bowl" -> new TrickAbility.Bowl(options.number("power"), options.number("reach"), options.number("pins"));
            case "verdict" -> new TrickAbility.Verdict(options.number("power"), options.number("reach"), options.number("below"));
            case "hush" -> new TrickAbility.Hush(options.number("power"), options.number("reach"), options.number("seconds"));
            case "updraft" -> new TrickAbility.Updraft(options.number("power"), options.number("reach"), options.number("seconds"));
            case "swap" -> new TrickAbility.Swap(options.number("power"), options.number("reach"));
            case "recoil" -> new TrickAbility.Recoil(options.number("power"), options.number("reach"), options.number("kick"));
            case "dispatch" -> new TrickAbility.Dispatch(options.number("power"), options.number("reach"));
            case "engulf" -> new TrickAbility.Engulf(options.number("power"), options.number("reach"), options.number("width"),
                    options.number("seconds"));
            case "chord" -> new TrickAbility.Chord(options.number("power"), options.number("reach"),
                    options.number("beat"), options.number("slack"));
            case "mince" -> new ColdAbility.Mince(options.number("power"), options.number("reach"), options.number("last"));
            case "roll_up" -> new ColdAbility.RollUp(options.number("power"), options.number("reach"), options.number("grows"));
            case "drop_off" -> new ColdAbility.DropOff(options.number("power"), options.number("reach"),
                    options.number("radius"), options.number("stun"));
            case "medley" -> new FinaleAbility.Medley(options.number("power"), options.number("reach"), options.number("near"), options.number("last"));
            case "dance" -> new FinaleAbility.Dance(options.number("power"), options.number("reach"),
                    options.number("seconds"), options.number("rise"));
            case "trail" -> new FinaleAbility.Trail(options.number("power"), options.number("reach"), options.number("radius"));
            case "mark" -> new LastingAbility.Mark(options.number("power"), options.number("reach"), options.number("seconds"));
            case "settle" -> new LastingAbility.Settle(options.number("power"), options.number("reach"), options.number("marked"));
            case "perform" -> new LastingAbility.Perform(options.number("power"), options.number("reach"), options.number("heal"));
            case "vanish" -> new LastingAbility.Vanish(options.number("power"), options.number("seconds"));
            case "bind" -> new LastingAbility.Bind(options.number("reach"), options.number("seconds"),
                    options.number("share"), options.whole("most"));
            case "postpone" -> new LastingAbility.Postpone(options.number("seconds"), options.number("share"),
                    options.number("forgives"));
            case "rally" -> new GardenAbility.Rally(options.number("power"), options.number("reach"),
                    options.number("grows"), options.number("seconds"));
            case "jar" -> new GardenAbility.Jar(options.number("power"), options.number("reach"),
                    options.number("seconds"), options.number("shards"));
            case "replay" -> new StageAbility.Replay(options.number("reach"), options.number("seconds"), options.number("share"));
            case "front" -> new StageAbility.Front(options.number("power"), options.number("reach"), options.number("seconds"));
            default -> throw new DataFormatException("unknown ability '" + name + "'");
        };
    }
}
