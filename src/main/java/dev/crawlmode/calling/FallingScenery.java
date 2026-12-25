package dev.crawlmode.calling;

import dev.crawlmode.combat.Show;
import dev.crawlmode.combat.Targets;
import dev.crawlmode.engine.Clock;
import dev.crawlmode.engine.calling.Passive;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

final class FallingScenery {
    private static final String AGAIN = "scenery_again_at";
    private static final int FALLS_AFTER = 20;
    private static final double FROM = 6;
    private static final double RING = 2.4;
    private static final ParticleOptions PLASTER = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SMOOTH_STONE.defaultBlockState());

    private final Crew crew;

    private FallingScenery(Crew crew) {
        this.crew = crew;
    }

    static void register(Crew crew) {
        NeoForge.EVENT_BUS.addListener(new FallingScenery(crew)::onHurt);
    }

    private void onHurt(LivingDamageEvent.Post event) {
        crew.passive(event.getEntity(), Passive.Scenery.class).filter(scenery -> Holds.isDue(event.getEntity(), AGAIN))
                .ifPresent(scenery -> Crew.culprit(event).ifPresent(culprit -> {
                    ServerPlayer crawler = (ServerPlayer) event.getEntity();
                    Holds.rest(crawler, AGAIN, Clock.ticks(scenery.every()));
                    List<Vec3> spots = spots(culprit.position(), scenery.pieces());
                    spots.forEach(spot -> Show.ring(crawler.level(), ParticleTypes.SMOKE, spot.add(0, 0.1, 0), scenery.radius()));
                    Show.sound(crawler.level(), culprit.position(), SoundEvents.CHAIN_BREAK, 1.5F, 0.6F);
                    crew.later().in(FALLS_AFTER, () -> fall(crawler, spots, scenery));
                }));
    }

    private static List<Vec3> spots(Vec3 middle, int more) {
        List<Vec3> spots = new ArrayList<>(List.of(middle));
        for (int i = 0; i < more; i++) {
            spots.add(middle.add(Show.onCircle(i, more).scale(RING)));
        }
        return spots;
    }

    private static void fall(ServerPlayer crawler, List<Vec3> spots, Passive.Scenery scenery) {
        ServerLevel level = crawler.level();
        Set<LivingEntity> hit = new HashSet<>();
        for (Vec3 spot : spots) {
            Vec3 middle = spot.add(0, 0.5, 0);
            hit.addAll(Targets.monstersInTheOpen(level, middle, scenery.radius()));
            Show.line(level, PLASTER, spot.add(0, FROM, 0), spot, 0.4, 0.15);
            Show.puff(level, PLASTER, middle, 40, 0.5, 0.15);
        }
        hit.forEach(monster -> {
            monster.hurtServer(level, Passives.harm(level, crawler), (float) scenery.power());
            Holds.hold(monster, scenery.pin());
        });
        Show.sound(level, spots.getFirst(), SoundEvents.ANVIL_LAND, 1, 0.6F);
    }
}
