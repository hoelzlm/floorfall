package dev.crawlmode.arms;

import dev.crawlmode.combat.Monsters;
import dev.crawlmode.combat.Show;
import dev.crawlmode.combat.Targets;
import dev.crawlmode.engine.Clock;
import dev.crawlmode.engine.arms.Charm;
import dev.crawlmode.npc.CrawlPet;
import dev.crawlmode.npc.NpcTypes;
import java.util.Comparator;
import java.util.Optional;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

final class Charms {
    private static final int LOOK_BACK_EVERY = 10;
    private static final int REVEALED_FOR = 15;
    private static final int LONGEST_STREAK = 1000;

    static final class Moment {
        private boolean sneaking;
        private int sprinted;
        private int killsUnhurt;
    }

    private Charms() {}

    static void register() {
        NeoForge.EVENT_BUS.addListener(Charms::onTick);
        NeoForge.EVENT_BUS.addListener(Charms::catchMissile);
        NeoForge.EVENT_BUS.addListener(Charms::onIncoming);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOW, Charms::insure);
        NeoForge.EVENT_BUS.addListener(Charms::onHurt);
        NeoForge.EVENT_BUS.addListener(Charms::onKill);
        NeoForge.EVENT_BUS.addListener(Charms::drinkFaster);
    }

    private static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer crawler)) {
            return;
        }
        ServerLevel level = crawler.level();
        Moment moment = crawler.getData(Arms.MOMENT);
        TrinketSlot.charm(crawler, Charm.Magnet.class).ifPresent(magnet -> attract(crawler, level, magnet));
        if (crawler.tickCount % LOOK_BACK_EVERY == 0) {
            TrinketSlot.charm(crawler, Charm.Mirror.class).ifPresent(mirror -> lookBack(crawler, level, mirror));
        }
        boolean sneaking = crawler.isShiftKeyDown();
        if (sneaking && !moment.sneaking) {
            TrinketSlot.charm(crawler, Charm.Squeak.class).ifPresent(toy -> squeak(crawler, level, toy));
        }
        moment.sneaking = sneaking;
        TrinketSlot.charm(crawler, Charm.Peels.class).ifPresent(peels -> {
            moment.sprinted = crawler.isSprinting() && crawler.onGround() ? moment.sprinted + 1 : moment.sprinted;
            if (moment.sprinted >= Clock.ticks(peels.every())) {
                moment.sprinted = 0;
                BananaPeel.drop(crawler, peels);
            }
        });
        TrinketSlot.charm(crawler, Charm.Spring.class).filter(spring -> crawler.fallDistance >= Charm.Spring.SHORTEST_FALL)
                .ifPresent(spring -> stomp(crawler, level, spring));
        if (!(TrinketSlot.worn(crawler).getItem() instanceof TrinketItem item && item.trinket().charm() instanceof Charm.Record)) {
            moment.killsUnhurt = 0;
        }
    }

    private static void attract(ServerPlayer crawler, ServerLevel level, Charm.Magnet magnet) {
        Vec3 pocket = Targets.middle(crawler);
        for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, crawler.getBoundingBox().inflate(magnet.reach()),
                item -> !item.hasPickUpDelay() && Targets.distance(item, pocket) <= magnet.reach())) {
            Player nearest = level.getNearestPlayer(item, magnet.reach());
            if ((nearest == null || nearest == crawler) && Targets.isOpen(level, pocket, item)) {
                item.setDeltaMovement(pocket.subtract(item.position()).normalize().scale(magnet.speed()));
                item.needsSync = true;
            }
        }
    }

    private static void lookBack(ServerPlayer crawler, ServerLevel level, Charm.Mirror mirror) {
        for (LivingEntity monster : Targets.monstersInTheOpen(level, crawler.getEyePosition(), mirror.reach())) {
            if (monster instanceof Mob mob && mob.getTarget() == crawler && isBehind(crawler, mirror, monster.position())) {
                monster.addEffect(new MobEffectInstance(MobEffects.GLOWING, REVEALED_FOR, 0, false, false));
            }
        }
    }

    private static boolean isBehind(ServerPlayer crawler, Charm.Mirror mirror, Vec3 at) {
        return mirror.isBehind(Targets.point(Vec3.directionFromRotation(0, crawler.getYRot())),
                Targets.point(at.subtract(crawler.position())));
    }

    private static void squeak(ServerPlayer crawler, ServerLevel level, Charm.Squeak toy) {
        TrinketSlot.coolDown(crawler, toy.every());
        for (LivingEntity monster : Targets.monstersInTheOpen(level, crawler.getEyePosition(), toy.reach())) {
            if (monster instanceof Mob mob && !Monsters.isBoss(mob)) {
                mob.setTarget(crawler);
                Show.puff(level, ParticleTypes.ANGRY_VILLAGER, monster.getEyePosition().add(0, 0.5, 0), 2, 0.2, 0);
            }
        }
        Show.puff(level, ParticleTypes.NOTE, crawler.getEyePosition(), 6, 0.4, 1);
        Show.sound(crawler, SoundEvents.BAT_AMBIENT, 1.5F, 1.2F);
        Show.sound(crawler, SoundEvents.BAT_AMBIENT, 1.5F, 1.7F);
    }

    private static void stomp(ServerPlayer crawler, ServerLevel level, Charm.Spring spring) {
        Optional<LivingEntity> below = level.getEntitiesOfClass(LivingEntity.class, crawler.getBoundingBox().expandTowards(0, -0.4, 0),
                entity -> entity.isAlive() && Monsters.isMonster(entity) && crawler.getY() > Targets.middle(entity).y
                        && Targets.isOpen(level, Targets.middle(crawler), entity)).stream()
                .min(Comparator.comparingDouble(entity -> entity.distanceToSqr(crawler)));
        below.ifPresent(monster -> {
            TrinketSlot.coolDown(crawler, spring.every());
            monster.hurtServer(level, level.damageSources().source(Arms.OUTFIT_DAMAGE, crawler), (float) spring.stomp(crawler.fallDistance));
            Vec3 speed = crawler.getDeltaMovement();
            crawler.setDeltaMovement(speed.x, spring.lift(), speed.z);
            crawler.syncVelocity = true;
            crawler.resetFallDistance();
            Show.puff(level, ParticleTypes.CLOUD, monster.getEyePosition(), 12, 0.3, 0.1);
            Show.sound(crawler, SoundEvents.SLIME_BLOCK_FALL, 1.4F, 1.4F);
        });
    }

    private static void catchMissile(ProjectileImpactEvent event) {
        Projectile missile = event.getProjectile();
        if (event.isCanceled() || !(event.getRayTraceResult() instanceof EntityHitResult hit)
                || !(hit.getEntity() instanceof ServerPlayer crawler) || !Monsters.isMonster(missile.getOwner())) {
            return;
        }
        TrinketSlot.charm(crawler, Charm.Mitt.class).ifPresent(mitt -> {
            event.setCanceled(true);
            missile.discard();
            TrinketSlot.coolDown(crawler, mitt.every());
            Show.puff(crawler.level(), ParticleTypes.POOF, missile.position(), 6, 0.1, 0.02);
            Show.sound(crawler, SoundEvents.WOOL_HIT, 1.4F, 0.8F);
        });
    }

    private static void onIncoming(LivingIncomingDamageEvent event) {
        if (event.getEntity() instanceof ServerPlayer crawler && event.getSource().getSourcePosition() != null
                && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            TrinketSlot.charm(crawler, Charm.Mirror.class)
                    .filter(mirror -> isBehind(crawler, mirror, event.getSource().getSourcePosition()))
                    .ifPresent(mirror -> event.setAmount((float) mirror.taken(event.getAmount())));
        }
        if (event.getSource().getEntity() instanceof ServerPlayer crawler && Monsters.isMonster(event.getEntity())) {
            TrinketSlot.charm(crawler, Charm.Record.class).ifPresent(record ->
                    event.setAmount((float) (event.getAmount() * record.times(crawler.getData(Arms.MOMENT).killsUnhurt))));
        }
    }

    private static void insure(LivingDamageEvent.Pre event) {
        if (!(event.getEntity() instanceof ServerPlayer crawler) || event.getNewDamage() <= 0
                || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return;
        }
        TrinketSlot.charm(crawler, Charm.Insurance.class).ifPresent(policy -> {
            Charm.Insurance.Claim claim = policy.settle(event.getNewDamage(), crawler.getInventory().countItem(NpcTypes.COIN.get()));
            if (claim.coins() > 0) {
                crawler.getInventory().clearOrCountMatchingItems(stack -> stack.is(NpcTypes.COIN.get()), false, claim.coins(),
                        crawler.inventoryMenu.getCraftSlots());
                event.setNewDamage((float) claim.damage());
                Show.sound(crawler, SoundEvents.CHAIN_BREAK, 0.7F, 1.8F);
            }
        });
    }

    private static void onHurt(LivingDamageEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer crawler && event.getInflictedDamage() > 0) {
            crawler.getData(Arms.MOMENT).killsUnhurt = 0;
        }
        if (event.getSource().getEntity() instanceof ServerPlayer crawler && event.getEntity() instanceof Mob monster
                && monster.isAlive() && Monsters.isMonster(monster)) {
            TrinketSlot.charm(crawler, Charm.Pouch.class).ifPresent(pouch -> sendPet(crawler, crawler.level(), pouch, monster));
        }
    }

    private static void sendPet(ServerPlayer crawler, ServerLevel level, Charm.Pouch pouch, Mob monster) {
        level.getEntitiesOfClass(CrawlPet.class, monster.getBoundingBox().inflate(pouch.reach()),
                pet -> pet.isAlive() && pet.isOwnedBy(crawler) && pet.canAttack(monster)
                        && Targets.isOpen(level, pet.getEyePosition(), monster)).stream().findFirst().ifPresent(pet -> {
                            TrinketSlot.coolDown(crawler, pouch.every());
                            Vec3 before = pet.position();
                            Vec3 beside = monster.position().add(before.subtract(monster.position()).horizontal().normalize()
                                    .scale((monster.getBbWidth() + pet.getBbWidth()) / 2));
                            if (level.noCollision(pet, pet.getBoundingBox().move(beside.subtract(before)))) {
                                pet.teleportTo(beside.x, beside.y, beside.z);
                                Show.line(level, ParticleTypes.CLOUD, before.add(0, 0.4, 0), beside.add(0, 0.4, 0));
                            }
                            pet.setTarget(monster);
                            monster.damageCooldownTime = 0;
                            monster.hurtServer(level, level.damageSources().mobAttack(pet), (float) pouch.power());
                            Show.puff(level, ParticleTypes.CRIT, Targets.middle(monster), 10, 0.3, 0.2);
                            Show.sound(pet, SoundEvents.FOX_BITE, 1.2F, 1.0F);
                        });
    }

    private static void onKill(LivingDeathEvent event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer crawler) || !Monsters.isMonster(event.getEntity())) {
            return;
        }
        TrinketSlot.charm(crawler, Charm.Record.class).ifPresent(record -> {
            Moment moment = crawler.getData(Arms.MOMENT);
            moment.killsUnhurt = Math.min(LONGEST_STREAK, moment.killsUnhurt + 1);
            Show.sound(crawler, SoundEvents.NOTE_BLOCK_BELL, 0.6F, Math.min(2, 0.8F + 0.1F * moment.killsUnhurt));
        });
        TrinketSlot.charm(crawler, Charm.Overtime.class).filter(card -> crawler.getMainHandItem().getItem() instanceof SignatureWeaponItem)
                .filter(card -> LastingCooldowns.shorten(crawler, crawler.getMainHandItem(), Clock.ticks(card.seconds())))
                .ifPresent(card -> Show.sound(crawler, SoundEvents.NOTE_BLOCK_HAT, 1.0F, 1.6F));
    }

    static void backUnderWarranty(ServerPlayer thrower, ItemStack explosive) {
        if (!thrower.hasInfiniteMaterials()) {
            TrinketSlot.charm(thrower, Charm.Warranty.class).ifPresent(warranty -> {
                TrinketSlot.coolDown(thrower, warranty.every());
                if (!thrower.getInventory().add(explosive)) {
                    thrower.spawnAtLocation(thrower.level(), explosive);
                }
                Show.sound(thrower, SoundEvents.ITEM_PICKUP, 1.0F, 0.7F);
            });
        }
    }

    private static void drinkFaster(LivingEntityUseItemEvent.Start event) {
        if (event.getEntity() instanceof Player crawler && event.getItem().getItem() instanceof DraughtItem) {
            TrinketSlot.charm(crawler, Charm.Straw.class)
                    .ifPresent(straw -> event.setDuration(Math.max(1, (int) (event.getDuration() / straw.times()))));
        }
    }
}
