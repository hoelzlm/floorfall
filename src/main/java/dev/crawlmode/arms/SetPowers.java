package dev.crawlmode.arms;

import dev.crawlmode.combat.Monsters;
import dev.crawlmode.combat.Show;
import dev.crawlmode.combat.Targets;
import dev.crawlmode.engine.Clock;
import dev.crawlmode.engine.arms.SetPower;
import dev.crawlmode.engine.arms.Shove;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

final class SetPowers {
    private static final TagKey<DamageType> SPELL = TagKey.create(Registries.DAMAGE_TYPE, Arms.id("spell"));
    private static final AttributeModifier SWIMS_FREELY =
            new AttributeModifier(Arms.id("deep_end"), 1, AttributeModifier.Operation.ADD_VALUE);
    private static final double LONGEST_STEP = 1.5;
    private static final int SIGN_EVERY = 12;
    private static final Shove THUMP = new Shove(0.6, 0.25);
    private static final Shove WAVE = new Shove(1.5, 0.4);

    static final class Wear {
        private Vec3 last = Vec3.ZERO;
        private double walked;
        private int ticksStill;
        private double charge;
        private long manaAgainAt;
    }

    private final CrawlHooks hooks;

    private SetPowers(CrawlHooks hooks) {
        this.hooks = hooks;
    }

    static void register(CrawlHooks hooks) {
        SetPowers powers = new SetPowers(hooks);
        NeoForge.EVENT_BUS.addListener(SetPowers::onTick);
        NeoForge.EVENT_BUS.addListener(SetPowers::onIncoming);
        NeoForge.EVENT_BUS.addListener(powers::onHit);
    }

    private static boolean isBlow(DamageSource source, ServerPlayer crawler) {
        return source.is(DamageTypes.PLAYER_ATTACK) && source.getDirectEntity() == crawler;
    }

