package dev.crawlmode.arms;

import dev.crawlmode.combat.Monsters;
import dev.crawlmode.combat.Show;
import dev.crawlmode.combat.Targets;
import dev.crawlmode.engine.arms.Shove;
import dev.crawlmode.engine.arms.TrickAbility;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

final class Flung {
    private static final int FLIGHT_TICKS = 25;
    private static final double TOUCH = 0.5;

    private final ServerPlayer crawler;
    private final double crash;
    private final double pins;
    private final Set<Integer> bowledOver = new HashSet<>();
    private int age;

    private Flung(ServerPlayer crawler, double crash, double pins) {
        this.crawler = crawler;
        this.crash = crash;
        this.pins = pins;
    }

    static void register() {
        NeoForge.EVENT_BUS.addListener((EntityTickEvent.Post event) -> {
            if (event.getEntity() instanceof LivingEntity monster && monster.level() instanceof ServerLevel level) {
                monster.getExistingData(Arms.FLUNG).ifPresent(flung -> flung.tick(level, monster));
            }
        });
    }

    static void againstWalls(ServerPlayer crawler, LivingEntity monster, Shove shove, double crash) {
        launch(monster, monster.position().subtract(crawler.position()), shove, new Flung(crawler, crash, 0));
    }

    static void intoOthers(ServerPlayer crawler, LivingEntity monster, Shove shove, double pins) {
        launch(monster, crawler.getLookAngle(), shove, new Flung(crawler, 0, pins));
    }

    private static void launch(LivingEntity monster, Vec3 way, Shove shove, Flung flung) {
        if (monster.isAlive() && !Monsters.isBoss(monster)) {
            monster.setDeltaMovement(Vec3.ZERO);
            Targets.push(monster, way, shove);
            monster.setData(Arms.FLUNG, flung);
        }
    }

    private void tick(ServerLevel level, LivingEntity monster) {
        boolean stopped = monster.horizontalCollision;
        if (pins > 0) {
            bowlOver(level, monster);
        }
        if (crash > 0 && stopped) {
            WeaponAbilities.strike(level, monster, crawler, crawler, crash);
            Show.puff(level, ParticleTypes.CRIT, Targets.middle(monster), 20, 0.3, 0.4);
            Show.sound(monster, SoundEvents.MACE_SMASH_GROUND, 1.0F, 0.9F);
        }
        if (stopped || !monster.isAlive() || ++age > FLIGHT_TICKS) {
            monster.removeData(Arms.FLUNG);
        } else {
            Show.puff(level, ParticleTypes.CLOUD, Targets.middle(monster), 1, 0.1, 0);
        }
    }

    private void bowlOver(ServerLevel level, LivingEntity ball) {
        Vec3 middle = Targets.middle(ball);
        for (LivingEntity pin : Targets.monstersInTheOpen(level, middle, ball.getBbWidth() / 2 + TOUCH)) {
            if (pin != ball && bowledOver.add(pin.getId())) {
                WeaponAbilities.strike(level, pin, crawler, crawler, pins);
                Targets.push(pin, pin.position().subtract(ball.position()), TrickAbility.Bowl.PIN_SHOVE);
                Show.sound(pin, SoundEvents.ANVIL_LAND, 0.5F, 1.7F);
            }
        }
    }
}
