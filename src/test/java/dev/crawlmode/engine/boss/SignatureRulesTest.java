package dev.crawlmode.engine.boss;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.crawlmode.engine.faction.Ability;
import dev.crawlmode.engine.faction.OptionLine;
import org.junit.jupiter.api.Test;

class SignatureRulesTest {
    @Test
    void aRampageCrashesOnceSomethingStopsIt() {
        Ability rampage = Ability.parse(OptionLine.parse(
                "ability run rampage cooldown=40 windup=30 range=0-12 damage=5 speed=1 active=20 stun=60 particle=minecraft:flame sound=minecraft:entity.blaze.shoot"));
        assertTrue(SignatureRules.rampageCrashes(rampage, 3, 0.2));
        assertFalse(SignatureRules.rampageCrashes(rampage, 3, 0.4));
        assertFalse(SignatureRules.rampageCrashes(rampage, 2, 0), "it needs a moment to get going");
    }

    @Test
    void anImpaleLeavesTimeToDodge() {
        Ability impale = Ability.parse(OptionLine.parse(
                "ability sting impale cooldown=40 windup=50 damage=5 radius=2 speed=1 active=20 stun=60 particle=minecraft:flame sound=minecraft:entity.blaze.shoot"));
        assertEquals(34, SignatureRules.impaleLocksAt(impale));
    }
}
