package dev.crawlmode.magic;

import dev.crawlmode.combat.Monsters;
import dev.crawlmode.engine.magic.SpellEffects;
import java.util.Optional;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

final class HexRules {
    private static final int CREDIT_LASTS = 100;

    private HexRules() {}

    static void register() {
        NeoForge.EVENT_BUS.addListener(HexRules::stopTheClock);
        NeoForge.EVENT_BUS.addListener(HexRules::weighHarm);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, HexRules::endTheBreak);
        NeoForge.EVENT_BUS.addListener(HexRules::afterHarm);
        NeoForge.EVENT_BUS.addListener(HexRules::chooseTarget);
        NeoForge.EVENT_BUS.addListener(HexRules::letNothingStick);
    }

    private static void stopTheClock(EntityTickEvent.Pre event) {
        if (event.getEntity() instanceof LivingEntity monster && monster.isAlive() && Hexes.has(monster, Hex.PAUSED)) {
            monster.damageCooldownTime = Math.max(0, monster.damageCooldownTime - 1);
            event.setCanceled(true);
        }
    }

    private static void weighHarm(LivingIncomingDamageEvent event) {
        Entity attacker = event.getSource().getEntity();
        LivingEntity victim = event.getEntity();
        if (attacker != null && attacker != victim) {
            Optional<Hold> employer = Hexes.on(attacker, Hex.TURNED);
            if (Hexes.has(attacker, Hex.CRITTER) || employer.isPresent() && !Monsters.isMonster(victim)) {
                event.setCanceled(true);
                return;
            }
            employer.ifPresent(hold -> victim.setLastHurtByPlayer(hold.by().caster(), CREDIT_LASTS));
        }
        Hexes.on(victim, Hex.MARKED).ifPresent(hold -> event.setAmount(
                (float) (event.getAmount() * SpellEffects.markedHarm(hold.strength(), Monsters.isBoss(victim)))));
    }

    private static void endTheBreak(LivingIncomingDamageEvent event) {
        Entity attacker = event.getSource().getEntity();
        if (Monsters.isMonster(event.getEntity())) {
            Hexes.on(attacker instanceof OwnableEntity pet ? pet.getOwner() : attacker, Hex.VEILED).ifPresent(hold -> hold.by().discard());
        }
    }

    private static void afterHarm(LivingDamageEvent.Post event) {
        LivingEntity victim = event.getEntity();
        if (event.getHealthDamage() > 0 && victim.level() instanceof ServerLevel level) {
            Hexes.on(victim, Hex.CRITTER).ifPresent(hold -> hold.by().discard());
            Hexes.on(victim, Hex.LINKED).ifPresent(hold -> hold.by().onceAtATime(() -> HexSpells.share(level, hold, victim, event.getHealthDamage())));
        }
    }

    private static void chooseTarget(LivingChangeTargetEvent event) {
        LivingEntity target = event.getNewAboutToBeSetTarget();
        LivingEntity monster = event.getEntity();
        if (target == null || !Monsters.isMonster(monster)) {
            return;
        }
        if (Hexes.has(monster, Hex.CRITTER) || Hexes.has(target, Hex.VEILED) && !Monsters.isBoss(monster)) {
            event.setCanceled(true);
        } else if (Hexes.isTurned(monster)) {
            event.setCanceled(!Monsters.isMonster(target));
        } else if (target instanceof Player) {
            Hexes.on(monster, Hex.LURED).ifPresent(hold -> event.setNewAboutToBeSetTarget(hold.focus()));
        }
    }

    private static void letNothingStick(MobEffectEvent.Applicable event) {
        if (event.getEffectInstance().getEffect().value().getCategory() == MobEffectCategory.HARMFUL
                && Hexes.has(event.getEntity(), Hex.SPOTLESS)) {
            event.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
        }
    }
}
