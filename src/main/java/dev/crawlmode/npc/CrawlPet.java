package dev.crawlmode.npc;

import dev.crawlmode.combat.Monsters;
import dev.crawlmode.engine.faction.Creature;
import dev.crawlmode.engine.pet.PetState;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowOwnerGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public final class CrawlPet extends TamableAnimal {
    private static final float FOLLOWS_FROM = 6;
    private static final float STOPS_AT = 2.5F;

    public CrawlPet(EntityType<? extends CrawlPet> type, Level level) {
        super(type, level);
        setPersistenceRequired();
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.15, true));
        goalSelector.addGoal(3, new FollowOwnerGoal(this, 1.1, FOLLOWS_FROM, STOPS_AT));
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new OwnerHurtByTargetGoal(this));
        targetSelector.addGoal(2, new OwnerHurtTargetGoal(this));
        targetSelector.addGoal(3, new HurtByTargetGoal(this));
        targetSelector.addGoal(4, new NearestAttackableTargetGoal<>(this, Mob.class, 10, true, false,
                (monster, level) -> monster instanceof Mob mob && getOwner() != null && mob.getTarget() == getOwner()));
    }

    public void take(PetState state) {
        double most = state.form().health();
        if (getAttribute(Attributes.MAX_HEALTH).getBaseValue() != most) {
            float share = getHealth() / getMaxHealth();
            getAttribute(Attributes.MAX_HEALTH).setBaseValue(most);
            setHealth(getMaxHealth() * share);
        }
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(state.form().damage());
        getAttribute(Attributes.SCALE).setBaseValue(state.form().size());
        if (isResting() != state.resting()) {
            setInSittingPose(state.resting());
            setOrderedToSit(state.resting());
            setTarget(null);
            getNavigation().stop();
            setHealth(state.resting() ? 1 : getMaxHealth());
        }
    }

    public boolean isResting() {
        return isInSittingPose();
    }

    @Override
    protected boolean isImmobile() {
        return super.isImmobile() || isResting();
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        return !isResting() && Monsters.isMonster(target) && super.canAttack(target);
    }

    @Override
    public boolean canBeSeenAsEnemy() {
        return !isResting() && super.canBeSeenAsEnemy();
    }

    @Override
    public boolean isInvulnerableTo(ServerLevel level, DamageSource source) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return false;
        }
        return isResting() || source.getEntity() instanceof Player || super.isInvulnerableTo(level, source);
    }

    @Override
    public boolean canBeLeashed() {
        return false;
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return false;
    }

    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
        return null;
    }

    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * NpcTypes.PET_RULES.pitch();
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return isResting() ? null : voice("ambient");
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return voice(Creature.HURT);
    }

    private static SoundEvent voice(String mood) {
        return BuiltInRegistries.SOUND_EVENT.getOptional(Identifier.parse(NpcTypes.PET_RULES.voice() + "." + mood)).orElse(null);
    }
}
