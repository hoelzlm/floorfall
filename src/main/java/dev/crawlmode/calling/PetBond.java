package dev.crawlmode.calling;

import dev.crawlmode.combat.Monsters;
import dev.crawlmode.combat.Show;
import dev.crawlmode.combat.Targets;
import dev.crawlmode.engine.Clock;
import dev.crawlmode.engine.calling.Passive;
import dev.crawlmode.npc.CrawlPet;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

final class PetBond {
    private static final String FURIOUS = "furious_until";

    private final Crew crew;

    private PetBond(Crew crew) {
        this.crew = crew;
    }

    static void register(Crew crew) {
        PetBond bond = new PetBond(crew);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOW, bond::share);
        NeoForge.EVENT_BUS.addListener(bond::onPetHurt);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOW, bond::onBlow);
        NeoForge.EVENT_BUS.addListener(bond::repeat);
    }

    private static Optional<CrawlPet> petOf(ServerPlayer crawler, double reach) {
        return crawler.level().getEntitiesOfClass(CrawlPet.class, crawler.getBoundingBox().inflate(reach),
                pet -> pet.isAlive() && !pet.isResting() && pet.isOwnedBy(crawler)).stream().findFirst();
    }

    private void share(LivingDamageEvent.Pre event) {
        if (event.getNewDamage() <= 0 || !Monsters.isMonster(event.getSource().getEntity())) {
            return;
        }
        crew.passive(event.getEntity(), Passive.Bond.class).filter(bond -> bond.share() > 0).ifPresent(bond -> {
            ServerPlayer crawler = (ServerPlayer) event.getEntity();
            petOf(crawler, bond.reach()).ifPresent(pet -> {
                float part = (float) (event.getNewDamage() * bond.share());
                event.setNewDamage(event.getNewDamage() - part);
                pet.hurtServer(crawler.level(), crawler.level().damageSources().source(Passives.CALLING_DAMAGE), part);
                Show.line(crawler.level(), ParticleTypes.HEART, Targets.middle(crawler), Targets.middle(pet), 1, 0);
            });
        });
    }

    private void onPetHurt(LivingDamageEvent.Post event) {
        if (event.getEntity() instanceof CrawlPet pet && event.getInflictedDamage() > 0 && pet.getOwner() instanceof ServerPlayer crawler) {
            crew.passive(crawler, Passive.Bond.class).filter(bond -> bond.fury() > 1).ifPresent(bond -> {
                if (Holds.isDue(crawler, FURIOUS)) {
                    Show.sound(crawler, SoundEvents.FOX_AGGRO, 1, 1);
                    Passives.tell(crawler, "message.crawlmode.calling.fury", ChatFormatting.RED);
                }
                Holds.rest(crawler, FURIOUS, Clock.ticks(bond.seconds()));
            });
        }
    }

    private void onBlow(LivingIncomingDamageEvent event) {
        Crew.striker(event).filter(crawler -> Holds.isRunning(crawler, FURIOUS)).ifPresent(crawler ->
                crew.passive(crawler, Passive.Bond.class).ifPresent(bond -> {
                    event.setAmount((float) (event.getAmount() * bond.fury()));
                    Show.puff(crawler.level(), ParticleTypes.ANGRY_VILLAGER, crawler.getEyePosition(), 2, 0.3, 0);
                }));
    }

    private void repeat(LivingDamageEvent.Post event) {
        LivingEntity monster = event.getEntity();
        if (!event.getSource().is(DamageTypes.PLAYER_ATTACK) || !Monsters.isMonster(monster) || !monster.isAlive()) {
            return;
        }
        crew.passive(event.getSource().getEntity(), Passive.Bond.class).filter(bond -> bond.echo() > 0).ifPresent(bond -> {
            ServerPlayer crawler = (ServerPlayer) event.getSource().getEntity();
            float damage = (float) (event.getInflictedDamage() * bond.echo());
            petOf(crawler, bond.reach()).filter(pet -> pet.canAttack(monster)).ifPresent(pet -> crew.later().in(4, () -> {
                if (monster.isAlive() && pet.isAlive()) {
                    pet.setTarget(monster);
                    monster.damageCooldownTime = 0;
                    monster.hurtServer(crawler.level(), crawler.level().damageSources().mobAttack(pet), damage);
                    Show.puff(crawler.level(), ParticleTypes.CRIT, Targets.middle(monster), 10, 0.3, 0.2);
                    Show.sound(pet, SoundEvents.FOX_BITE, 1.2F, 1);
                }
            }));
        });
    }
}
