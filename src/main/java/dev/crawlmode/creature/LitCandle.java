package dev.crawlmode.creature;

import dev.crawlmode.engine.faction.Ability;
import dev.crawlmode.engine.finale.HotPotato;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

final class LitCandle implements FinaleProp.Part {
    private static final String LOOK = "candle";
    private static final double SIZE = 0.9;
    private static final double FOUND_WITHIN = 4;
    private static final double SHARE_OF_A_MONSTER = 4;
    private static final Component YOURS = Component.translatable("message.crawlmode.finale.candle");
    private static final Component PASSED = Component.translatable("message.crawlmode.finale.candle_passed");

    private final Mob prompter;
    private final Ability ability;
    private final HotPotato<LivingEntity> candle;
    private LivingEntity lastCrawler;

    private LitCandle(Mob prompter, Ability ability, LivingEntity holder) {
        this.prompter = prompter;
        this.ability = ability;
        this.candle = new HotPotato<>(holder, ability.specials().lasts());
        this.lastCrawler = holder;
    }

    static void handTo(ServerLevel level, Mob prompter, Ability ability, LivingEntity victim) {
        if (FinaleHabits.parts(level, victim, FOUND_WITHIN, LitCandle.class).noneMatch(lit -> lit.candle.holder() == victim)) {
            FinaleProp.bring(level, LOOK, SIZE, FinaleProp.above(victim), new LitCandle(prompter, ability, victim));
            tell(victim, YOURS);
        }
    }

    static void passOn(ServerLevel level, LivingEntity striker, LivingEntity struck) {
        if (Allegiance.factionOf(striker).isPresent() == Allegiance.factionOf(struck).isPresent()) {
            return;
        }
        FinaleHabits.parts(level, striker, FOUND_WITHIN, LitCandle.class).filter(lit -> lit.candle.pass(striker, struck)).forEach(lit -> {
            if (!(struck instanceof Mob)) {
                lit.lastCrawler = struck;
            }
            tell(striker, PASSED);
            tell(struck, YOURS);
            struck.playSound(SoundEvents.CANDLE_AMBIENT, 2, 1);
        });
    }

    private static void tell(LivingEntity who, Component what) {
        if (who instanceof ServerPlayer crawler) {
            crawler.sendOverlayMessage(what);
        }
    }

    @Override
    public boolean play(ServerLevel level, FinaleProp prop) {
        LivingEntity holder = candle.holder();
        if (!holder.isAlive() || holder.level() != level || !prompter.isAlive()) {
            level.sendParticles(ParticleTypes.SMOKE, prop.getX(), prop.getY(), prop.getZ(), 6, 0.1, 0.1, 0.1, 0.01);
            return false;
        }
        Vec3 at = FinaleProp.above(holder);
        prop.setPos(at);
        if (candle.ticksNow()) {
            level.sendParticles(ParticleTypes.SMALL_FLAME, at.x, at.y + 0.4, at.z, 2, 0.05, 0.05, 0.05, 0.01);
            holder.playSound(SoundEvents.NOTE_BLOCK_HAT.value(), 1, 2 - (float) candle.left());
        }
        if (!candle.burnsDown()) {
            return true;
        }
        goOff(level, prop, holder);
        return false;
    }

    private void goOff(ServerLevel level, FinaleProp prop, LivingEntity holder) {
        AbilityStrikes.particles(level, ability, prop.position(), 30, 0.5, 0.12);
        level.sendParticles(ParticleTypes.EXPLOSION, prop.getX(), prop.getY(), prop.getZ(), 1, 0, 0, 0, 0);
        holder.playSound(SoundEvents.GENERIC_EXPLODE.value(), 1, 1.5F);
        if (Allegiance.factionOf(holder).isPresent()) {
            holder.hurtServer(level, level.damageSources().explosion(prop, lastCrawler), (float) (ability.damage() * SHARE_OF_A_MONSTER));
        } else {
            AbilityStrikes.blast(level, prompter, prop, holder.position().add(0, holder.getBbHeight() / 2, 0), ability);
        }
    }
}
