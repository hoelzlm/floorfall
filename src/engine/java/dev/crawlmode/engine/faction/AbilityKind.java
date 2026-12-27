package dev.crawlmode.engine.faction;

import java.util.Optional;
import java.util.Set;

public enum AbilityKind {
    SHOOT("shoot", true, Set.of("range", "damage", "speed", "look")),
    LOB("lob", true, Set.of("range", "damage", "radius", "speed", "look")),
    CHARGE("charge", true, Set.of("range", "damage", "speed", "active")),
    SLAM("slam", true, Set.of("range", "damage", "radius")),
    JET("jet", true, Set.of("range", "damage", "active")),
    DETONATE("detonate", true, Set.of("range", "damage", "radius")),
    FADE("fade", true, Set.of("range", "active")),
    SCATTER("scatter", true, Set.of("range", "damage", "speed", "look")),
    GRASP("grasp", true, Set.of("range", "damage", "speed", "look")),
    POUNCE("pounce", true, Set.of("range", "damage", "speed", "active")),
    TOSS("toss", true, Set.of("range", "damage", "speed")),
    ERUPT("erupt", true, Set.of("range", "damage", "radius", "active")),
    WHIRL("whirl", true, Set.of("range", "damage", "radius", "active")),
    RIPPLE("ripple", true, Set.of("range", "damage", "radius", "active")),
    HEAL("heal", false, Set.of("radius", "effect")),
    RALLY("rally", false, Set.of("radius", "effect")),
    HATCH("hatch", false, Set.of("into", "after")),
    BROOD("brood", false, Set.of("into", "count", "uses")),
    LEAP("leap", true, Set.of("range", "damage", "radius", "active")),
    DIVE("dive", true, Set.of("range", "damage", "speed", "active")),
    VOLLEY("volley", true, Set.of("range", "damage", "speed", "look", "count")),
    SWARM("swarm", true, Set.of("range", "damage", "speed", "look")),
    PUDDLE("puddle", true, Set.of("range", "damage", "radius", "speed", "look", "lasts")),
    LASSO("lasso", true, Set.of("range", "damage", "speed", "look")),
    HOTHOUSE_CLAMP("hothouse_clamp", true, Set.of("range", "damage", "active")),
    HOTHOUSE_SWALLOW("hothouse_swallow", true, Set.of("range", "damage", "active", "breaks", "stun")),
    HOTHOUSE_NECTAR("hothouse_nectar", false, Set.of("range", "damage", "radius", "look", "lasts", "effect")),
    HOTHOUSE_SHELTER("hothouse_shelter", true, Set.of("range", "active")),
    HOTHOUSE_THREAD("hothouse_thread", false, Set.of("radius", "active", "look", "effect")),
    HOTHOUSE_LATCH("hothouse_latch", true, Set.of("range", "damage", "speed", "active", "lasts")),
    HOTHOUSE_SHEAR("hothouse_shear", true, Set.of("range", "damage")),
    HOTHOUSE_SCENT("hothouse_scent", true, Set.of("range", "damage", "radius", "speed", "look", "lasts", "effect")),
    TOPPLE("topple", true, Set.of("range", "damage", "radius", "active")),
    OVERLOAD("overload", true, Set.of("damage", "radius", "breaks", "stun")),
    RAMPAGE("rampage", true, Set.of("range", "damage", "speed", "active", "stun")),
    CLUTCH("clutch", false, Set.of("into", "count", "radius")),
    HOWL("howl", false, Set.of("into", "count")),
    IMPALE("impale", true, Set.of("damage", "radius", "speed", "active", "stun")),
    DECOYS("decoys", true, Set.of("damage", "speed", "count", "look", "active", "breaks", "stun")),
    ROCKFALL("rockfall", true, Set.of("damage", "radius", "count", "look")),
    LAST_LIGHT("last_light", true, Set.of("damage", "radius", "count")),
    HOTHOUSE_RUNNERS("hothouse_runners", true, Set.of("damage", "radius", "count", "active")),
    HOTHOUSE_INHALE("hothouse_inhale", true, Set.of("damage", "radius", "active")),
    HOTHOUSE_BELL_JAR("hothouse_bell_jar", true, Set.of("damage", "radius", "stun")),
    BUBBLE("bubble", true, Set.of("range", "damage", "speed", "look", "effect")),
    DRAG("drag", true, Set.of("range", "damage", "radius", "speed", "active")),
    GUARD("guard", true, Set.of("range", "active")),
    CLAMP("clamp", true, Set.of("range", "damage", "active", "breaks", "stun")),
    BOUNCE("bounce", true, Set.of("range", "damage", "speed", "look", "count")),
    CONDUCT("conduct", true, Set.of("range", "damage", "radius")),
    LURE("lure", true, Set.of("range", "damage", "speed", "active")),
    CRESCENDO("crescendo", true, Set.of("range", "damage", "radius", "breaks", "stun")),
    SWEEP("sweep", true, Set.of("damage", "radius", "active", "stun")),
    CAROM("carom", true, Set.of("damage", "speed", "count", "active", "stun")),
    BREAKER("breaker", true, Set.of("damage", "active", "count")),
    COLD_BOOMERANG("cold_boomerang", true, Set.of("range", "damage", "active")),
    COLD_CARVE("cold_carve", true, Set.of("range", "damage", "radius", "active", "count")),
    COLD_PRESERVE("cold_preserve", false, Set.of("radius", "active", "breaks")),
    COLD_FRAGILE("cold_fragile", true, Set.of("range", "damage", "radius", "active")),
    COLD_DELIVERY("cold_delivery", true, Set.of("range", "damage", "radius", "active", "stun")),
    COLD_SNOWBALL("cold_snowball", true, Set.of("range", "damage", "radius", "speed", "active")),
    COLD_MUSH("cold_mush", true, Set.of("range", "damage", "radius", "speed", "active", "count")),
    COLD_CHOPPING_BOARD("cold_chopping_board", true, Set.of("damage", "active", "count", "stun")),
    COLD_MISDELIVERY("cold_misdelivery", true, Set.of("damage", "radius", "active", "count", "stun")),
    COLD_AVALANCHE("cold_avalanche", true, Set.of("damage", "radius", "speed", "active", "stun")),
    RAIL_PENALTY("rail_penalty", true, Set.of("range", "damage", "active")),
    RAIL_HALT("rail_halt", true, Set.of("range", "damage", "active")),
    RAIL_REGROUP("rail_regroup", true, Set.of("range", "radius", "count", "active")),
    RAIL_BURROW("rail_burrow", true, Set.of("range", "damage", "radius", "active")),
    RAIL_SINKHOLE("rail_sinkhole", true, Set.of("range", "damage", "radius", "look", "lasts")),
    RAIL_TRAP("rail_trap", true, Set.of("range", "damage", "radius", "look", "count", "lasts")),
    RAIL_GUARD("rail_guard", true, Set.of("range", "damage", "radius", "speed", "active")),
    RAIL_WIRE("rail_wire", true, Set.of("range", "damage", "radius", "active")),
    RAIL_EXPRESS("rail_express", true, Set.of("damage", "active", "count", "stun")),
    RAIL_BREACH("rail_breach", true, Set.of("damage", "radius", "active", "count", "stun")),
    RAIL_TURNTABLE("rail_turntable", true, Set.of("range", "damage", "radius", "speed", "active")),
    FINALE_RIPOSTE("finale_riposte", true, Set.of("range", "damage", "active")),
    FINALE_WALTZ("finale_waltz", true, Set.of("range", "damage", "radius", "active")),
    FINALE_SECOND_MASK("finale_second_mask", false, Set.of("radius", "lasts")),
    FINALE_BLAZE_TRAIL("finale_blaze_trail", true, Set.of("range", "damage", "radius", "speed", "active", "look", "lasts")),
    FINALE_BURNING_GLASS("finale_burning_glass", true, Set.of("range", "damage", "radius", "speed", "active")),
    FINALE_HOT_POTATO("finale_hot_potato", true, Set.of("range", "damage", "radius", "lasts")),
    FINALE_STUDIED("finale_studied", true, Set.of("range", "active")),
    FINALE_TOWEL("finale_towel", false, Set.of("radius", "damage", "active", "look", "breaks", "stun")),
    FINALE_CHAIRS("finale_chairs", true, Set.of("damage", "radius", "count", "active", "stun")),
    FINALE_POWDER_TRAIL("finale_powder_trail", true, Set.of("damage", "radius", "count", "stun")),
    FINALE_GREATEST_HITS("finale_greatest_hits", true, Set.of("damage", "radius", "count", "active", "stun")),
    BACKLOT_SWING("backlot_swing", true, Set.of("range", "damage", "radius", "active")),
    BACKLOT_SQUIBS("backlot_squibs", true, Set.of("range", "damage", "radius", "count", "active")),
    BACKLOT_ENCORE("backlot_encore", false, Set.of("radius", "effect")),
    BACKLOT_POSE("backlot_pose", true, Set.of("range", "damage", "radius", "active", "breaks", "stun")),
    BACKLOT_SCALES("backlot_scales", true, Set.of("range", "damage", "radius", "count", "active")),
    BACKLOT_FITTING("backlot_fitting", false, Set.of("radius", "active", "breaks", "stun")),
    BACKLOT_LIMELIGHT("backlot_limelight", true, Set.of("range", "radius", "speed", "active")),
    BACKLOT_FLASH("backlot_flash", true, Set.of("range", "damage", "effect")),
    BACKLOT_CONTINUITY("backlot_continuity", true, Set.of("range", "damage", "radius", "active")),
    BACKLOT_FACADE("backlot_facade", true, Set.of("damage", "count", "active", "stun")),
    BACKLOT_STAND_IN("backlot_stand_in", true, Set.of("damage", "radius", "active", "into", "stun")),
    BACKLOT_SHOT_LIST("backlot_shot_list", true, Set.of("damage", "active", "stun")),
    SPOTLESS("spotless", true, Set.of("damage", "radius", "active", "stun")),
    PRIVATE_VIEW("private_view", true, Set.of("damage", "radius", "count", "active")),
    PRESS("press", true, Set.of("damage", "radius", "active")),
    POLARITY("polarity", true, Set.of("damage", "active")),
    REAPING("reaping", true, Set.of("damage", "count", "active")),
    HIGH_WATER("high_water", true, Set.of("damage", "radius", "active")),
    BAGGAGE_CLAIM("baggage_claim", true, Set.of("damage", "radius", "count", "active", "stun")),
    FOUR_BEATS("four_beats", true, Set.of("damage", "count", "active", "stun")),
    TURNOVER("turnover", true, Set.of("damage", "count", "active")),
    DEAD_END("dead_end", true, Set.of("damage", "radius", "active")),
    CROSSHAIR("crosshair", true, Set.of("damage", "radius", "speed", "active", "stun")),
    EIGHT_ARMS("eight_arms", true, Set.of("damage", "radius", "active", "stun")),
    STATUE_GARDEN("statue_garden", true, Set.of("damage", "radius", "count", "active", "stun")),
    TILT("tilt", true, Set.of("damage", "radius", "speed", "active", "stun")),
    BACKLOT_RECAST("backlot_recast", true, Set.of("damage", "radius", "active", "stun")),
    BACKLOT_ARC_WEB("backlot_arc_web", true, Set.of("damage", "radius", "count", "active", "stun")),
    FINALE_PANNED("finale_panned", true, Set.of("damage", "radius", "count", "stun")),
    FINALE_COUNTERWEIGHTS("finale_counterweights", true, Set.of("damage", "radius", "count", "speed", "active")),
    ;

