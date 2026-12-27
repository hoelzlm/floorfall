package dev.crawlmode.creature;

import dev.crawlmode.engine.faction.Ability;
import dev.crawlmode.engine.floorgen.StandingRoom;
import dev.crawlmode.engine.garden.DeadEnd;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

final class HedgeMaze extends Signature {
    private static final Component NOTICE = Component.translatable("crawlmode.boss.dead_end");
    private static final int GROWN_AT = 12;
    private static final double PRICK_SHARE = 0.3;

    private final Set<UUID> pricked = new HashSet<>();
    private List<DeadEnd> rings = List.of();

    HedgeMaze(BossDriver boss, Ability ability) {
        super(boss, ability);
    }

    @Override
    void windUp(ServerLevel level, int tick) {
        if (tick == 0) {
            grow(level);
        }
        if (tick % 6 == 0) {
            mob.playSound(SoundEvents.AZALEA_LEAVES_PLACE, 2, 0.6F);
        }
        if (tick >= GROWN_AT) {
            prick(level);
        }
    }

    private void grow(ServerLevel level) {
        Set<StandingRoom.Spot> open = new HashSet<>(boss.openSpots(level));
        List<DeadEnd.Spot> victims = foes(level).stream().map(foe -> new DeadEnd.Spot(foe.getX(), foe.getZ())).toList();
        rings = DeadEnd.around(boss.lair(), victims, ability.radius(), mob.getRandom().nextInt(16),
                (x, z) -> open.contains(new StandingRoom.Spot((int) Math.floor(x), (int) Math.floor(z))));
        tell(level, NOTICE);
        int ticks = ability.windup() + ability.active();
        double y = boss.floorHeight();
        for (DeadEnd ring : rings) {
            Vec3 centre = new Vec3(ring.x(), y, ring.z());
            mark(GroundMark.circle(level, GroundMark.Form.CIRCLE, centre, ring.radius() - DeadEnd.THORNS, ability.windup()));
            mark(GroundMark.thorns(level, centre, ring.radius(), ring.gapYaw(), ticks));
            mark(GroundMark.gateway(level, ring.path(), y, ability.windup()));
        }
    }

    private void prick(ServerLevel level) {
        for (LivingEntity victim : foes(level)) {
            if (!pricked.contains(victim.getUUID()) && rings.stream().anyMatch(ring -> ring.pricks(victim.getX(), victim.getZ()))
                    && AbilityStrikes.hurt(level, mob, victim, level.damageSources().mobAttack(mob), ability,
                            ability.damage() * PRICK_SHARE)) {
                pricked.add(victim.getUUID());
                burst(level, victim.position().add(0, 0.6, 0), 8, 0.3);
            }
        }
    }

    @Override
    void strike(ServerLevel level) {
        BlockParticleOption leaves = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.AZALEA_LEAVES.defaultBlockState());
        for (DeadEnd ring : rings) {
            level.sendParticles(leaves, ring.x(), boss.floorHeight() + 0.8, ring.z(), 80, ring.radius() / 2, 0.5, ring.radius() / 2, 0.2);
            burst(level, new Vec3(ring.x(), boss.floorHeight() + 0.5, ring.z()), 40, ring.radius() / 2);
        }
        for (LivingEntity victim : foes(level)) {
            if (rings.stream().anyMatch(ring -> ring.crushes(victim.getX(), victim.getZ()))) {
                victim.damageCooldownTime = 0;
                hurt(level, victim);
            }
        }
        mob.playSound(SoundEvents.SWEET_BERRY_BUSH_BREAK, 3, 0.5F);
    }

    @Override
    void sustain(ServerLevel level, int tick) {
        prick(level);
    }
}
