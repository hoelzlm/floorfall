package dev.crawlmode.calling;

import dev.crawlmode.CrawlMode;
import dev.crawlmode.arms.Arms;
import dev.crawlmode.arms.ThrownExplosive;
import dev.crawlmode.combat.LoadedBlocks;
import dev.crawlmode.combat.Monsters;
import dev.crawlmode.combat.Show;
import dev.crawlmode.combat.Targets;
import dev.crawlmode.creature.Allegiance;
import dev.crawlmode.enchanting.Enchanting;
import dev.crawlmode.engine.calling.Calling;
import dev.crawlmode.engine.calling.CallingRules;
import dev.crawlmode.engine.calling.Deed;
import dev.crawlmode.engine.calling.Passive;
import dev.crawlmode.engine.calling.Punch;
import dev.crawlmode.engine.homing.Homing;
import dev.crawlmode.magic.BorrowedHound;
import dev.crawlmode.magic.SpellShow;
import dev.crawlmode.magic.Spells;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.BiConsumer;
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
import net.minecraft.world.food.FoodData;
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
    private static final double SKIP_SPEED = 0.8;
    private static final double SKIP_LIFT = 0.75;
    private static final double PULLED = 0.22;
    private static final int HICCUP_EVERY = 24;
    private static final double BURP_WIDTH = 1.2;
    private static final double LIFT = 0.4;
    private static final float ARROW_SPEED = 2;
    private static final Homing ARROW_HOMING = new Homing(20, 60, 16);

    private static final class Flight {
        private int skips;
    }

    private final Crew crew;
    private final CallingHooks hooks;
    private final Later later;
    private final Memory<Flight> flights;

    private Passives(Crew crew) {
        this.crew = crew;
        this.hooks = crew.hooks();
        this.later = crew.later();
        this.flights = crew.memory(Flight::new);
    }

    public static void register(CallingHooks hooks, BiConsumer<UUID, Deed> film) {
        Truce.register(hooks);
        Crew crew = new Crew(hooks);
        Passives passives = new Passives(crew);
        NeoForge.EVENT_BUS.addListener(passives::rideTheBlast);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOW, passives::strikeFirst);
        NeoForge.EVENT_BUS.addListener(passives::punch);
        NeoForge.EVENT_BUS.addListener(passives::land);
        NeoForge.EVENT_BUS.addListener(passives::burstTheDead);
        NeoForge.EVENT_BUS.addListener(passives::stayUnseen);
        NeoForge.EVENT_BUS.addListener(passives::afterHit);
        NeoForge.EVENT_BUS.addListener(passives::belch);
        NeoForge.EVENT_BUS.addListener(passives::keepAppetite);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOW, passives::rage);
        NeoForge.EVENT_BUS.addListener(passives::beForgotten);
        Wildfire.register(crew);
        Swoop.register(crew);
        Bulwark.register(crew);
        Variety.register(crew);
        Bottles.register(crew);
        Tether.register(crew);
        Frost.register(crew);
        Grudges.register(crew);
        Employer.register(crew);
        Costumes.register(crew);
        Parcels.register(crew);
        Gathering.register(crew);
        Donations.register(crew);
        Fans.register(crew);
        Sidesteps.register(crew);
        PetBond.register(crew);
        Lectures.register(crew);
        FallingScenery.register(crew);
        Litter.register(crew);
        WetFloor.register(crew);
        Filming.register(film);
    }

    public static CallingRules rules() {
        return RULES;
    }

    private <T extends Passive> Optional<T> passive(Entity entity, Class<T> kind) {
        return crew.passive(entity, kind);
    }

    static DamageSource harm(ServerLevel level, ServerPlayer crawler) {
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
                flights.of(event.getEntity()).skips = 0;
                fire((ServerPlayer) event.getEntity(), ball);
            }
        });
    }

    private static void fire(ServerPlayer crawler, Passive.Cannonball ball) {
        Vec3 ahead = Vec3.directionFromRotation(0, crawler.getYRot());
        crawler.setDeltaMovement(ahead.scale(ball.throwSpeed()).add(0, ball.lift(), 0));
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
                skip((ServerPlayer) event.getEntity(), ball);
            }
        });
    }

    private void skip(ServerPlayer crawler, Passive.Cannonball ball) {
        Flight flight = flights.of(crawler);
        if (flight.skips >= ball.skips()) {
            flight.skips = 0;
            return;
        }
        flight.skips++;
        crawler.setDeltaMovement(Vec3.directionFromRotation(0, crawler.getYRot()).scale(SKIP_SPEED).add(0, SKIP_LIFT, 0));
        crawler.syncVelocity = true;
    }

    private static void slam(ServerPlayer crawler, double radius, double damage) {
        ServerLevel level = crawler.level();
        hurtAround(crawler, radius, damage, Passive.Cannonball.PUSH);
        BlockState ground = LoadedBlocks.at(level, crawler.blockPosition().below());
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

    static void hurtAround(ServerPlayer crawler, double radius, double damage, double push) {
        ServerLevel level = crawler.level();
        for (LivingEntity monster : Targets.monstersInTheOpen(level, crawler.getEyePosition(), radius)) {
            monster.hurtServer(level, harm(level, crawler), (float) damage);
            throwAway(crawler, monster, push);
        }
    }

    static void throwAway(ServerPlayer from, LivingEntity monster, double push) {
        Vec3 away = monster.position().subtract(from.position()).horizontal();
        Vec3 way = away.lengthSqr() < 1.0E-4 ? Vec3.directionFromRotation(0, from.getYRot()) : away.normalize();
        Targets.push(monster, way.scale(push).add(0, LIFT, 0), 1);
    }

    private void strikeFirst(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof Mob monster) || !Monsters.isMonster(monster)
                || Crew.isStillHurting(monster)) {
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

    private void beForgotten(LivingDeathEvent event) {
        Crew.killer(event).ifPresent(crawler -> passive(crawler, Passive.Unseen.class).filter(unseen -> unseen.forget() > 0)
                .ifPresent(unseen -> {
                    for (LivingEntity witness : Targets.monstersAround(crawler.level(), crawler.position(), unseen.forget())) {
                        if (witness instanceof Mob monster && !Monsters.isBoss(monster) && hasNoticed(monster, crawler)) {
                            monster.setTarget(null);
                            monster.setLastHurtByMob(null);
                            monster.removeTag(SURPRISED_BY_TAG + crawler.getUUID());
                            Show.puff(crawler.level(), ParticleTypes.POOF, monster.getEyePosition(), 6, 0.2, 0.02);
                        }
                    }
                }));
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
                || Crew.isStillHurting(monster)) {
            return;
        }
        hooks.punch(crawler.getUUID()).ifPresent(punch -> {
            double power = punch.power() * crawler.getAttackStrengthScale(0.5F);
            event.setAmount((float) ((event.getAmount() + power) * punch.factor()));
            show(crawler, monster, punch);
            passive(crawler, Passive.Combo.class).filter(combo -> punch.finishes() && combo.sweep() > 0).ifPresent(combo -> {
                float amount = event.getAmount();
                later.in(1, () -> hurtOthers(crawler, monster, Targets.middle(crawler), combo.sweep(), amount));
            });
        });
    }

    static void hurtOthers(ServerPlayer crawler, LivingEntity spared, Vec3 centre, double radius, double damage) {
        ServerLevel level = crawler.level();
        Targets.monstersInTheOpen(level, centre, radius).stream().filter(monster -> monster != spared).forEach(monster -> {
            monster.hurtServer(level, harm(level, crawler), (float) damage);
            Show.puff(level, ParticleTypes.CRIT, Targets.middle(monster), 12, 0.3, 0.3);
        });
        Show.ring(level, ParticleTypes.CLOUD, centre, radius);
    }

    private void show(ServerPlayer crawler, LivingEntity monster, Punch punch) {
        ServerLevel level = crawler.level();
        Vec3 at = Targets.middle(monster);
        if (punch.finishes()) {
            later.in(1, () -> throwAway(crawler, monster, Passive.Combo.PUSH));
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
        if (!source.is(DamageTypeTags.IS_EXPLOSION) || !Monsters.isMonster(dead) || Allegiance.isUnpaid(dead)) {
            return;
        }
        passive(source.getEntity(), Passive.ChainBurst.class).ifPresent(chain -> {
            ServerPlayer crawler = (ServerPlayer) source.getEntity();
            ServerLevel level = crawler.level();
            double damage = chain.burst(dead.getMaxHealth());
            Show.sound(level, dead.position(), SoundEvents.CREEPER_PRIMED, 1, 1.6F);
            Vec3 at = Targets.middle(dead);
            if (chain.pull() > 0) {
                later.in(1, () -> pull(level, at, chain.radius(), chain.pull()));
            }
            later.in(chain.fuseTicks(), () -> burst(level, crawler, at, chain.radius(), damage));
        });
    }

    static void pull(ServerLevel level, Vec3 to, double radius, double strength) {
        for (LivingEntity monster : Targets.monstersInTheOpen(level, to, radius)) {
            Vec3 way = to.subtract(Targets.middle(monster)).horizontal();
            if (!Monsters.isBoss(monster)) {
                Targets.push(monster, way.scale(strength * PULLED).add(0, 0.15, 0));
            }
            Show.line(level, ParticleTypes.PORTAL, Targets.middle(monster), to, 0.8, 0.05);
        }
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

    private void rage(LivingIncomingDamageEvent event) {
        if (event.getSource().getEntity() instanceof ServerPlayer crawler && Monsters.isMonster(event.getEntity())) {
            passive(crawler, Passive.Defiance.class).ifPresent(defiance -> event.setAmount((float) (event.getAmount()
                    * defiance.times(crawler.getHealth() / crawler.getMaxHealth()))));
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
                .min(Comparator.comparingDouble(monster -> ricochet.biggest() ? -monster.getHealth() : monster.distanceToSqr(victim)))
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
            crawler.heal((float) belch.heal());
            burp(crawler, belch);
            for (int i = 1; i <= belch.hiccups(); i++) {
                later.in(i * HICCUP_EVERY, () -> {
                    if (crawler.isAlive() && passive(crawler, Passive.Belch.class).isPresent()) {
                        burp(crawler, belch);
                    }
                });
            }
        });
    }

    private static void burp(ServerPlayer crawler, Passive.Belch belch) {
        ServerLevel level = crawler.level();
        if (belch.reach() > 0) {
            shoutAhead(level, crawler, belch);
        } else {
            hurtAround(crawler, belch.radius(), belch.power(), Passive.Belch.PUSH);
            for (int i = 0; i < 40; i++) {
                Vec3 out = Show.onCircle(i, 40);
                Show.drift(level, ParticleTypes.SNEEZE, crawler.getEyePosition().add(out.scale(0.6)), out.scale(0.35));
                Show.drift(level, ParticleTypes.CLOUD, crawler.position().add(out.scale(0.6)).add(0, 0.6, 0), out.scale(0.4));
            }
        }
        Show.sound(level, crawler.position(), SoundEvents.PLAYER_BURP, 3, 0.5F);
        Show.sound(level, crawler.position(), SoundEvents.RAVAGER_ROAR, 0.7F, 1.6F);
    }

    private static void shoutAhead(ServerLevel level, ServerPlayer crawler, Passive.Belch belch) {
        Vec3 path = crawler.getLookAngle().scale(belch.reach());
        for (LivingEntity monster : Targets.monstersAlong(level, crawler, path, BURP_WIDTH)) {
            monster.hurtServer(level, harm(level, crawler), (float) belch.power());
            throwAway(crawler, monster, Passive.Belch.PUSH);
        }
        Vec3 mouth = crawler.getEyePosition();
        Show.line(level, ParticleTypes.SNEEZE, mouth, Targets.untilBlocked(crawler, mouth, mouth.add(path)), 0.4, 0.3);
    }

    private void keepAppetite(PlayerTickEvent.Post event) {
        passive(event.getEntity(), Passive.Belch.class).ifPresent(belch -> {
            FoodData food = event.getEntity().getFoodData();
            food.setFoodLevel(belch.appetite(food.getFoodLevel()));
        });
    }

    static void tell(ServerPlayer crawler, String key, ChatFormatting colour) {
        crawler.sendOverlayMessage(Component.translatable(key).withStyle(colour));
    }

    public static void strike(ServerPlayer crawler, Calling calling, Passive.RewardsKills passive) {
        switch (passive) {
            case Passive.Encore ignored -> {
                Show.puff(crawler.level(), ParticleTypes.NOTE, crawler.position().add(0, 1.8, 0), 8, 0.6, 1);
                SpellShow.gesture(crawler.level(), crawler, calling.colour());
                Show.sound(crawler.level(), crawler.position(), SoundEvents.NOTE_BLOCK_CHIME.value(), 1.5F, 1.6F);
                tell(crawler, "message.crawlmode.calling.encore", ChatFormatting.LIGHT_PURPLE);
            }
            case Passive.Pack pack -> BorrowedHound.join(crawler.level(), crawler, calling.colour(), pack.power(), pack.ticks(), pack.most());
            case Passive.Showtime show -> {
                if (show.spellbound()) {
                    captivate(crawler, show);
                } else {
                    Spells.spotlight(crawler.level(), crawler, calling.colour(), show.radius(), show.ticks(), show.bosses());
                }
                Show.sound(crawler.level(), crawler.position(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 0.8F, 1.3F);
                tell(crawler, "message.crawlmode.calling.showtime", ChatFormatting.YELLOW);
            }
        }
    }

    private static void captivate(ServerPlayer crawler, Passive.Showtime show) {
        for (LivingEntity monster : Targets.monstersInTheOpen(crawler.level(), crawler.getEyePosition(), show.radius())) {
            Holds.hold(monster, show.seconds());
            Show.puff(crawler.level(), ParticleTypes.NOTE, monster.getEyePosition().add(0, 0.5, 0), 3, 0.2, 1);
        }
    }

    public static void begin(ServerPlayer crawler, String calling) {
        Spells.celebrate(crawler, RULES.find(calling).orElseThrow().colour());
        Show.sound(crawler.level(), crawler.position(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1, 1);
    }
}
