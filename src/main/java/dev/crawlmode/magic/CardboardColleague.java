package dev.crawlmode.magic;

import dev.crawlmode.combat.Monsters;
import dev.crawlmode.combat.Show;
import dev.crawlmode.combat.Targets;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class CardboardColleague extends Mob {
    public CardboardColleague(EntityType<? extends CardboardColleague> type, Level level) {
        super(type, level);
        setNoAi(true);
        setSilent(true);
    }

    static AttributeSupplier attributes() {
        return Mob.createMobAttributes().add(Attributes.KNOCKBACK_RESISTANCE, 1).build();
    }

    static CardboardColleague putUp(ServerLevel level, ServerPlayer original, Vec3 at, double endurance) {
        CardboardColleague colleague = new CardboardColleague(Magic.COLLEAGUE.get(), level);
        colleague.getAttribute(Attributes.MAX_HEALTH).setBaseValue(endurance);
        colleague.setHealth((float) endurance);
        colleague.snapTo(at.x, at.y, at.z, original.getYRot(), 0);
        colleague.setYBodyRot(original.getYRot());
        colleague.setYHeadRot(original.getYRot());
        level.addFreshEntity(colleague);
        return colleague;
    }

    void fallOver(ServerLevel level, int colour) {
        if (!isRemoved()) {
            Show.puff(level, ParticleTypes.POOF, Targets.middle(this), 14, 0.3, 0.04);
            Show.puff(level, SpellShow.mote(colour), Targets.middle(this), 14, 0.3, 0.04);
            Show.sound(level, position(), SoundEvents.ITEM_FRAME_BREAK, 1, 0.8F);
            discard();
        }
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        return (Monsters.isMonster(source.getEntity()) || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY))
                && super.hurtServer(level, source, damage);
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public boolean canBeLeashed() {
        return false;
    }

    @Override
    protected boolean shouldDropLoot(ServerLevel level) {
        return false;
    }

    @Override
    public boolean shouldDropExperience() {
        return false;
    }
}
