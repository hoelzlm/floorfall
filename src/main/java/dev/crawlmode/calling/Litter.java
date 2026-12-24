package dev.crawlmode.calling;

import dev.crawlmode.combat.Show;
import dev.crawlmode.combat.Targets;
import dev.crawlmode.engine.Clock;
import dev.crawlmode.engine.calling.Passive;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.item.ItemTossEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

final class Litter {
    private static final String AGAIN = "tosses_again_at";
    private static final int FLIES_FOR = 16;
    private static final int LOST_AFTER = 80;
    private static final int NOT_YET = 200;
    private static final double RETURNS_AT = 0.9;
    private static final double CAUGHT_WITHIN = 1.5;
    private static final double KEPT = 0.85;
    private static final double WIDTH = 0.35;

    private static final class Flight {
        private final ServerPlayer thrower;
        private final ItemEntity item;
        private final double damage;
        private final Set<LivingEntity> hit = new HashSet<>();
        private int ticks;
        private boolean returning;

        private Flight(ServerPlayer thrower, ItemEntity item, double damage) {
            this.thrower = thrower;
            this.item = item;
            this.damage = damage;
        }
    }

    private final Crew crew;
    private final List<Flight> flights = new ArrayList<>();

    private Litter(Crew crew) {
        this.crew = crew;
    }

    static void register(Crew crew) {
        Litter litter = new Litter(crew);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOW, litter::onToss);
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event) -> litter.flights.removeIf(litter::fly));
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> litter.flights.clear());
    }

    private void onToss(ItemTossEvent event) {
        crew.passive(event.getPlayer(), Passive.Toss.class).filter(toss -> Holds.isDue(event.getPlayer(), AGAIN)).ifPresent(toss -> {
            ServerPlayer crawler = (ServerPlayer) event.getPlayer();
            if (crawler.isDeadOrDying() || crawler.isShiftKeyDown() || crew.hooks().isChoosing(crawler.getUUID())) {
                return;
            }
            Holds.rest(crawler, AGAIN, Clock.ticks(toss.every()));
            ItemEntity item = event.getEntity();
            item.setPos(crawler.getEyePosition().subtract(0, 0.3, 0));
            item.setDeltaMovement(crawler.getLookAngle().scale(toss.speed()));
            item.setNoGravity(true);
            item.setPickUpDelay(NOT_YET);
            flights.add(new Flight(crawler, item, toss.times() * damageOf(item.getItem())));
            Show.sound(crawler, SoundEvents.TRIDENT_THROW, 1, 1.4F);
        });
    }

    private static double damageOf(ItemStack stack) {
        double[] damage = {1};
        stack.forEachModifier(EquipmentSlot.MAINHAND, (attribute, modifier) -> {
            if (attribute.is(Attributes.ATTACK_DAMAGE) && modifier.operation() == AttributeModifier.Operation.ADD_VALUE) {
                damage[0] += modifier.amount();
            }
        });
        return Math.max(1, damage[0]);
    }

    private boolean fly(Flight flight) {
        ItemEntity item = flight.item;
        Passive.Toss toss = crew.passive(flight.thrower, Passive.Toss.class).orElse(null);
        if (item.isRemoved()) {
            return true;
        }
        if (toss == null || flight.thrower.isRemoved() || flight.thrower.isDeadOrDying() || flight.thrower.level() != item.level()) {
            return drop(flight);
        }
        flight.ticks++;
        if (flight.returning) {
            return comeBack(flight);
        }
        hitAlongTheWay(flight, toss);
        boolean done = flight.ticks > FLIES_FOR || item.horizontalCollision || item.verticalCollision || item.onGround()
                || flight.hit.size() >= Math.max(1, toss.through());
        if (done && toss.pin() > 0) {
            item.setDeltaMovement(Vec3.ZERO);
            return drop(flight);
        }
        flight.returning = done;
        return false;
    }

    private static boolean drop(Flight flight) {
        flight.item.noPhysics = false;
        flight.item.setNoGravity(false);
        flight.item.setDefaultPickUpDelay();
        return true;
    }

    private static void hitAlongTheWay(Flight flight, Passive.Toss toss) {
        ServerPlayer crawler = flight.thrower;
        ServerLevel level = crawler.level();
        Vec3 at = Targets.middle(flight.item);
        Vec3 before = flight.ticks == 1 ? crawler.getEyePosition() : at.subtract(flight.item.getDeltaMovement());
        List<LivingEntity> met = Targets.monstersBetween(level, before, at, WIDTH).stream()
                .sorted(Comparator.comparingDouble(crawler::distanceToSqr)).toList();
        for (LivingEntity monster : met) {
            if (flight.hit.size() < Math.max(1, toss.through()) && flight.hit.add(monster)) {
                double damage = flight.damage * Math.pow(KEPT, flight.hit.size() - 1);
                monster.hurtServer(level, Passives.harm(level, crawler), (float) damage);
                Holds.hold(monster, toss.pin());
                Show.puff(level, ParticleTypes.CRIT, Targets.middle(monster), 14, 0.3, 0.3);
                Show.sound(level, monster.position(), SoundEvents.TRIDENT_HIT, 1.2F, 1);
            }
        }
    }

    private static boolean comeBack(Flight flight) {
        ItemEntity item = flight.item;
        Vec3 way = Targets.middle(flight.thrower).subtract(Targets.middle(item));
        if (way.length() <= CAUGHT_WITHIN || flight.ticks > LOST_AFTER) {
            item.setPos(flight.thrower.position());
            item.setDeltaMovement(Vec3.ZERO);
            item.noPhysics = false;
            item.setNoGravity(false);
            item.setNoPickUpDelay();
            return true;
        }
        item.noPhysics = true;
        item.setDeltaMovement(way.normalize().scale(RETURNS_AT));
        item.needsSync = true;
        return false;
    }
}
