package dev.crawlmode.calling;

import dev.crawlmode.combat.Monsters;
import dev.crawlmode.combat.Show;
import dev.crawlmode.combat.Targets;
import dev.crawlmode.engine.calling.Passive;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

final class Sidesteps {
    private static final String AGAIN = "sidesteps_again_at";
    private static final double PARTNER_WITHIN = 4;
    private static final double BEHIND = 0.9;
    private static final double TURNS_IN = 1;

    private final Crew crew;

    private Sidesteps(Crew crew) {
        this.crew = crew;
    }

    static void register(Crew crew) {
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, new Sidesteps(crew)::onIncoming);
    }

    static int emptySlots(LivingEntity crawler) {
        return (int) Arrays.stream(EquipmentSlot.values())
                .filter(slot -> slot.getType() == EquipmentSlot.Type.HUMANOID_ARMOR && crawler.getItemBySlot(slot).isEmpty()).count();
    }

    private void onIncoming(LivingIncomingDamageEvent event) {
        if (!(event.getSource().getEntity() instanceof LivingEntity attacker) || !Monsters.isMonster(attacker) || event.getAmount() <= 0
                || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return;
        }
        crew.passive(event.getEntity(), Passive.Sidestep.class).filter(dance -> Holds.isDue(event.getEntity(), AGAIN)).ifPresent(dance -> {
            ServerPlayer crawler = (ServerPlayer) event.getEntity();
            event.setCanceled(true);
            Holds.rest(crawler, AGAIN, dance.ticks(emptySlots(crawler)));
            Show.puff(crawler.level(), ParticleTypes.POOF, Targets.middle(crawler), 14, 0.3, 0.05);
            Show.sound(crawler, SoundEvents.PLAYER_ATTACK_NODAMAGE, 1.4F, 1.6F);
            Passives.tell(crawler, "message.crawlmode.calling.sidestep", ChatFormatting.LIGHT_PURPLE);
            if (dance.behind()) {
                slipBehind(crawler, attacker);
            }
            if (dance.partner()) {
                float damage = event.getAmount();
                crew.later().in(1, () -> swapPartners(crawler, attacker, damage));
            }
        });
    }

    private static void slipBehind(ServerPlayer crawler, LivingEntity attacker) {
        Vec3 back = Vec3.directionFromRotation(0, attacker.getYRot()).scale(-(attacker.getBbWidth() / 2 + BEHIND));
        Vec3 spot = attacker.position().add(back);
        if (attacker.distanceTo(crawler) <= PARTNER_WITHIN
                && crawler.level().noCollision(crawler, crawler.getBoundingBox().move(spot.subtract(crawler.position())))
                && Targets.untilBlocked(crawler, Targets.middle(attacker), Targets.middle(attacker).add(back)).distanceTo(
                        Targets.middle(attacker).add(back)) < 0.1) {
            crawler.teleportTo(crawler.level(), spot.x, spot.y, spot.z, Set.of(), attacker.getYRot(), crawler.getXRot(), false);
            crawler.resetFallDistance();
        }
        Holds.hold(attacker, TURNS_IN);
    }

    private static void swapPartners(ServerPlayer crawler, LivingEntity attacker, float damage) {
        Targets.monstersInTheOpen(crawler.level(), crawler.getEyePosition(), PARTNER_WITHIN).stream()
                .filter(monster -> monster != attacker).min(Comparator.comparingDouble(crawler::distanceToSqr)).ifPresent(partner -> {
                    partner.hurtServer(crawler.level(), Passives.harm(crawler.level(), crawler), damage);
                    Show.line(crawler.level(), ParticleTypes.CRIT, Targets.middle(attacker), Targets.middle(partner));
                });
    }
}