    private static void onTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer crawler) {
            Wear wear = crawler.getData(Arms.WEAR);
            march(crawler, wear);
            sit(crawler, wear);
            dive(crawler);
            if (wear.charge > 0 && ArmourSets.powerOf(crawler, SetPower.Duet.class).isEmpty()) {
                wear.charge = 0;
            }
        }
    }

    private static void march(ServerPlayer crawler, Wear wear) {
        double step = crawler.position().subtract(wear.last).horizontalDistance();
        wear.last = crawler.position();
        ArmourSets.powerOf(crawler, SetPower.Drums.class).ifPresentOrElse(drums -> {
            boolean before = drums.isDue(wear.walked);
            if (step < LONGEST_STEP && crawler.onGround()) {
                wear.walked += step;
            }
            if (drums.isDue(wear.walked) && !before) {
                Show.sound(crawler, SoundEvents.NOTE_BLOCK_SNARE, 1.0F, 1.0F);
            }
            if (drums.isDue(wear.walked) && crawler.tickCount % SIGN_EVERY == 0) {
                Show.puff(crawler.level(), ParticleTypes.NOTE, crawler.getEyePosition().add(0, 0.6, 0), 1, 0.3, 1);
            }
        }, () -> wear.walked = 0);
    }

    private static void sit(ServerPlayer crawler, Wear wear) {
        ArmourSets.powerOf(crawler, SetPower.Couch.class).ifPresentOrElse(couch -> {
            boolean before = couch.isComfortable(wear.ticksStill);
            wear.ticksStill = isAskingToMove(crawler.getLastClientInput()) || !crawler.onGround() ? 0 : wear.ticksStill + 1;
            if (couch.isComfortable(wear.ticksStill) && !before) {
                Show.sound(crawler, SoundEvents.WOOL_PLACE, 1.0F, 0.6F);
                Show.puff(crawler.level(), ParticleTypes.CLOUD, crawler.position(), 10, 0.3, 0.02);
            }
        }, () -> wear.ticksStill = 0);
    }

    private static boolean isAskingToMove(Input input) {
        return input.forward() || input.backward() || input.left() || input.right() || input.jump();
    }

    private static void dive(ServerPlayer crawler) {
        boolean diving = crawler.isEyeInFluid(FluidTags.WATER) && ArmourSets.powerOf(crawler, SetPower.Dive.class).isPresent();
        AttributeInstance swimming = crawler.getAttribute(Attributes.WATER_MOVEMENT_EFFICIENCY);
        if (diving) {
            crawler.setAirSupply(crawler.getMaxAirSupply());
            swimming.addOrUpdateTransientModifier(SWIMS_FREELY);
        } else if (swimming.hasModifier(SWIMS_FREELY.id())) {
            swimming.removeModifier(SWIMS_FREELY.id());
        }
    }

    private static void onIncoming(LivingIncomingDamageEvent event) {
        if (event.getEntity() instanceof ServerPlayer crawler && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            ArmourSets.powerOf(crawler, SetPower.Couch.class).ifPresent(couch ->
                    event.setAmount((float) couch.taken(event.getAmount(), crawler.getData(Arms.WEAR).ticksStill)));
        }
        if (event.getSource().getEntity() instanceof ServerPlayer crawler && isBlow(event.getSource(), crawler)
                && Monsters.isMonster(event.getEntity())) {
            Wear wear = crawler.getData(Arms.WEAR);
            if (wear.charge > 0) {
                event.setAmount((float) (event.getAmount() + wear.charge));
                wear.charge = 0;
                Show.puff(crawler.level(), ParticleTypes.ENCHANTED_HIT, Targets.middle(event.getEntity()), 20, 0.4, 0.2);
                Show.sound(crawler, SoundEvents.AMETHYST_BLOCK_BREAK, 1.0F, 1.4F);
            }
        }
    }

    private void onHit(LivingDamageEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer crawler) {
            ArmourSets.powerOf(crawler, SetPower.Dive.class).ifPresent(suit -> burst(crawler, crawler.level(), suit));
        }
        if (!(event.getSource().getEntity() instanceof ServerPlayer crawler) || !Monsters.isMonster(event.getEntity())) {
            return;
        }
        Wear wear = crawler.getData(Arms.WEAR);
        if (event.getSource().is(SPELL)) {
            ArmourSets.powerOf(crawler, SetPower.Duet.class).ifPresent(duet ->
                    wear.charge = duet.charged(wear.charge, event.getInflictedDamage()));
        } else if (isBlow(event.getSource(), crawler)) {
            ArmourSets.powerOf(crawler, SetPower.Duet.class).ifPresent(duet -> drawMana(crawler, wear, duet));
            ArmourSets.powerOf(crawler, SetPower.Drums.class).filter(drums -> drums.isDue(wear.walked))
                    .ifPresent(drums -> drum(crawler, crawler.level(), wear, drums));
        }
    }

    private void drawMana(ServerPlayer crawler, Wear wear, SetPower.Duet duet) {
        long now = crawler.level().getGameTime();
        if (now >= wear.manaAgainAt) {
            wear.manaAgainAt = now + Clock.ticks(duet.every());
            hooks.restoreMana(crawler.getUUID(), duet.mana());
            Show.puff(crawler.level(), ParticleTypes.ENCHANT, Targets.middle(crawler), 8, 0.4, 0.2);
        }
    }

    private static void drum(ServerPlayer crawler, ServerLevel level, Wear wear, SetPower.Drums drums) {
        wear.walked = 0;
        Vec3 centre = Targets.middle(crawler);
        for (LivingEntity monster : Targets.monstersInTheOpen(level, centre, drums.reach())) {
            monster.hurtServer(level, level.damageSources().source(Arms.OUTFIT_DAMAGE, crawler), (float) drums.power());
            Targets.push(monster, monster.position().subtract(crawler.position()), THUMP);
        }
        Show.ring(level, ParticleTypes.NOTE, centre, drums.reach());
        Show.ring(level, ParticleTypes.CLOUD, crawler.position().add(0, 0.2, 0), drums.reach());
        Show.sound(crawler, SoundEvents.NOTE_BLOCK_BASEDRUM, 2.0F, 0.6F);
        Show.sound(crawler, SoundEvents.NOTE_BLOCK_SNARE, 2.0F, 0.8F);
    }

    private static void burst(ServerPlayer crawler, ServerLevel level, SetPower.Dive suit) {
        ItemStack tank = crawler.getItemBySlot(EquipmentSlot.CHEST);
        if (!suit.bursts(crawler.getHealth(), crawler.getMaxHealth()) || crawler.getCooldowns().isOnCooldown(tank)) {
            return;
        }
        crawler.getCooldowns().addCooldown(tank, Clock.ticks(suit.cooldownSeconds()));
        LastingCooldowns.remember(crawler, tank, Clock.ticks(suit.cooldownSeconds()));
        crawler.extinguishFire();
        Vec3 centre = Targets.middle(crawler);
        for (LivingEntity monster : Targets.monstersInTheOpen(level, centre, suit.reach())) {
            monster.hurtServer(level, level.damageSources().source(Arms.OUTFIT_DAMAGE, crawler), (float) suit.power());
            Targets.push(monster, monster.position().subtract(crawler.position()), WAVE);
        }
        Show.puff(level, ParticleTypes.SPLASH, centre, 200, suit.reach() / 3, 0.4);
        Show.puff(level, ParticleTypes.BUBBLE_POP, centre, 60, suit.reach() / 4, 0.2);
        Show.ring(level, ParticleTypes.FALLING_WATER, centre, suit.reach());
        Show.sound(crawler, SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 1.6F, 0.8F);
    }
}
