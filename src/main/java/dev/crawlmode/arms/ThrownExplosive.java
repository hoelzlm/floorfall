package dev.crawlmode.arms;

import dev.crawlmode.combat.Monsters;
import dev.crawlmode.combat.PointBlank;
import dev.crawlmode.combat.Show;
import dev.crawlmode.combat.Targets;
import dev.crawlmode.creature.CreatureCombat;
import dev.crawlmode.engine.Clock;
import dev.crawlmode.engine.arms.Casualty;
import dev.crawlmode.engine.arms.Explosive;
import dev.crawlmode.engine.arms.Payload;
import dev.crawlmode.engine.space.Vector;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerExplosion;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

public final class ThrownExplosive extends ThrowableItemProjectile {
    private static final double BOUNCE = 0.35;
    private static final double REST_SPEED = 0.12;
    private static final double OFF_THE_FACE = 0.02;
    private static final double BLAST_HEIGHT = 0.3;
    private static final int LINGER_EVERY = 20;
    private static final int SMOKE_EVERY = 5;
    private static final int GAS_CHECK_EVERY = 3;
    private static final double GAS_NOTICED_WITHIN = 6;
    private static final double RAM_REACH = 0.9;
    private static final int ROLL_NOISE_EVERY = 8;
    private static final int STEP_EVERY = 4;
    private static final DustParticleOptions GAS = new DustParticleOptions(0x9BC53D, 2.2F);

    private @Nullable Explosive bomb;
    private ItemStack thrown = ItemStack.EMPTY;
    private int settledTicks;
    private int lingeringTicks;
    private boolean settled;
    private boolean landed;
    private boolean hopped;
    private boolean lit;
    private boolean ownerWasSneaking = true;
    private int fuseTicks;
    private @Nullable LivingEntity carrier;
    private final Set<Integer> rammed = new HashSet<>();
    private Tally tally = new Tally();

    private static final class Tally {
        private int out = 1;
        private boolean struck;
    }

    ThrownExplosive(EntityType<? extends ThrownExplosive> type, Level level) {
        super(type, level);
    }

    ThrownExplosive(ServerLevel level, LivingEntity thrower, ItemStack stack) {
        super(Arms.THROWN_EXPLOSIVE.get(), thrower, level, stack);
    }

    @Override
    protected Item getDefaultItem() {
        return Items.TNT;
    }

