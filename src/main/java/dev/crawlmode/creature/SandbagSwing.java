package dev.crawlmode.creature;

import dev.crawlmode.engine.faction.Ability;
import dev.crawlmode.engine.finale.Counterweights;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

final class SandbagSwing extends Signature {
    private static final Component RULES = Component.translatable("message.crawlmode.finale.counterweights");
    private static final String SANDBAG = "sandbag";
    private static final double HANGS_AT = 1.1;
    private static final double SIZE = 2;
    private static final double ROPE_TO = 6;
    private static final double SHOVE = 0.6;

    private record Bag(GroundMark ahead, GroundMark behind, GroundMark shadow, FinaleProp sack) {}

    private final List<Bag> bags = new ArrayList<>();
    private final Set<String> struck = new HashSet<>();
    private Counterweights rules;

    SandbagSwing(BossDriver boss, Ability ability) {
        super(boss, ability);
    }

    @Override
    void windUp(ServerLevel level, int tick) {
        if (tick == 0) {
            hang(level);
            tell(level, RULES);
        }
        if (tick % 10 == 0) {
            mob.playSound(SoundEvents.LEAD_TIED, 3, 0.6F);
        }
    }

    private void hang(ServerLevel level) {
        rules = Counterweights.of(ability, boss.lair(), mob.getRandom().nextBoolean(), mob.getRandom().nextInt(ability.specials().count()));
        int ticks = ability.windup() + ability.active() + 1;
        for (int lane = 0; lane < rules.lanes(); lane++) {
            bags.add(new Bag(mark(GroundMark.lane(level, rules.ahead(lane, 0), boss.floorHeight(), ticks)),
                    mark(GroundMark.green(level, GroundMark.Form.WAKE, rules.behind(lane, 0), boss.floorHeight(), ticks)),
                    mark(GroundMark.circle(level, GroundMark.Form.CIRCLE, under(lane, 0), rules.radius(), ticks)),
                    FinaleProp.bring(level, SANDBAG, SIZE, under(lane, 0).add(0, HANGS_AT, 0), (stage, prop) -> prop.tickCount <= ticks)));
        }
    }

    private Vec3 under(int lane, int tick) {
        return new Vec3(rules.bagX(lane, tick), boss.floorHeight(), rules.bagZ(lane, tick));
    }

    @Override
    void strike(ServerLevel level) {
        mob.playSound(SoundEvents.PISTON_EXTEND, 3, 0.5F);
    }

    @Override
    void sustain(ServerLevel level, int tick) {
        for (int lane = 0; lane < bags.size(); lane++) {
            swing(level, lane, tick);
        }
    }

    private void swing(ServerLevel level, int lane, int tick) {
        Bag bag = bags.get(lane);
        Vec3 at = under(lane, tick);
        bag.ahead().stretch(rules.ahead(lane, tick), boss.floorHeight());
        bag.behind().stretch(rules.behind(lane, tick), boss.floorHeight());
        bag.shadow().setPos(at);
        bag.sack().setPos(at.add(0, HANGS_AT, 0));
        for (double up = HANGS_AT + SIZE; up < ROPE_TO; up += 0.5) {
            level.sendParticles(ParticleTypes.CRIT, at.x, at.y + up, at.z, 1, 0, 0, 0, 0);
        }
        if (rules.along(lane, tick) != rules.along(lane, tick - 1) && tick % rules.swing() == 0) {
            bag.sack().playSound(SoundEvents.WOOL_HIT, 2, 0.5F);
        }
        for (LivingEntity victim : foes(level)) {
            if (rules.hits(lane, tick, victim.getX(), victim.getZ())
                    && struck.add(victim.getUUID() + " " + lane + " " + rules.crossing(lane, tick))) {
                victim.damageCooldownTime = 0;
                if (hurt(level, victim)) {
                    shove(level, lane, tick, victim);
                    burst(level, victim.position().add(0, 0.8, 0), 16, 0.3);
                }
            }
        }
    }

    private void shove(ServerLevel level, int lane, int tick, LivingEntity victim) {
        Vec3 from = under(lane, tick).subtract(under(lane, tick + 1));
        victim.knockback(SHOVE, from.x, from.z, level.damageSources().mobAttack(mob), (float) ability.damage());
    }

    @Override
    void end(ServerLevel level) {
        super.end(level);
        bags.forEach(bag -> bag.sack().discard());
        bags.clear();
    }
}
