package dev.crawlmode.magic;

import dev.crawlmode.combat.Monsters;
import dev.crawlmode.combat.Show;
import dev.crawlmode.combat.Targets;
import dev.crawlmode.engine.magic.SpellStrength;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public final class BorrowedHound extends Wolf {
    private int colour;
    private int life;

    public BorrowedHound(EntityType<? extends BorrowedHound> type, Level level) {
        super(type, level);
    }

    static void lend(ServerLevel level, ServerPlayer owner, int colour, SpellStrength strength) {
        level.getEntities(Magic.HOUND.get(), hound -> hound.belongsTo(owner)).forEach(BorrowedHound::vanish);
        for (int i = 0; i < strength.count(); i++) {
            call(level, owner, colour, strength.power(), strength.ticks(), Show.onCircle(i, strength.count()));
        }
    }

    public static void join(ServerLevel level, ServerPlayer owner, int colour, double power, int ticks, int most) {
        List<BorrowedHound> pack = new ArrayList<>(level.getEntities(Magic.HOUND.get(), hound -> hound.belongsTo(owner)));
        if (pack.size() < most) {
            call(level, owner, colour, power, ticks, Show.onCircle(pack.size(), most));
            return;
        }
        pack.stream().min(Comparator.comparingInt(hound -> hound.life - hound.tickCount)).ifPresent(hound -> {
            hound.life = Math.max(hound.life, hound.tickCount + ticks);
            Show.puff(level, SpellShow.mote(colour), Targets.middle(hound), 16, 0.3, 0.03);
        });
    }

    static void leaveWith(ServerLevel level, ServerPlayer owner) {
        List.copyOf(level.getEntities(Magic.HOUND.get(), hound -> hound.belongsTo(owner))).forEach(BorrowedHound::discard);
    }

    private boolean belongsTo(ServerPlayer owner) {
        return getOwnerReference() != null && getOwnerReference().matches(owner);
    }

    private static void call(ServerLevel level, ServerPlayer owner, int colour, double power, int ticks, Vec3 side) {
        BorrowedHound hound = new BorrowedHound(Magic.HOUND.get(), level);
        hound.colour = colour;
        hound.life = ticks;
        hound.setTame(true, true);
        hound.setOwner(owner);
        hound.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(power);
        Vec3 beside = owner.position().add(side.yRot(-owner.getYRot() * 0.0174533F).scale(1.6));
        hound.snapTo(owner.position(), owner.getYRot(), 0);
        if (level.noCollision(hound, hound.getBoundingBox().move(beside.subtract(owner.position())))) {
            hound.setPos(beside);
        }
        level.addFreshEntity(hound);
        SpellZone.show(level, ZoneKind.SEAL, hound.position(), colour, 1.1, 24);
        Show.puff(level, SpellShow.mote(colour), Targets.middle(hound), 16, 0.3, 0.03);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, LivingEntity.class, 5, true, false,
                (target, level) -> Monsters.isMonster(target) && !Hexes.isLeftAlone(target)));
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        return Monsters.isMonster(target) && super.canAttack(target);
    }

    @Override
    public void tick() {
        super.tick();
        if (level() instanceof ServerLevel level) {
            LivingEntity owner = getOwner();
            if (tickCount > life || owner == null || owner.isSpectator()) {
                vanish();
            } else if (tickCount % 5 == 0) {
                Show.puff(level, SpellShow.mote(colour), Targets.middle(this), 1, 0.25, 0.01);
            }
        }
    }

    private void vanish() {
        if (level() instanceof ServerLevel level) {
            Show.puff(level, SpellShow.mote(colour), Targets.middle(this), 24, 0.3, 0.05);
        }
        discard();
    }

    @Override
    public void die(DamageSource source) {
        setOwnerReference(null);
        super.die(source);
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        return InteractionResult.PASS;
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

    @Override
    public void setOrderedToSit(boolean orderedToSit) {
        super.setOrderedToSit(false);
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {}
}
