package dev.crawlmode.calling;

import dev.crawlmode.CrawlMode;
import dev.crawlmode.arms.Arms;
import dev.crawlmode.arms.ThrownExplosive;
import dev.crawlmode.combat.Monsters;
import dev.crawlmode.combat.Show;
import dev.crawlmode.combat.Targets;
import dev.crawlmode.enchanting.Enchanting;
import dev.crawlmode.engine.calling.Calling;
import dev.crawlmode.engine.calling.CallingRules;
import dev.crawlmode.engine.calling.Passive;
import dev.crawlmode.engine.calling.Punch;
import dev.crawlmode.engine.homing.Homing;
import dev.crawlmode.magic.BorrowedHound;
import dev.crawlmode.magic.SpellShow;
import dev.crawlmode.magic.Spells;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.living.LivingEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

public final class Passives {
    static final ResourceKey<DamageType> CALLING_DAMAGE =
            ResourceKey.create(Registries.DAMAGE_TYPE, Identifier.fromNamespaceAndPath(CrawlMode.MOD_ID, "calling"));
    private static final CallingRules RULES = CallingRules.shipped();
    private static final String HIT_BEFORE_TAG = "crawlmode_ricochet:";
    private static final String SURPRISED_BY_TAG = "crawlmode_surprised_by:";
    private static final int CORPSE_FUSE = 12;
    private static final int HURT_AGAIN_BELOW = 10;
    private static final int ALMOST_FULL = 19;
    private static final double THROW_LIFT = 0.85;
    private static final double SLAM_PUSH = 0.8;
    private static final double PUNCH_PUSH = 1.5;
    private static final double BELCH_PUSH = 1.2;
    private static final double LIFT = 0.4;
    private static final float ARROW_SPEED = 2;
    private static final Homing ARROW_HOMING = new Homing(20, 60, 16);

    private final CallingHooks hooks;
    private final Later later = new Later();

    private Passives(CallingHooks hooks) {
        this.hooks = hooks;
    }

