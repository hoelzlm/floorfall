package dev.crawlmode.creature;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

final class SecondMask implements FinaleProp.Part {
    private static final String LOOK = "mask";
    private static final double SIZE = 0.9;
    private static final double FOUND_WITHIN = 3;

    private final Mob wearer;
    private final int lasts;
    private boolean broken;
    private int worn;

    private SecondMask(Mob wearer, int lasts) {
        this.wearer = wearer;
        this.lasts = lasts;
    }

    static void give(ServerLevel level, Mob wearer, int lasts) {
        FinaleProp.bring(level, LOOK, SIZE, FinaleProp.above(wearer), new SecondMask(wearer, lasts));
    }

    static boolean isWornBy(ServerLevel level, LivingEntity somebody) {
        return FinaleHabits.parts(level, somebody, FOUND_WITHIN, SecondMask.class).anyMatch(mask -> mask.wearer == somebody && !mask.broken);
    }

    static boolean takes(ServerLevel level, LivingEntity victim, DamageSource source) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return false;
        }
        return FinaleHabits.parts(level, victim, FOUND_WITHIN, SecondMask.class)
                .filter(mask -> mask.wearer == victim && !mask.broken).findFirst().map(mask -> mask.shatter(level)).isPresent();
    }

    private SecondMask shatter(ServerLevel level) {
        broken = true;
        Vec3 face = FinaleProp.above(wearer);
        level.sendParticles(ParticleTypes.WAX_ON, face.x, face.y, face.z, 24, 0.3, 0.3, 0.3, 0.4);
        wearer.playSound(SoundEvents.GLASS_BREAK, 1.2F, 1.3F);
        return this;
    }

    @Override
    public boolean play(ServerLevel level, FinaleProp prop) {
        prop.setPos(FinaleProp.above(wearer));
        return !broken && wearer.isAlive() && ++worn <= lasts;
    }
}