    private final String key;
    private final boolean attack;
    private final Set<String> required;

    AbilityKind(String key, boolean attack, Set<String> required) {
        this.key = key;
        this.attack = attack;
        this.required = required;
    }

    public String key() {
        return key;
    }

    public boolean isAttack() {
        return attack;
    }

    public boolean isSignature() {
        return switch (this) {
            case TOPPLE, OVERLOAD, RAMPAGE, CLUTCH, HOWL, IMPALE, DECOYS, ROCKFALL, LAST_LIGHT, RAIL_EXPRESS, RAIL_BREACH, RAIL_TURNTABLE,
                    SWEEP, CAROM, BREAKER,
                    HOTHOUSE_RUNNERS, HOTHOUSE_INHALE, HOTHOUSE_BELL_JAR,
                    FINALE_CHAIRS, FINALE_POWDER_TRAIL, FINALE_GREATEST_HITS,
                    BACKLOT_FACADE, BACKLOT_STAND_IN, BACKLOT_SHOT_LIST,
                    COLD_CHOPPING_BOARD, COLD_MISDELIVERY, COLD_AVALANCHE -> true;
            case SPOTLESS, PRIVATE_VIEW -> true;
            case PRESS, POLARITY -> true;
            case REAPING, HIGH_WATER -> true;
            case BAGGAGE_CLAIM, FOUR_BEATS -> true;
            case TURNOVER, DEAD_END -> true;
            case CROSSHAIR, EIGHT_ARMS -> true;
            case STATUE_GARDEN, TILT -> true;
            case BACKLOT_RECAST, BACKLOT_ARC_WEB -> true;
            case FINALE_PANNED, FINALE_COUNTERWEIGHTS -> true;
            default -> false;
        };
    }

    public boolean breaksInItsWindup() {
        return this != DECOYS;
    }

    Set<String> required() {
        return required;
    }

    static Optional<AbilityKind> fromKey(String key) {
        for (AbilityKind kind : values()) {
            if (kind.key.equals(key)) {
                return Optional.of(kind);
            }
        }
        return Optional.empty();
    }
}