    public static void register(CallingHooks hooks) {
        Truce.register(hooks);
        Passives passives = new Passives(hooks);
        NeoForge.EVENT_BUS.addListener(passives::rideTheBlast);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOW, passives::strikeFirst);
        NeoForge.EVENT_BUS.addListener(passives::punch);
        NeoForge.EVENT_BUS.addListener(passives::land);
        NeoForge.EVENT_BUS.addListener(passives::burstTheDead);
        NeoForge.EVENT_BUS.addListener(passives::stayUnseen);
        NeoForge.EVENT_BUS.addListener(passives::afterHit);
        NeoForge.EVENT_BUS.addListener(passives::belch);
        NeoForge.EVENT_BUS.addListener(passives::keepAppetite);
    }

    public static CallingRules rules() {
        return RULES;
    }

    private <T extends Passive> Optional<T> passive(Entity entity, Class<T> kind) {
        return entity instanceof ServerPlayer crawler
                ? hooks.passive(crawler.getUUID()).filter(kind::isInstance).map(kind::cast) : Optional.empty();
    }

    private static DamageSource harm(ServerLevel level, ServerPlayer crawler) {
        return level.damageSources().source(CALLING_DAMAGE, crawler);
    }

    private void rideTheBlast(LivingIncomingDamageEvent event) {
        DamageSource source = event.getSource();
        if (source.getEntity() != event.getEntity() || !source.is(DamageTypeTags.IS_EXPLOSION)) {
            return;
        }
        passive(event.getEntity(), Passive.Cannonball.class).ifPresent(ball -> {
            event.setCanceled(true);
            if (source.getDirectEntity() instanceof ThrownExplosive bomb && bomb.throwsBack()) {
                fire((ServerPlayer) event.getEntity(), ball);
            }
        });
    }

    private static void fire(ServerPlayer crawler, Passive.Cannonball ball) {
        Vec3 ahead = Vec3.directionFromRotation(0, crawler.getYRot());
        crawler.setDeltaMovement(ahead.scale(ball.throwSpeed()).add(0, THROW_LIFT, 0));
        crawler.syncVelocity = true;
        crawler.resetFallDistance();
        Show.puff(crawler.level(), ParticleTypes.CLOUD, crawler.position(), 24, 0.3, 0.12);
        Show.sound(crawler.level(), crawler.position(), SoundEvents.FIREWORK_ROCKET_LAUNCH, 1.5F, 0.7F);
    }

    private void land(LivingFallEvent event) {
        passive(event.getEntity(), Passive.Cannonball.class).ifPresent(ball -> {
            event.setCanceled(true);
            double damage = ball.slam(event.getDistance());
            if (damage > 0) {
                slam((ServerPlayer) event.getEntity(), ball.radius(), damage);
            }
        });
    }

    private static void slam(ServerPlayer crawler, double radius, double damage) {
        ServerLevel level = crawler.level();
        hurtAround(crawler, radius, damage, SLAM_PUSH);
        BlockState ground = level.getBlockState(crawler.blockPosition().below());
        for (double ring : new double[] {radius / 3, radius * 2 / 3, radius}) {
            int puffs = (int) (ring * 8);
            for (int i = 0; i < puffs; i++) {
                Vec3 at = crawler.position().add(Show.onCircle(i, puffs).scale(ring)).add(0, 0.15, 0);
                if (!ground.isAir()) {
                    Show.puff(level, new BlockParticleOption(ParticleTypes.BLOCK, ground), at, 3, 0.1, 0.15);
                }
                Show.drift(level, ParticleTypes.CLOUD, at, new Vec3(0, 0.08, 0));
            }
        }
        Show.sound(level, crawler.position(), SoundEvents.MACE_SMASH_GROUND_HEAVY, 1.5F, 0.8F);
    }

    private static void hurtAround(ServerPlayer crawler, double radius, double damage, double push) {
        ServerLevel level = crawler.level();
        for (LivingEntity monster : Targets.monstersInTheOpen(level, crawler.getEyePosition(), radius)) {
            monster.hurtServer(level, harm(level, crawler), (float) damage);
            throwAway(crawler, monster, push);
        }
    }

    private static void throwAway(ServerPlayer from, LivingEntity monster, double push) {
        Vec3 away = monster.position().subtract(from.position()).horizontal();
        Vec3 way = away.lengthSqr() < 1.0E-4 ? Vec3.directionFromRotation(0, from.getYRot()) : away.normalize();
        Targets.push(monster, way.scale(push).add(0, LIFT, 0), 1);
    }

    private void strikeFirst(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof Mob monster) || !Monsters.isMonster(monster)
                || monster.damageCooldownTime > HURT_AGAIN_BELOW) {
            return;
        }
        Entity attacker = event.getSource().getEntity();
        passive(attacker, Passive.Unseen.class).filter(unseen -> !hasNoticed(monster, attacker)
                && monster.addTag(SURPRISED_BY_TAG + attacker.getUUID())).ifPresent(unseen -> {
            event.setAmount((float) (event.getAmount() * unseen.surprise()));
            ServerPlayer crawler = (ServerPlayer) attacker;
            Show.puff(crawler.level(), ParticleTypes.ENCHANTED_HIT, Targets.middle(monster), 30, 0.4, 0.4);
            Show.sound(crawler.level(), monster.position(), SoundEvents.PLAYER_ATTACK_CRIT, 1.5F, 0.6F);
            tell(crawler, "message.crawlmode.calling.surprise", ChatFormatting.AQUA);
        });
    }

    private static boolean hasNoticed(Mob monster, Entity crawler) {
        return monster.getTarget() == crawler || monster.getLastHurtByMob() == crawler;
    }

    private void stayUnseen(LivingEvent.LivingVisibilityEvent event) {
        if (event.getLookingEntity() instanceof Mob monster && monster.getAttributes().hasAttribute(Attributes.FOLLOW_RANGE)
                && !hasNoticed(monster, event.getEntity())) {
            passive(event.getEntity(), Passive.Unseen.class).ifPresent(unseen -> event.modifyVisibility(Math.min(1,
                    unseen.noticedWithin(event.getEntity().isShiftKeyDown()) / monster.getAttributeValue(Attributes.FOLLOW_RANGE))));
        }
    }

    private void punch(LivingIncomingDamageEvent event) {
        LivingEntity monster = event.getEntity();
        if (!event.getSource().is(DamageTypes.PLAYER_ATTACK) || !(event.getSource().getEntity() instanceof ServerPlayer crawler)
                || !crawler.getMainHandItem().isEmpty() || !Monsters.isMonster(monster)
                || monster.damageCooldownTime > HURT_AGAIN_BELOW) {
            return;
        }
        hooks.punch(crawler.getUUID()).ifPresent(punch -> {
            double power = punch.power() * crawler.getAttackStrengthScale(0.5F);
            event.setAmount((float) ((event.getAmount() + power) * punch.factor()));
            show(crawler, monster, punch);
        });
    }

    private void show(ServerPlayer crawler, LivingEntity monster, Punch punch) {
        ServerLevel level = crawler.level();
        Vec3 at = Targets.middle(monster);
        if (punch.finishes()) {
            later.in(1, () -> throwAway(crawler, monster, PUNCH_PUSH));
            Show.puff(level, ParticleTypes.EXPLOSION, at, 1, 0, 0);
            Show.puff(level, ParticleTypes.CRIT, at, 40, 0.3, 0.6);
            Show.sound(level, at, SoundEvents.ANVIL_LAND, 0.5F, 1.4F);
            tell(crawler, "message.crawlmode.calling.finish", ChatFormatting.GOLD);
        } else {
            Show.puff(level, ParticleTypes.CRIT, at, 4 * punch.count(), 0.2, 0.2);
            Show.sound(level, at, SoundEvents.PLAYER_ATTACK_STRONG, 0.8F, 0.8F + 0.2F * punch.count());
            crawler.sendOverlayMessage(Component.translatable("message.crawlmode.calling.punch", punch.count())
                    .withStyle(ChatFormatting.YELLOW));
        }
    }

    private void burstTheDead(LivingDeathEvent event) {
        LivingEntity dead = event.getEntity();
        DamageSource source = event.getSource();
        if (!source.is(DamageTypeTags.IS_EXPLOSION) || !Monsters.isMonster(dead)) {
            return;
        }
        passive(source.getEntity(), Passive.ChainBurst.class).ifPresent(chain -> {
            ServerPlayer crawler = (ServerPlayer) source.getEntity();
            ServerLevel level = crawler.level();
            double damage = chain.burst(dead.getMaxHealth());
            Show.sound(level, dead.position(), SoundEvents.CREEPER_PRIMED, 1, 1.6F);
            later.in(CORPSE_FUSE, () -> burst(level, crawler, Targets.middle(dead), chain.radius(), damage));
        });
    }

    private static void burst(ServerLevel level, ServerPlayer crawler, Vec3 at, double radius, double damage) {
        Show.puff(level, ParticleTypes.EXPLOSION_EMITTER, at, 1, 0, 0);
        Show.puff(level, ParticleTypes.FIREWORK, at, 50, 0.2, 0.25);
        Show.sound(level, at, SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, 2, 0.9F);
        for (LivingEntity monster : Targets.monstersInTheOpen(level, at, radius)) {
            monster.hurtServer(level, level.damageSources().source(Arms.BLAST_DAMAGE, crawler), (float) damage);
        }
    }

    private void afterHit(LivingDamageEvent.Post event) {
        LivingEntity victim = event.getEntity();
        if (!Monsters.isMonster(victim) || !(event.getSource().getEntity() instanceof ServerPlayer crawler)) {
            return;
        }
        passive(crawler, Passive.Defiance.class).ifPresent(defiance -> defy(crawler, defiance, event.getHealthDamage()));
        if (event.getSource().getDirectEntity() instanceof AbstractArrow arrow && !(arrow instanceof ThrownTrident)) {
            passive(crawler, Passive.Ricochet.class)
                    .ifPresent(ricochet -> bounce(crawler, arrow, victim, ricochet, event.getInflictedDamage()));
        }
    }

    private static void defy(ServerPlayer crawler, Passive.Defiance defiance, double damage) {
        double healed = crawler.isAlive() ? defiance.healed(crawler.getHealth() / crawler.getMaxHealth(), damage) : 0;
        if (healed > 0) {
            crawler.heal((float) healed);
            Show.puff(crawler.level(), ParticleTypes.HEART, crawler.getEyePosition().add(crawler.getLookAngle()), 4, 0.4, 0.05);
            Show.sound(crawler.level(), crawler.position(), SoundEvents.WARDEN_HEARTBEAT, 1.5F, 1.4F);
            tell(crawler, "message.crawlmode.calling.defiance", ChatFormatting.GREEN);
        }
    }

    private static ItemStack plain(ItemStack weapon) {
        return weapon == null || weapon.isEmpty() ? null : new ItemStack(weapon.getItem());
    }

    private static void bounce(ServerPlayer crawler, AbstractArrow arrow, LivingEntity victim, Passive.Ricochet ricochet, double damage) {
        List<String> hitBefore = arrow.entityTags().stream().filter(tag -> tag.startsWith(HIT_BEFORE_TAG)).toList();
        if (hitBefore.size() >= ricochet.jumps()) {
            return;
        }
        ServerLevel level = crawler.level();
        Vec3 from = Targets.middle(victim);
        Targets.monstersInTheOpen(level, from, ricochet.range()).stream()
                .filter(monster -> monster != victim && !hitBefore.contains(HIT_BEFORE_TAG + monster.getUUID()))
                .min(Comparator.comparingDouble(monster -> monster.distanceToSqr(victim)))
                .ifPresent(next -> {
                    Vec3 way = Targets.middle(next).subtract(from).normalize();
                    Vec3 start = from.add(way.scale(victim.getBbWidth() * 0.5 + 0.4));
                    Arrow bounced = new Arrow(level, start.x, start.y, start.z, new ItemStack(Items.ARROW),
                            plain(arrow.getWeaponItem()));
                    bounced.setOwner(crawler);
                    bounced.pickup = AbstractArrow.Pickup.DISALLOWED;
                    bounced.setNoGravity(true);
                    bounced.setBaseDamage(damage * ricochet.keeps() / ARROW_SPEED);
                    bounced.shoot(way.x, way.y, way.z, ARROW_SPEED, 0);
                    hitBefore.forEach(bounced::addTag);
                    bounced.addTag(HIT_BEFORE_TAG + victim.getUUID());
                    Enchanting.makeHoming(bounced, ARROW_HOMING);
                    level.addFreshEntity(bounced);
                    Show.line(level, ParticleTypes.CRIT, start, Targets.middle(next), 0.5, 0.05);
                    Show.sound(level, from, SoundEvents.NOTE_BLOCK_BELL.value(), 1.5F, 1.2F + 0.4F * hitBefore.size());
                });
    }

    private void belch(LivingEntityUseItemEvent.Finish event) {
        if (!event.getItem().has(DataComponents.FOOD)) {
            return;
        }
        passive(event.getEntity(), Passive.Belch.class).ifPresent(belch -> {
            ServerPlayer crawler = (ServerPlayer) event.getEntity();
            ServerLevel level = crawler.level();
            crawler.heal((float) belch.heal());
            hurtAround(crawler, belch.radius(), belch.power(), BELCH_PUSH);
            for (int i = 0; i < 40; i++) {
                Vec3 out = Show.onCircle(i, 40);
                Show.drift(level, ParticleTypes.SNEEZE, crawler.getEyePosition().add(out.scale(0.6)), out.scale(0.35));
                Show.drift(level, ParticleTypes.CLOUD, crawler.position().add(out.scale(0.6)).add(0, 0.6, 0), out.scale(0.4));
            }
            Show.sound(level, crawler.position(), SoundEvents.PLAYER_BURP, 3, 0.5F);
            Show.sound(level, crawler.position(), SoundEvents.RAVAGER_ROAR, 0.7F, 1.6F);
        });
    }

    private void keepAppetite(PlayerTickEvent.Post event) {
        if (event.getEntity().getFoodData().getFoodLevel() > ALMOST_FULL) {
            passive(event.getEntity(), Passive.Belch.class)
                    .ifPresent(belch -> event.getEntity().getFoodData().setFoodLevel(ALMOST_FULL));
        }
    }

    private static void tell(ServerPlayer crawler, String key, ChatFormatting colour) {
        crawler.sendOverlayMessage(Component.translatable(key).withStyle(colour));
    }

    public static void strike(ServerPlayer crawler, Calling calling) {
        switch (calling.passive()) {
            case Passive.Encore ignored -> {
                Show.puff(crawler.level(), ParticleTypes.NOTE, crawler.position().add(0, 1.8, 0), 8, 0.6, 1);
                SpellShow.gesture(crawler.level(), crawler, calling.colour());
                Show.sound(crawler.level(), crawler.position(), SoundEvents.NOTE_BLOCK_CHIME.value(), 1.5F, 1.6F);
                tell(crawler, "message.crawlmode.calling.encore", ChatFormatting.LIGHT_PURPLE);
            }
            case Passive.Pack pack -> BorrowedHound.join(crawler.level(), crawler, calling.colour(), pack.power(), pack.ticks(), pack.most());
            case Passive.Showtime show -> {
                Spells.spotlight(crawler.level(), crawler, calling.colour(), show.radius(), show.ticks(), show.bosses());
                Show.sound(crawler.level(), crawler.position(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 0.8F, 1.3F);
                tell(crawler, "message.crawlmode.calling.showtime", ChatFormatting.YELLOW);
            }
            case Passive.Cannonball ignored -> { }
            case Passive.ChainBurst ignored -> { }
            case Passive.Combo ignored -> { }
            case Passive.Unseen ignored -> { }
            case Passive.Defiance ignored -> { }
            case Passive.Ricochet ignored -> { }
            case Passive.Belch ignored -> { }
        }
    }

    public static void begin(ServerPlayer crawler, String calling) {
        Spells.celebrate(crawler, RULES.find(calling).orElseThrow().colour());
        Show.sound(crawler.level(), crawler.position(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1, 1);
    }
}
