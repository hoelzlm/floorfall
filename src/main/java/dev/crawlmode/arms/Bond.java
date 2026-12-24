package dev.crawlmode.arms;

import dev.crawlmode.combat.Monsters;
import dev.crawlmode.combat.Show;
import dev.crawlmode.combat.Targets;
import dev.crawlmode.engine.Clock;
import dev.crawlmode.engine.arms.LastingAbility;
import java.util.List;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

final class Bond {
    private static final DustParticleOptions TAPE = new DustParticleOptions(0xD8262E, 0.8F);
    private static final int SHOWN_EVERY = 5;

    private final LastingAbility.Bind terms;
    private final List<LivingEntity> members;
    private final long until;
    private float healthBefore;
    private boolean passingOn;

    private Bond(LastingAbility.Bind terms, List<LivingEntity> members, long until) {
        this.terms = terms;
        this.members = members;
        this.until = until;
    }

    static void register() {
        NeoForge.EVENT_BUS.addListener((EntityTickEvent.Post event) -> {
            if (event.getEntity() instanceof LivingEntity monster && monster.level() instanceof ServerLevel level) {
                monster.getExistingData(Arms.BOND).ifPresent(bond -> bond.tick(level, monster));
            }
        });
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, (LivingDamageEvent.Pre event) ->
                event.getEntity().getExistingData(Arms.BOND).filter(bond -> !bond.passingOn)
                        .ifPresent(bond -> bond.healthBefore = event.getEntity().getHealth()));
        NeoForge.EVENT_BUS.addListener((LivingDamageEvent.Post event) -> {
            Entity striker = event.getSource().getEntity();
            if (striker != null && !Monsters.isMonster(striker) && event.getEntity().level() instanceof ServerLevel level) {
                event.getEntity().getExistingData(Arms.BOND).ifPresent(bond ->
                        bond.passOn(level, event.getEntity(), striker, event.getInflictedDamage()));
            }
        });
    }

    static void tie(ServerLevel level, List<LivingEntity> monsters, LastingAbility.Bind terms) {
        Bond bond = new Bond(terms, List.copyOf(monsters), level.getGameTime() + Clock.ticks(terms.seconds()));
        monsters.forEach(monster -> monster.setData(Arms.BOND, bond));
    }

    private void tick(ServerLevel level, LivingEntity monster) {
        if (level.getGameTime() >= until) {
            monster.removeData(Arms.BOND);
        } else if (level.getGameTime() % SHOWN_EVERY == 0 && members.getFirst() != monster && members.getFirst().isAlive()) {
            Show.line(level, TAPE, Targets.middle(members.getFirst()), Targets.middle(monster));
        }
    }

    private void passOn(ServerLevel level, LivingEntity victim, Entity striker, double damage) {
        double share = terms.passedOn(Math.min(damage, healthBefore));
        if (passingOn || share <= 0 || level.getGameTime() >= until) {
            return;
        }
        passingOn = true;
        Vec3 from = Targets.middle(victim);
        for (LivingEntity other : members) {
            if (other != victim && other.isAlive() && other.level() == level && Targets.distance(other, from) <= LastingAbility.Bind.LENGTH
                    && Targets.isOpen(level, from, other)) {
                WeaponAbilities.strike(level, other, striker, striker, share);
                Show.line(level, TAPE, from, Targets.middle(other));
            }
        }
        Show.sound(victim, SoundEvents.WOOL_BREAK, 1.0F, 1.5F);
        passingOn = false;
    }
}
