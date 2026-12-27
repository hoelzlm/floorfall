package dev.crawlmode.creature;

import dev.crawlmode.engine.boss.Lane;
import dev.crawlmode.engine.faction.Ability;
import dev.crawlmode.engine.finale.Panned;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

final class QuillStorm extends Signature {
    private static final Component RULES = Component.translatable("message.crawlmode.finale.panned");
    private static final String QUILL = "quill";
    private static final int FLIGHT = 8;
    private static final double HANGS_AT = 1.4;
    private static final double SIZE = 1.3;
    private static final double BETWEEN_SPLASHES = 1;

    private final List<FinaleProp> quills = new ArrayList<>();
    private Panned rules;

    QuillStorm(BossDriver boss, Ability ability) {
        super(boss, ability);
    }

    @Override
    void windUp(ServerLevel level, int tick) {
        if (tick == 0) {
            hang(level);
            tell(level, RULES);
        }
        int left = ability.windup() - tick;
        if (left < FLIGHT) {
            fly(1 - (double) left / FLIGHT);
        }
        if (tick % 8 == 0) {
            mob.playSound(SoundEvents.BOOK_PAGE_TURN, 3, 0.6F + (float) tick / ability.windup());
        }
    }

    private void hang(ServerLevel level) {
        Vec3 victim = aim();
        rules = Panned.of(ability, boss.lair(), victim.x, victim.z, mob.getRandom().nextDouble() * Math.PI);
        int ticks = ability.windup();
        for (Lane quill : rules.quills()) {
            mark(GroundMark.lane(level, quill, boss.floorHeight(), ticks));
            quills.add(FinaleProp.bring(level, QUILL, SIZE, at(quill, 0), (stage, prop) -> prop.tickCount <= ticks));
        }
        for (Lane gap : rules.gaps()) {
            mark(GroundMark.green(level, GroundMark.Form.QUILL_GAP, gap, boss.floorHeight(), ticks));
        }
    }

    private Vec3 at(Lane quill, double share) {
        double along = quill.length() * share;
        return new Vec3(quill.x() + quill.towardsX() * along, boss.floorHeight() + HANGS_AT, quill.z() + quill.towardsZ() * along);
    }

    private void fly(double share) {
        for (int i = 0; i < quills.size(); i++) {
            quills.get(i).setPos(at(rules.quills().get(i), share));
        }
    }

    @Override
    void strike(ServerLevel level) {
        for (Lane quill : rules.quills()) {
            for (double share = 0; share <= 1; share += BETWEEN_SPLASHES / quill.length()) {
                Vec3 at = at(quill, share);
                level.sendParticles(ParticleTypes.SQUID_INK, at.x, at.y - 1, at.z, 3, 0.2, 0.15, 0.2, 0.02);
            }
        }
        burst(level, new Vec3(rules.x(), boss.floorHeight() + 0.8, rules.z()), 50, 0.8);
        boolean anybody = false;
        for (LivingEntity victim : foes(level)) {
            if (rules.hits(victim.getX(), victim.getZ())) {
                anybody |= hurt(level, victim);
            }
        }
        mob.playSound(SoundEvents.TRIDENT_THROW.value(), 3, 0.8F);
        discardQuills();
        if (!anybody) {
            boss.stagger(ability.specials().stun());
        }
    }

    private void discardQuills() {
        quills.forEach(FinaleProp::discard);
        quills.clear();
    }

    @Override
    void end(ServerLevel level) {
        super.end(level);
        discardQuills();
    }

    @Override
    boolean turnsWithItsTarget() {
        return true;
    }
}
