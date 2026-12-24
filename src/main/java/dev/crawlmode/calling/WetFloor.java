package dev.crawlmode.calling;

import dev.crawlmode.CrawlMode;
import dev.crawlmode.combat.Monsters;
import dev.crawlmode.combat.Show;
import dev.crawlmode.combat.Targets;
import dev.crawlmode.engine.Clock;
import dev.crawlmode.engine.calling.Passive;
import java.util.ArrayDeque;
import java.util.Deque;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

final class WetFloor {
    private static final int EVERY = 4;
    private static final int MOST = 60;
    private static final double WIDE = 1;
    private static final double SLIDE = 0.5;
    private static final int OWN_AFTER = 15;
    private static final int BLEACHED_EVERY = 20;
    private static final String BLEACHED = "bleached_again_at";
    private static final Identifier GLIDE = Identifier.fromNamespaceAndPath(CrawlMode.MOD_ID, "floor_polish");

    private record Puddle(ServerLevel level, Vec3 at, long from, long until) {}

    private final Crew crew;
    private final Memory<Deque<Puddle>> floors;

    private WetFloor(Crew crew) {
        this.crew = crew;
        this.floors = crew.memory(ArrayDeque::new);
    }

    static void register(Crew crew) {
        NeoForge.EVENT_BUS.addListener(new WetFloor(crew)::onTick);
    }

    private void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer crawler) || crawler.tickCount % EVERY != 0) {
            return;
        }
        crew.passive(crawler, Passive.Mop.class).ifPresentOrElse(mop -> {
            Deque<Puddle> puddles = floors.of(crawler);
            ServerLevel level = crawler.level();
            long now = level.getGameTime();
            puddles.removeIf(puddle -> puddle.level() != level || now > puddle.until());
            if (crawler.isSprinting() && crawler.onGround() && puddles.size() < MOST) {
                puddles.add(new Puddle(level, crawler.position(), now, now + Clock.ticks(mop.seconds())));
            }
            for (Puddle puddle : puddles) {
                Show.puff(level, mop.bleach() > 0 ? ParticleTypes.BUBBLE_POP : ParticleTypes.SPLASH, puddle.at().add(0, 0.1, 0), 2, 0.35, 0);
                Targets.monstersAround(level, puddle.at(), WIDE).stream().filter(LivingEntity::onGround)
                        .forEach(monster -> step(crawler, monster, mop));
            }
            glide(crawler, puddles.stream().anyMatch(puddle -> now > puddle.from() + OWN_AFTER
                    && puddle.at().distanceTo(crawler.position()) <= WIDE) ? mop.glide() : 0);
        }, () -> glide(crawler, 0));
    }

    private static void step(ServerPlayer crawler, LivingEntity monster, Passive.Mop mop) {
        if (mop.bleach() > 0 && Holds.isDue(monster, BLEACHED)) {
            Holds.rest(monster, BLEACHED, BLEACHED_EVERY);
            monster.hurtServer(crawler.level(), Passives.harm(crawler.level(), crawler), (float) mop.bleach());
            Show.sound(monster, SoundEvents.FIRE_EXTINGUISH, 0.5F, 1.5F);
        }
        if (!Monsters.isBoss(monster) && Holds.hold(monster, mop.slip())) {
            Targets.push(monster, Vec3.directionFromRotation(0, monster.getYRot()).scale(SLIDE).add(0, 0.25, 0));
            Show.sound(monster, SoundEvents.SLIME_BLOCK_STEP, 1.2F, 0.6F);
        }
    }

    private static void glide(ServerPlayer crawler, double faster) {
        AttributeInstance speed = crawler.getAttribute(Attributes.MOVEMENT_SPEED);
        if (faster > 0) {
            speed.addOrUpdateTransientModifier(new AttributeModifier(GLIDE, faster, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        } else if (speed.hasModifier(GLIDE)) {
            speed.removeModifier(GLIDE);
        }
    }
}
