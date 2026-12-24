package dev.crawlmode.arms;

import dev.crawlmode.combat.Monsters;
import dev.crawlmode.combat.Show;
import dev.crawlmode.combat.Targets;
import dev.crawlmode.creature.ColdProp;
import dev.crawlmode.creature.CrawlCreature;
import dev.crawlmode.engine.Clock;
import dev.crawlmode.engine.arms.ColdAbility;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.IntPredicate;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

final class ColdArms {
    private static final double CHEST_HIGH = 1;
    private static final double ROW_HEIGHT = 2.5;
    private static final double SHORTEST_ROLL = 0.5;
    private static final double STARTS_AHEAD = 1;
    private static final double OFF_THE_WALL = 0.3;
    private static final double AIMED_AT = 0.4;
    private static final double DEEPEST = 12;
    private static final double DROPS_FROM = 7;
    private static final double CRATE = 0.7;

    private ColdArms() {}

    static final class Chores {
        private final List<Chore> open = new ArrayList<>();
    }

    private static final class Chore {
        private final IntPredicate goesOn;
        private int tick;

        private Chore(IntPredicate goesOn) {
            this.goesOn = goesOn;
        }

        private boolean isDone() {
            return !goesOn.test(tick++);
        }
    }

    static void register() {
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post event) -> {
            if (event.getEntity() instanceof ServerPlayer crawler) {
                crawler.getExistingData(Arms.CHORES).ifPresent(chores -> chores.open.removeIf(chore -> !crawler.isAlive() || chore.isDone()));
            }
        });
    }

    static boolean perform(ColdAbility ability, ServerLevel level, ServerPlayer crawler) {
        return switch (ability) {
            case ColdAbility.Mince mince -> mince(mince, level, crawler);
            case ColdAbility.RollUp rollUp -> rollUp(rollUp, level, crawler);
            case ColdAbility.DropOff dropOff -> dropOff(dropOff, level, crawler);
        };
    }

    private static boolean start(ServerPlayer crawler, ServerLevel level, IntPredicate goesOn) {
        crawler.getData(Arms.CHORES).open.add(new Chore(tick -> crawler.level() == level && goesOn.test(tick)));
        return true;
    }

    private static boolean mince(ColdAbility.Mince mince, ServerLevel level, ServerPlayer crawler) {
        Vec3 ahead = Vec3.directionFromRotation(0, crawler.getYRot());
        Vec3 from = crawler.position().add(0, CHEST_HIGH, 0);
        return start(crawler, level, tick -> {
            int chop = tick / ColdAbility.Mince.TICKS_BETWEEN;
            if (tick % ColdAbility.Mince.TICKS_BETWEEN == 0) {
                chop(mince, chop, level, crawler, from, ahead);
            }
            return !mince.isLast(chop);
        });
    }

    private static void chop(ColdAbility.Mince mince, int chop, ServerLevel level, ServerPlayer crawler, Vec3 from, Vec3 ahead) {
        Vec3 side = ahead.yRot((float) Math.PI / 2);
        for (LivingEntity monster : Targets.monstersInTheOpen(level, from, mince.reach() + 1)) {
            Vec3 off = monster.position().subtract(from);
            if (Math.abs(off.y) <= ROW_HEIGHT && mince.falls(chop, off.dot(ahead), off.dot(side))) {
                monster.damageCooldownTime = 0;
                WeaponAbilities.strike(level, monster, crawler, crawler, mince.damage(chop));
                if (mince.isLast(chop)) {
                    Targets.push(monster, ahead, ColdAbility.Mince.SHOVE);
                }
            }
        }
        double row = mince.reach() / ColdAbility.Mince.CHOPS;
        Vec3 middle = from.add(ahead.scale((chop + 0.5) * row)).subtract(0, CHEST_HIGH / 2, 0);
        Vec3 half = side.scale(ColdAbility.Mince.HALF_WIDTH);
        Show.line(level, ParticleTypes.CRIT, middle.subtract(half), middle.add(half));
        Show.puff(level, ParticleTypes.SWEEP_ATTACK, middle.add(0, CHEST_HIGH / 2, 0), 2, 0.6, 0);
        Show.sound(level, middle, SoundEvents.ANVIL_LAND, 0.5F, 1.2F - 0.25F * chop);
    }

    private static boolean rollUp(ColdAbility.RollUp rollUp, ServerLevel level, ServerPlayer crawler) {
        Vec3 ahead = Vec3.directionFromRotation(0, crawler.getYRot());
        Vec3 chest = crawler.position().add(0, CHEST_HIGH, 0);
        double way = Targets.untilBlocked(crawler, chest, chest.add(ahead.scale(rollUp.reach()))).distanceTo(chest) - STARTS_AHEAD - OFF_THE_WALL;
        if (way < SHORTEST_ROLL) {
            return false;
        }
        Vec3 from = crawler.position().add(ahead.scale(STARTS_AHEAD));
        ColdProp ball = ColdProp.show(level, ColdProp.Form.SNOWBALL, from, rollUp.ball().radius(0), crawler.getYRot());
        Set<Integer> rolledOver = new HashSet<>();
        Show.sound(crawler, SoundEvents.SNOW_BREAK, 1.5F, 0.6F);
        return start(crawler, level, tick -> {
            double rolled = Math.min(way, tick * ColdAbility.RollUp.SPEED);
            double size = rollUp.ball().radius(rolled);
            Vec3 at = from.add(ahead.scale(rolled));
            ball.moveTo(at, size, ball.turn());
            Vec3 middle = at.add(0, Math.max(size, CHEST_HIGH / 2), 0);
            for (LivingEntity monster : Targets.monstersInTheOpen(level, middle, size)) {
                if (rolledOver.add(monster.getId())) {
                    WeaponAbilities.strike(level, monster, crawler, crawler, rollUp.damage(rolled));
                    Targets.push(monster, ahead, ColdAbility.RollUp.SHOVE);
                }
            }
            if (rolled < way) {
                return true;
            }
            ball.discard();
            Show.puff(level, ParticleTypes.ITEM_SNOWBALL, middle, 40, size / 2, 0.1);
            Show.sound(level, at, SoundEvents.SNOW_BREAK, 1.5F, 0.5F);
            return false;
        });
    }

    private static boolean dropOff(ColdAbility.DropOff dropOff, ServerLevel level, ServerPlayer crawler) {
        Vec3 eye = crawler.getEyePosition();
        Vec3 look = crawler.getLookAngle();
        Vec3 hit = Targets.untilBlocked(crawler, eye, eye.add(look.scale(dropOff.reach())));
        Vec3 aimed = WeaponAbilities.aimedAt(crawler, level, dropOff.reach()).map(Targets::middle).orElse(hit.subtract(look.scale(AIMED_AT)));
        Vec3 doorstep = Targets.untilBlocked(crawler, aimed, aimed.subtract(0, DEEPEST, 0));
        double height = Targets.untilBlocked(crawler, aimed, aimed.add(0, DROPS_FROM, 0)).y - doorstep.y - CRATE;
        ColdProp crate = ColdProp.show(level, ColdProp.Form.CRATE, doorstep.add(0, height, 0), CRATE, crawler.getYRot());
        Show.sound(crawler, SoundEvents.CROSSBOW_LOADING_END, 1.2F, 0.7F);
        Show.ring(level, ParticleTypes.CRIT, doorstep.add(0, 0.15, 0), dropOff.radius());
        return start(crawler, level, tick -> {
            double share = (double) tick / ColdAbility.DropOff.FALLS_FOR;
            crate.moveTo(doorstep.add(0, height * (1 - share * share), 0), CRATE, crate.turn());
            if (tick < ColdAbility.DropOff.FALLS_FOR) {
                return true;
            }
            crate.discard();
            unpack(dropOff, level, crawler, doorstep.add(0, CRATE, 0));
            return false;
        });
    }

    private static void unpack(ColdAbility.DropOff dropOff, ServerLevel level, ServerPlayer crawler, Vec3 at) {
        for (LivingEntity monster : Targets.monstersInTheOpen(level, at, dropOff.radius())) {
            WeaponAbilities.strike(level, monster, crawler, crawler, dropOff.power());
            if (monster instanceof CrawlCreature creature && !Monsters.isBoss(creature)) {
                creature.freeze(Clock.ticks(dropOff.stun()));
            }
        }
        Show.puff(level, ParticleTypes.SNOWFLAKE, at, 50, dropOff.radius() / 3, 0.1);
        Show.puff(level, ParticleTypes.POOF, at, 12, 0.5, 0.05);
        Show.sound(level, at, SoundEvents.WOOD_BREAK, 1.8F, 0.6F);
        Show.sound(level, at, SoundEvents.GLASS_BREAK, 1.0F, 1.4F);
    }
}