    @Override
    public ItemStack getWeaponItem() {
        return thrown.isEmpty() ? getItem() : thrown;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    protected double getDefaultGravity() {
        return 0.045;
    }

    @Override
    protected boolean canHitEntity(Entity entity) {
        return Monsters.isMonster(entity) && !(kind() instanceof Payload.Roll) && super.canHitEntity(entity);
    }

    private @Nullable Payload kind() {
        if (bomb != null) {
            return bomb.payload();
        }
        return getItem().getItem() instanceof ExplosiveItem item ? item.explosive().payload() : null;
    }

    @Override
    public void tick() {
        if (level() instanceof ServerLevel server) {
            tickServer(server);
        } else if (!settled && !getItem().isEmpty()) {
            super.tick();
        }
    }

    private void fly() {
        Optional<EntityHitResult> touching = carrier == null && endsOnContact()
                ? PointBlank.hit(this, this::canHitEntity) : Optional.empty();
        touching.ifPresentOrElse(this::hitTargetOrDeflectSelf, super::tick);
    }

    private boolean endsOnContact() {
        return switch (kind()) {
            case Payload.Cling ignored -> true;
            case Payload.Burn ignored -> true;
            case Payload.Smoke ignored -> true;
            case Payload.Gas ignored -> true;
            case Payload.Heal ignored -> true;
            case Payload.Disarm ignored -> true;
            case null, default -> false;
        };
    }

    private void tickServer(ServerLevel level) {
        if (bomb == null) {
            if (!(getItem().getItem() instanceof ExplosiveItem item)) {
                discard();
                return;
            }
            bomb = item.explosive();
        }
        if (lingeringTicks > 0) {
            linger(level);
            return;
        }
        if (settled) {
            settledTicks++;
        } else {
            fly();
        }
        if (isRemoved() || lingeringTicks > 0) {
            return;
        }
        switch (bomb.payload()) {
            case Payload.Blast blast -> burnFuse(level, Clock.ticks(blast.fuseSeconds()));
            case Payload.Implode implode -> {
                if (implode.pullsAt(tickCount)) {
                    pull(level);
                }
                burnFuse(level, Clock.ticks(implode.fuseSeconds()));
            }
            case Payload.Mine mine -> watch(level, mine);
            case Payload.Burn ignored -> Show.puff(level, ParticleTypes.FLAME, position(), 1, 0.05, 0);
            case Payload.Smoke ignored -> Show.puff(level, ParticleTypes.SMOKE, position(), 2, 0.05, 0);
            case Payload.Cling cling -> cling(level, cling);
            case Payload.Roll roll -> roll(level, roll);
            case Payload.Cluster cluster -> burnFuse(level, Clock.ticks(cluster.fuseSeconds()));
            case Payload.Cue cue -> waitForTheCue(level, cue);
            case Payload.Flash flash -> burnFuse(level, Clock.ticks(flash.fuseSeconds()));
            case Payload.Tips tips -> burnFuse(level, Clock.ticks(tips.fuseSeconds()));
            case Payload.Heal ignored -> Show.puff(level, ParticleTypes.HAPPY_VILLAGER, position(), 1, 0.05, 0);
            case Payload.Disarm ignored -> Show.puff(level, ParticleTypes.WAX_OFF, position(), 1, 0.05, 0);
            case Payload.Gas ignored -> Show.puff(level, GAS, position(), 2, 0.05, 0);
            case Payload.Runner runner -> run(level, runner);
        }
    }

    private void cling(ServerLevel level, Payload.Cling cling) {
        if (carrier != null && (!carrier.isAlive() || carrier.level() != level)) {
            carrier = null;
        }
        if (carrier != null) {
            setPos(Targets.middle(carrier));
            needsSync = true;
        }
        if (landed) {
            fuseTicks++;
            sputter(level);
        }
        if (fuseTicks >= Clock.ticks(cling.fuseSeconds())) {
            explode(level);
        }
    }

    private void stickTo(LivingEntity monster) {
        setDeltaMovement(Vec3.ZERO);
        if (level() instanceof ServerLevel) {
            carrier = monster;
            landed = true;
            needsSync = true;
            Show.sound(this, SoundEvents.SLIME_BLOCK_PLACE, 1.0F, 1.2F);
        } else {
            settled = true;
        }
    }

    private void roll(ServerLevel level, Payload.Roll roll) {
        for (LivingEntity monster : Targets.monstersInTheOpen(level, blastCentre(), RAM_REACH)) {
            if (rammed.add(monster.getId())) {
                hurt(level, monster, roll.ram());
                Targets.push(monster, monster.position().subtract(position()), Payload.Roll.ASIDE);
                Show.sound(monster, SoundEvents.ANVIL_LAND, 0.4F, 1.4F);
            }
        }
        if (landed && ++fuseTicks % ROLL_NOISE_EVERY == 0) {
            Show.sound(this, SoundEvents.MINECART_RIDING, 0.3F, 1.4F);
        }
        sputter(level);
        if (fuseTicks >= Clock.ticks(roll.seconds())) {
            explode(level);
        }
    }

    private void waitForTheCue(ServerLevel level, Payload.Cue cue) {
        boolean sneaking = getOwner() instanceof ServerPlayer owner && owner.level() == level && owner.isShiftKeyDown();
        if (settledTicks % LINGER_EVERY == 1) {
            Show.puff(level, DustParticleOptions.REDSTONE, position().add(0, 0.4, 0), 2, 0.05, 0);
        }
        if (cue.isArmed(settledTicks) && sneaking && !ownerWasSneaking) {
            explode(level);
        } else if (settledTicks >= Clock.ticks(cue.seconds())) {
            fizzle(level);
        }
        ownerWasSneaking = sneaking;
    }

    static long waitingForTheCueOf(ServerPlayer thrower) {
        return thrower.level().getEntities(Arms.THROWN_EXPLOSIVE.get(),
                bomb -> bomb.getOwner() == thrower && bomb.kind() instanceof Payload.Cue).size();
    }

    private void run(ServerLevel level, Payload.Runner runner) {
        if (!landed) {
            return;
        }
        Vec3 eye = blastCentre();
        if (++fuseTicks >= Clock.ticks(runner.seconds()) || !Targets.monstersInTheOpen(level, eye, Payload.Runner.TOUCH).isEmpty()) {
            explode(level);
            return;
        }
        Vec3 way = Targets.monstersInTheOpen(level, eye, runner.reach()).stream()
                .min(Comparator.comparingDouble(monster -> Targets.distance(monster, eye)))
                .map(monster -> monster.position().subtract(position()).horizontal().normalize().scale(runner.speed()))
                .orElse(Vec3.ZERO);
        setDeltaMovement(way.x, getDeltaMovement().y, way.z);
        needsSync = true;
        sputter(level);
        if (fuseTicks % STEP_EVERY == 0 && way != Vec3.ZERO) {
            Show.sound(this, SoundEvents.NOTE_BLOCK_HAT, 0.5F, 1.8F);
        }
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        super.onHitEntity(hit);
        if (kind() instanceof Payload.Cling && hit.getEntity() instanceof LivingEntity monster) {
            stickTo(monster);
        } else if (!landsOn(hit)) {
            setDeltaMovement(getDeltaMovement().multiply(-BOUNCE, 1, -BOUNCE));
        }
    }

    @Override
    protected void onHitBlock(BlockHitResult hit) {
        super.onHitBlock(hit);
        if (landsOn(hit)) {
            return;
        }
        Vec3 normal = hit.getDirection().getUnitVec3();
        Vec3 speed = getDeltaMovement();
        if (kind() instanceof Payload.Roll roll) {
            rollOn(roll, hit, speed);
            return;
        }
        if (kind() instanceof Payload.Runner) {
            hopOn(hit, speed);
            return;
        }
        Vec3 bounced = speed.subtract(normal.scale(2 * speed.dot(normal))).scale(BOUNCE);
        setPos(position().add(normal.scale(OFF_THE_FACE)));
        setDeltaMovement(bounced);
        landed = true;
        if (sticksToWalls() || normal.y > 0 && bounced.length() < REST_SPEED) {
            settled = true;
            setDeltaMovement(Vec3.ZERO);
            needsSync = true;
        }
        if (level() instanceof ServerLevel && bounced.length() >= REST_SPEED) {
            Show.sound(this, SoundEvents.WOOD_HIT, 0.6F, 1.2F);
        }
    }

    private void rollOn(Payload.Roll roll, BlockHitResult hit, Vec3 speed) {
        Vec3 normal = hit.getDirection().getUnitVec3();
        setPos(position().add(normal.scale(OFF_THE_FACE)));
        if (normal.y == 0) {
            setDeltaMovement(Vec3.ZERO);
            if (level() instanceof ServerLevel level) {
                explode(level);
            }
            return;
        }
        landed = true;
        Vec3 ahead = speed.horizontal();
        if (ahead.length() < REST_SPEED && getOwner() != null) {
            ahead = Vec3.directionFromRotation(0, getOwner().getYRot());
        }
        setDeltaMovement(normal.y > 0 ? ahead.normalize().scale(roll.speed()) : speed.multiply(1, -BOUNCE, 1));
        needsSync = true;
    }

    private void hopOn(BlockHitResult hit, Vec3 speed) {
        Vec3 normal = hit.getDirection().getUnitVec3();
        setPos(position().add(normal.scale(OFF_THE_FACE)));
        if (normal.y > 0) {
            landed = true;
            hopped = false;
            setDeltaMovement(speed.x, 0, speed.z);
        } else if (normal.y < 0) {
            setDeltaMovement(speed.multiply(1, 0, 1));
        } else if (landed && !hopped) {
            hopped = true;
            setDeltaMovement(0, Payload.Runner.HOP, 0);
        } else {
            setDeltaMovement(0, speed.y, 0);
        }
        needsSync = true;
    }

    private boolean sticksToWalls() {
        return kind() instanceof Payload.Mine || kind() instanceof Payload.Cue;
    }

    private boolean landsOn(HitResult hit) {
        return switch (kind()) {
            case Payload.Burn burn -> shatter(hit, burn.seconds());
            case Payload.Smoke smoke -> shatter(hit, smoke.seconds());
            case Payload.Gas gas -> shatter(hit, gas.seconds());
            case Payload.Heal ignored -> shatter(hit, 0);
            case Payload.Disarm ignored -> shatter(hit, 0);
            case null, default -> false;
        };
    }

    private boolean shatter(HitResult hit, double seconds) {
        setDeltaMovement(Vec3.ZERO);
        if (level() instanceof ServerLevel server && bomb != null) {
            setPos(hit.getLocation());
            Show.sound(this, SoundEvents.SPLASH_POTION_BREAK, 1.2F, 0.8F);
            thrown = getItem();
            setItem(ItemStack.EMPTY);
            lingeringTicks = Clock.ticks(seconds);
            switch (bomb.payload()) {
                case Payload.Burn ignored -> Show.sound(this, SoundEvents.FIRECHARGE_USE, 1.0F, 0.8F);
                case Payload.Heal heal -> healAround(server, heal);
                case Payload.Disarm disarm -> disarmAround(server, disarm);
                case Payload.Gas ignored -> Show.sound(this, SoundEvents.FIRE_EXTINGUISH, 1.0F, 0.6F);
                default -> {
                    Show.sound(this, SoundEvents.FIRE_EXTINGUISH, 1.0F, 0.8F);
                    hurtAround(server);
                }
            }
        }
        return true;
    }

    private void healAround(ServerLevel level, Payload.Heal heal) {
        double given = heal.given(hurtAround(level));
        Vec3 centre = blastCentre();
        for (ServerPlayer patient : level.players()) {
            if (given > 0 && patient.isAlive() && !patient.isSpectator() && Targets.distance(patient, centre) <= bomb.radius()
                    && Targets.isOpen(level, centre, patient)) {
                patient.heal((float) given);
                Show.puff(level, ParticleTypes.HEART, Targets.middle(patient), 6, 0.4, 0);
            }
        }
        Show.ring(level, ParticleTypes.HAPPY_VILLAGER, centre, bomb.radius());
        Show.puff(level, ParticleTypes.CHERRY_LEAVES, centre, 40, bomb.radius() / 3, 0.05);
        Show.sound(this, SoundEvents.AMETHYST_BLOCK_CHIME, 1.6F, 0.9F);
        finish();
    }

    private void disarmAround(ServerLevel level, Payload.Disarm disarm) {
        hurtAround(level);
        for (LivingEntity monster : Targets.monstersInTheOpen(level, blastCentre(), bomb.radius())) {
            tally.struck = true;
            monster.addEffect(new MobEffectInstance(Arms.RUBBER_PROPS, Clock.ticks(disarm.seconds())), getOwner());
            Show.puff(level, ParticleTypes.WAX_ON, Targets.middle(monster), 10, 0.4, 0);
        }
        Show.ring(level, ParticleTypes.WAX_ON, blastCentre(), bomb.radius());
        Show.puff(level, ParticleTypes.ITEM_SLIME, blastCentre(), 40, bomb.radius() / 3, 0.1);
        Show.sound(this, SoundEvents.SLIME_BLOCK_BREAK, 1.6F, 0.7F);
        finish();
    }

    private void sputter(ServerLevel level) {
        Show.puff(level, ParticleTypes.SMOKE, position().add(0, 0.3, 0), 1, 0.02, 0);
        Show.puff(level, ParticleTypes.SMALL_FLAME, position().add(0, 0.3, 0), 1, 0.02, 0);
    }

    private void burnFuse(ServerLevel level, int fuse) {
        sputter(level);
        if (tickCount == 1) {
            Show.sound(this, SoundEvents.TNT_PRIMED, 1.0F, 1.2F);
        }
        if (tickCount >= fuse) {
            explode(level);
        }
    }

    private void pull(ServerLevel level) {
        Show.ring(level, ParticleTypes.REVERSE_PORTAL, position().add(0, 0.3, 0),
                bomb.radius() * (0.2 + 0.8 * random.nextDouble()));
        for (LivingEntity monster : Targets.monstersInTheOpen(level, blastCentre(), bomb.radius())) {
            Vec3 inwards = position().subtract(monster.position());
            if (inwards.length() > 1) {
                Targets.push(monster, inwards.normalize().scale(Payload.Implode.PULL_SPEED));
            }
        }
        if (tickCount % 5 == 0) {
            Show.sound(this, SoundEvents.ENDERMAN_TELEPORT, 0.8F, 0.5F);
        }
    }

    private void watch(ServerLevel level, Payload.Mine mine) {
        if (settledTicks == 1) {
            Show.sound(this, SoundEvents.TRIPWIRE_ATTACH, 1.0F, 0.8F);
        }
        if (settledTicks < Clock.ticks(mine.armSeconds())) {
            return;
        }
        if (settledTicks == Clock.ticks(mine.armSeconds())) {
            Show.sound(this, SoundEvents.TRIPWIRE_CLICK_ON, 1.0F, 1.4F);
        }
        if (settledTicks % LINGER_EVERY == 0) {
            Show.puff(level, DustParticleOptions.REDSTONE, position().add(0, 0.4, 0), 2, 0.05, 0);
        }
        if (!Targets.monstersInTheOpen(level, blastCentre(), mine.trigger()).isEmpty()) {
            explode(level);
        } else if (settledTicks >= Clock.ticks(mine.seconds())) {
            fizzle(level);
        }
    }

    private void fizzle(ServerLevel level) {
        Show.puff(level, ParticleTypes.SMOKE, position(), 8, 0.1, 0.02);
        Show.sound(this, SoundEvents.FIRE_EXTINGUISH, 0.6F, 1.2F);
        finish();
    }

    private void finish() {
        tally.out--;
        if (tally.out == 0 && !tally.struck && getOwner() instanceof ServerPlayer owner && bomb != null) {
            Charms.backUnderWarranty(owner, new ItemStack(thrown.isEmpty() ? getItem().getItem() : thrown.getItem()));
        }
        discard();
    }

    private void explode(ServerLevel level) {
        light(level);
        switch (bomb.payload()) {
            case Payload.Cluster cluster -> scatter(level, cluster);
            case Payload.Flash flash -> flash(level, flash);
            default -> burst(level);
        }
        finish();
    }

    private void scatter(ServerLevel level, Payload.Cluster cluster) {
        tally.out += cluster.pieces();
        for (int i = 0; i < cluster.pieces(); i++) {
            ThrownExplosive piece = new ThrownExplosive(Arms.THROWN_EXPLOSIVE.get(), level);
            piece.setOwner(getOwner());
            piece.setItem(getItem());
            piece.bomb = new Explosive(bomb.id(), bomb.power(), bomb.radius(), bomb.selfShare(), cluster.piece(i));
            piece.tally = tally;
            piece.setPos(blastCentre());
            Vector flight = cluster.flight(i);
            piece.setDeltaMovement(flight.x(), flight.y(), flight.z());
            level.addFreshEntity(piece);
        }
        Show.puff(level, ParticleTypes.EXPLOSION, blastCentre(), 1, 0, 0);
        Show.sound(this, SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, 1.5F, 1.0F);
    }

    private void flash(ServerLevel level, Payload.Flash flash) {
        Vec3 centre = blastCentre();
        hurtAround(level);
        for (LivingEntity monster : Targets.monstersInTheOpen(level, centre, bomb.radius())) {
            tally.struck = true;
            if (monster instanceof Mob mob && !Monsters.isBoss(mob)) {
                mob.addEffect(new MobEffectInstance(Arms.DAZZLED, Clock.ticks(flash.seconds())), getOwner());
                mob.setTarget(null);
                mob.getNavigation().stop();
                CreatureCombat.hush(mob, Clock.ticks(flash.seconds()));
            }
        }
        if (getOwner() instanceof ServerPlayer thrower && thrower.level() == level && Targets.distance(thrower, centre) <= bomb.radius()
                && Targets.isOpen(level, centre, thrower)
                && flash.blinds(Targets.point(thrower.getEyePosition()), Targets.point(thrower.getLookAngle()), Targets.point(centre))) {
            thrower.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, Clock.ticks(flash.seconds())));
        }
        Show.puff(level, ColorParticleOption.create(ParticleTypes.FLASH, 0xFFFFFFFF), centre, 3, 0.3, 0);
        Show.puff(level, ParticleTypes.END_ROD, centre, 60, 0.2, 0.4);
        Show.sound(this, SoundEvents.FIREWORK_ROCKET_TWINKLE, 1.5F, 1.4F);
        Show.sound(this, SoundEvents.FIREWORK_ROCKET_BLAST, 1.5F, 1.8F);
    }

    private void light(ServerLevel level) {
        Vec3 centre = blastCentre();
        double across = 2 * (bomb.radius() + GAS_NOTICED_WITHIN);
        for (ThrownExplosive other : level.getEntitiesOfClass(ThrownExplosive.class, AABB.ofSize(centre, across, across, across))) {
            if (other != this && other.lingeringTicks > 0 && other.kind() instanceof Payload.Gas
                    && other.position().distanceTo(position()) <= other.bomb.radius() + 1 && Targets.isOpen(level, centre, other)) {
                other.lit = true;
            }
        }
    }

    private void burst(ServerLevel level) {
        hurtAround(level);
        Show.puff(level, ParticleTypes.EXPLOSION_EMITTER, blastCentre(), 1, 0, 0);
        Show.puff(level, ParticleTypes.LARGE_SMOKE, blastCentre(), 40, bomb.radius() / 3, 0.05);
        Show.puff(level, ParticleTypes.FLAME, blastCentre(), 40, bomb.radius() / 4, 0.1);
        Show.sound(this, SoundEvents.GENERIC_EXPLODE, 3.0F, 0.9F);
    }

    private Vec3 blastCentre() {
        return position().add(0, BLAST_HEIGHT, 0);
    }

    private int hurtAround(ServerLevel level) {
        int monsters = 0;
        Vec3 centre = blastCentre();
        double across = 2 * bomb.radius();
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(centre, across, across, across), LivingEntity::isAlive)) {
            Casualty casualty = Targets.casualty(victim, getOwner());
            double damage = bomb.damageTo(casualty, Targets.distance(victim, centre), ServerExplosion.getSeenPercent(centre, victim));
            if (casualty == Casualty.THROWER) {
                damage = ArmourSets.ownBlast(victim, damage);
            }
            if (casualty == Casualty.MONSTER && isPiece()) {
                victim.damageCooldownTime = 0;
            }
            if (damage > 0 && hurt(level, victim, damage)) {
                shake(victim, centre);
                monsters += casualty == Casualty.MONSTER ? 1 : 0;
            }
        }
        return monsters;
    }

    private boolean hurt(ServerLevel level, LivingEntity victim, double damage) {
        boolean hurt = victim.hurtServer(level, level.damageSources().source(Arms.BLAST_DAMAGE, this, getOwner()), (float) damage);
        tally.struck |= hurt && Monsters.isMonster(victim);
        return hurt;
    }

    private boolean isPiece() {
        return getItem().getItem() instanceof ExplosiveItem item && item.explosive().payload() instanceof Payload.Cluster;
    }

    public int coinsTimes() {
        return bomb != null && bomb.payload() instanceof Payload.Tips tips ? tips.times() : 1;
    }

    public boolean throwsBack() {
        return bomb != null && bomb.payload().throwsBack();
    }

    private void shake(LivingEntity victim, Vec3 centre) {
        if (bomb.payload() instanceof Payload.Burn) {
            if (Monsters.isMonster(victim)) {
                victim.igniteForSeconds(Payload.Burn.ABLAZE_SECONDS);
            }
        } else if (throwsBack()) {
            Targets.push(victim, victim.position().subtract(centre), Explosive.SHOVE);
            victim.syncVelocity = true;
        }
    }

    private void linger(ServerLevel level) {
        lingeringTicks--;
        double spread = bomb.radius() * 0.45;
        switch (bomb.payload()) {
            case Payload.Burn ignored -> burnOn(level, spread);
            case Payload.Gas ignored -> {
                level.sendParticles(GAS, getX(), getY() + 0.7, getZ(), 14, spread, 0.5, spread, 0.005);
                if (lit || lingeringTicks % GAS_CHECK_EVERY == 0 && isAnythingBurningInside(level)) {
                    explode(level);
                    return;
                }
            }
            default -> {
                level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, getX(), getY() + 0.8, getZ(), 5, spread, 0.6, spread, 0.005);
                level.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY() + 0.8, getZ(), 12, spread, 0.6, spread, 0.005);
                if (lingeringTicks % SMOKE_EVERY == 0) {
                    blind(level);
                }
            }
        }
        if (lingeringTicks == 0) {
            finish();
        }
    }

    private void burnOn(ServerLevel level, double spread) {
        level.sendParticles(ParticleTypes.FLAME, getX(), getY() + 0.15, getZ(), 14, spread, 0.1, spread, 0.02);
        level.sendParticles(ParticleTypes.LAVA, getX(), getY() + 0.1, getZ(), 1, spread, 0, spread, 0);
        light(level);
        if (lingeringTicks % LINGER_EVERY == 0) {
            hurtAround(level);
            Show.sound(this, SoundEvents.FIRE_AMBIENT, 1.0F, 1.0F);
        }
    }

    private boolean isAnythingBurningInside(ServerLevel level) {
        Vec3 centre = blastCentre();
        double across = 2 * bomb.radius();
        return level.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(centre, across, across, across), LivingEntity::isOnFire).stream()
                .anyMatch(burning -> Targets.distance(burning, centre) <= bomb.radius() && Targets.isOpen(level, centre, burning));
    }

    private void blind(ServerLevel level) {
        for (LivingEntity monster : Targets.monstersInTheOpen(level, blastCentre(), bomb.radius())) {
            tally.struck = true;
            monster.addEffect(new MobEffectInstance(Arms.SMOKE_BLIND, Clock.ticks(Payload.Smoke.BLIND_SECONDS)), getOwner());
            if (monster instanceof Mob mob) {
                mob.setTarget(null);
                mob.getNavigation().stop();
            }
        }
    }
}
