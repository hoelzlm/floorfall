package dev.crawlmode.creature;

import dev.crawlmode.engine.backlot.ArcWeb;
import dev.crawlmode.engine.boss.Lane;
import dev.crawlmode.engine.faction.Ability;
import dev.crawlmode.engine.floorgen.StandingRoom;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

final class ArcLights extends Signature {
    private static final Component NOTICE = Component.translatable("crawlmode.boss.backlot_arc_web");
    private static final double SHARE_OF_THE_BODY = 0.33;
    private static final double REACH_SHOWN = 0.45;
    private static final double REFUGE_RADIUS = 0.6;
    private static final int REFUGES = 5;
    private static final double[] WITHIN_A_BLOCK = {0.25, 0.5, 0.75};
    private static final int RODS_RISE_EVERY = 4;
    private static final double ROD_HEIGHT = 3.2;
    private static final double BETWEEN_SPARKS = 0.6;
    private static final int CRACKLES_EVERY = 4;

    private final Set<UUID> hit = new HashSet<>();
    private ArcWeb web;

    ArcLights(BossDriver boss, Ability ability) {
        super(boss, ability);
    }

    @Override
    void windUp(ServerLevel level, int tick) {
        int count = ability.specials().count();
        if (tick == 0) {
            web = ArcWeb.raise(boss.lair(), count, ability.radius(), mob.getRandom().nextDouble() * 2 * Math.PI);
            tell(level, NOTICE);
        }
        if (tick % RODS_RISE_EVERY == 0 && tick / RODS_RISE_EVERY < count) {
            ArcWeb.Rod rod = web.rods().get(tick / RODS_RISE_EVERY);
            mark(GroundMark.rod(level, new Vec3(rod.x(), boss.floorHeight(), rod.z()), ROD_HEIGHT, ability.windup() + ability.active() - tick));
            level.playSound(null, rod.x(), boss.floorHeight() + 1, rod.z(), SoundEvents.COPPER_PLACE, mob.getSoundSource(), 3, 1.2F);
        }
        if (tick == count * RODS_RISE_EVERY) {
            showTheWeb(level, ability.windup() + ability.active() - tick);
        }
    }

    private void showTheWeb(ServerLevel level, int lasts) {
        web.arcs().forEach(arc -> mark(GroundMark.lane(level, arc, boss.floorHeight(), lasts)));
        Vec3 near = aim();
        List<ArcWeb.Spot> open = new ArrayList<>();
        double body = mob.getBbWidth() / 2 + REFUGE_RADIUS;
        for (StandingRoom.Spot spot : boss.openSpots(level)) {
            for (double east : WITHIN_A_BLOCK) {
                for (double south : WITHIN_A_BLOCK) {
                    if (Math.hypot(spot.x() + east - mob.getX(), spot.z() + south - mob.getZ()) > body) {
                        open.add(new ArcWeb.Spot(spot.x() + east, spot.z() + south));
                    }
                }
            }
        }
        web.meshes(open, near.x, near.z, REACH_SHOWN, REFUGES).forEach(spot -> mark(GroundMark.circle(level, GroundMark.Form.REFUGE,
                new Vec3(spot.x(), boss.floorHeight() + 0.02, spot.z()), REFUGE_RADIUS, lasts)));
        level.playSound(null, near.x, boss.floorHeight() + 1, near.z, SoundEvents.BEACON_POWER_SELECT, mob.getSoundSource(), 3, 1.6F);
    }

    @Override
    void strike(ServerLevel level) {
        level.playSound(null, boss.lair().centreX(), boss.floorHeight() + 1, boss.lair().centreZ(), SoundEvents.LIGHTNING_BOLT_IMPACT,
                mob.getSoundSource(), 3, 1.2F);
        arc(level);
    }

    @Override
    void sustain(ServerLevel level, int tick) {
        if (tick % CRACKLES_EVERY == 0) {
            arc(level);
        }
        burn(level);
        if (tick >= ability.active() - 1) {
            end(level);
            if (hit.isEmpty()) {
                boss.stagger(ability.specials().stun());
            }
        }
    }

    private void arc(ServerLevel level) {
        for (Lane arc : web.arcs()) {
            for (double along = 0; along <= arc.length(); along += BETWEEN_SPARKS) {
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK, arc.x() + arc.towardsX() * along, boss.floorHeight() + 1,
                        arc.z() + arc.towardsZ() * along, 2, 0.1, 0.5, 0.1, 0.02);
            }
        }
        burn(level);
    }

    private void burn(ServerLevel level) {
        for (LivingEntity victim : foes(level)) {
            if (!hit.contains(victim.getUUID()) && web.strikes(victim.getX(), victim.getZ(), victim.getBbWidth() * SHARE_OF_THE_BODY)
                    && hurt(level, victim)) {
                hit.add(victim.getUUID());
            }
        }
    }
}
