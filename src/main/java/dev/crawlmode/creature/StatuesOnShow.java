package dev.crawlmode.creature;

import dev.crawlmode.combat.Targets;
import dev.crawlmode.engine.boss.Lane;
import dev.crawlmode.engine.cold.StatueGarden;
import dev.crawlmode.engine.faction.Ability;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

final class StatuesOnShow extends Signature {
    private static final Component NOTICE = Component.translatable("crawlmode.boss.statue_garden");
    private static final double REFUGE_RADIUS = 0.8;
    private static final double SHARE_OF_THE_BODY = 0.33;
    private static final double BETWEEN_SHARDS = 0.8;
    private static final double KEEPS_OFF_THE_BOSS = 1;
    private static final double SIZE = 1.1;
    private static final int RISES_FOR = 8;
    private static final double SUNK = 2.2;

    private final List<ColdProp> statues = new ArrayList<>();
    private final List<GroundMark> shown = new ArrayList<>();
    private StatueGarden garden;
    private int next;
    private boolean struck;

    StatuesOnShow(BossDriver boss, Ability ability) {
        super(boss, ability);
    }

    @Override
    void windUp(ServerLevel level, int tick) {
        if (tick == 0) {
            garden = StatueGarden.of(ability, boss.lair(), boss.openSpots(level), mob.getX(), mob.getZ(),
                    mob.getBbWidth() / 2 + KEEPS_OFF_THE_BOSS, mob.getRandom()::nextInt);
            tell(level, NOTICE);
        }
        for (int statue = 0; statue < garden.statues().size(); statue++) {
            if (tick == garden.risesAt(statue)) {
                statues.add(ColdProp.show(level, ColdProp.Form.STATUE, spot(statue).add(0, -SUNK, 0), SIZE, 0));
                lanes(level, statue, garden.stands()).forEach(this::mark);
                level.playSound(null, garden.x(statue), boss.floorHeight(), garden.z(statue), SoundEvents.AMETHYST_BLOCK_PLACE,
                        mob.getSoundSource(), 2, 0.6F + statue * 0.2F);
            }
            if (tick >= garden.risesAt(statue) && statue < statues.size()) {
                double risen = Math.min(1, (tick - garden.risesAt(statue)) / (double) RISES_FOR);
                statues.get(statue).moveTo(spot(statue).add(0, -SUNK * (1 - risen), 0), SIZE, 0);
            }
        }
    }

    private Vec3 spot(int statue) {
        return new Vec3(garden.x(statue), boss.floorHeight(), garden.z(statue));
    }

    private List<GroundMark> lanes(ServerLevel level, int statue, int ticks) {
        return garden.lanes(statue, ability.radius()).stream()
                .map(lane -> GroundMark.lane(level, lane, boss.floorHeight(), ticks)).toList();
    }

    private void announce(ServerLevel level, int statue, int ticks) {
        shown.addAll(lanes(level, statue, ticks).stream().map(this::mark).toList());
        for (Lane.Point refuge : garden.refuges(statue)) {
            shown.add(mark(GroundMark.circle(level, GroundMark.Form.REFUGE, new Vec3(refuge.x(), boss.floorHeight(), refuge.z()),
                    REFUGE_RADIUS, ticks)));
        }
    }

    @Override
    void strike(ServerLevel level) {
        announce(level, 0, garden.shattersAt(0));
    }

    @Override
    void sustain(ServerLevel level, int tick) {
        statues.forEach(statue -> {
            if (!statue.isRemoved()) {
                statue.moveTo(statue.position(), SIZE, 0);
            }
        });
        if (next >= statues.size() || tick != garden.shattersAt(next)) {
            return;
        }
        shatter(level, next);
        shown.forEach(GroundMark::discard);
        shown.clear();
        next++;
        if (next < statues.size()) {
            announce(level, next, garden.shattersAt(next) - tick);
        } else if (!struck) {
            boss.stagger(ability.specials().stun());
        }
    }

    private void shatter(ServerLevel level, int statue) {
        Vec3 at = spot(statue);
        statues.get(statue).discard();
        BlockParticleOption ice = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.PACKED_ICE.defaultBlockState());
        level.sendParticles(ice, at.x, at.y + 1.2, at.z, 60, 0.4, 0.8, 0.4, 0.1);
        for (Lane lane : garden.lanes(statue, ability.radius())) {
            for (double along = BETWEEN_SHARDS; along < lane.length(); along += BETWEEN_SHARDS) {
                level.sendParticles(ice, at.x + lane.towardsX() * along, at.y + 0.6, at.z + lane.towardsZ() * along, 3, 0.2, 0.2, 0.2, 0.1);
            }
        }
        level.playSound(null, at.x, at.y, at.z, SoundEvents.GLASS_BREAK, mob.getSoundSource(), 3, 0.7F);
        for (LivingEntity victim : foes(level)) {
            if (garden.hits(statue, ability.radius(), victim.getX(), victim.getZ(), victim.getBbWidth() * SHARE_OF_THE_BODY)
                    && Targets.isOpen(level, at.add(0, 1, 0), victim)) {
                struck |= hurt(level, victim);
            }
        }
    }

    @Override
    void end(ServerLevel level) {
        super.end(level);
        statues.forEach(ColdProp::discard);
        statues.clear();
    }
}
