package dev.crawlmode.engine.calling;

import java.util.Locale;
import java.util.Optional;
import java.util.stream.Stream;

public enum Deed {
    KILL,
    BARE_KILL,
    RANGED_KILL,
    EXPLOSION_KILL,
    SPELL_CAST,
    OWN_BLAST,
    CLOSE_CALL,
    ROOM,
    SILLY,
    MEAL,
    BURNING_KILL,
    JUMP,
    BLOCK,
    PURCHASE,
    SPONSOR_CRATE,
    ELITE_KILL,
    WEAPON_KIND,
    UNBOXING,
    BARE_SKIN,
    DRINK,
    BOSS_KILL,
    PET_KILL,
    TALK,
    OUT_OF_MANA,
    FALL,
    SPELL_KILL,
    LITTER,
    HIT,
    DOUBLE_KILL,
    SPRINT;

    String key() {
        return name().toLowerCase(Locale.ROOT).replace('_', '-');
    }

    static Optional<Deed> fromKey(String key) {
        return Stream.of(values()).filter(deed -> deed.key().equals(key)).findFirst();
    }
}
